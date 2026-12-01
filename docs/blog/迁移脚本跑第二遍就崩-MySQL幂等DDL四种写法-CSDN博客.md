# 迁移脚本跑第二遍就崩？MySQL 幂等 DDL 的四种写法（Spring Boot 3 实战）

> **代码仓库**：Gitee https://gitee.com/hustxiayuhong/CodeGen ｜ GitHub https://github.com/hustxia/majiang-codegen （觉得有用请点个 Star ⭐）
> **在线演示**：https://hustxia.github.io/majiang-codegen/ （浏览器直接看真实生成效果，无需安装任何东西）

CSDN 热榜上《Codex 实现生产级服务迁移实战》挂着 1.2 万热度，"迁移/上线"永远是一线开发者的高频痛点。但很多文章讲的是**服务迁移**，很少有人讲一个更琐碎、更常炸的东西：**数据库迁移脚本的幂等性**。

先讲两个真实翻车现场，都来自我维护的开源项目「码匠 CodeGen」：

1. CI 里一条冒烟测试会把 `docs/sql/*.sql` 在同一个库上**连跑两遍**验证幂等。V9.33 新加的批量建表脚本用了裸 `CREATE TABLE`，第二遍直接 `Table 'gen_batch_job' already exists`，CI 挂了。
2. 同一批脚本里的种子数据用固定 ID 裸 `INSERT`，第二遍 `Duplicate entry '9601' for key 'PRIMARY'`。修完第一个又挂第二个。

更隐蔽的第三种：**H2 测试库全绿，本机 MySQL 真库却报 `Table 'gen_polish_rule' doesn't exist`**——因为新 DDL 只写进了 `docs/sql` 和 H2 副本，开发环境从没执行过。

这三个坑本质是一回事：**迁移脚本被当成了"只跑一次的一次性脚本"来写，但现实里它会被跑第二遍、第三遍，在不同库上跑**。这篇把四种幂等写法和一条"双库一致性"纪律完整拆开，代码全部来自真实提交。

---

## 一、先立规矩：为什么"跑两遍"是必测项

我们的空库冒烟脚本 `scripts/smoke-fresh-db.mjs` 默认做这件事：

```js
/**
 * 做什么：在一个全新空 schema 上按文件名顺序执行 docs/sql/*.sql（默认跑两遍，
 *         第二遍验证幂等——裸 ADD COLUMN / 重复建表会立刻现形）
 */
executed = runAllScripts(1)   // 第一遍：空库全量执行
if (TWICE) {
  const again = runAllScripts(2)  // 第二遍：同一个库再跑一遍
}
```

这不是洁癖。现实里脚本会在这些场景被重复执行：

- CI 的第二次运行、失败重试流水线；
- 开发机拉新代码后"保险起见全跑一遍"；
- 同库多 schema（`gen_platform` 和 `gen_platform_test`）各自初始化；
- 回滚后重新部署。

**幂等不是"优雅"，是能不能重跑的底线**。这条规矩帮我们抓到过四个历史坑（V2.0 `mask_type`、V6.1 `flow_engine`、V6.3 `pay_enabled`、V6.8 `app_name`），V9.33 又新增两个。

## 二、写法一：建表用 `CREATE TABLE IF NOT EXISTS`

最简单的一层。裸 `CREATE TABLE` 改成：

```sql
-- ❌ 第一遍能过，第二遍 Table already exists
CREATE TABLE gen_batch_job (...);

-- ✅ 两遍都过
CREATE TABLE IF NOT EXISTS gen_batch_job (
  id              BIGINT       NOT NULL COMMENT '主键',
  batch_no        VARCHAR(64)  NOT NULL COMMENT '批号',
  ...
  PRIMARY KEY (id),
  UNIQUE KEY uk_batch_no (batch_no),
  UNIQUE KEY uk_idem (idempotency_key, fingerprint)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='批量操作批次主表';
```

**边界要说清**：`IF NOT EXISTS` 只保证"不报错"，**不保证表结构一致**。如果第一遍之后你改了字段定义，第二遍不会补列——它看到表存在就跳过了。所以它是"防重跑崩溃"的底线，不是"版本升级"的方案。要改结构，新开一个版本的 DDL。

## 三、写法二：加列——MySQL 不支持 `ADD COLUMN IF NOT EXISTS`

这是四种写法里最值得记的一条。**MySQL 8.0 至今不支持 `ALTER TABLE ... ADD COLUMN IF NOT EXISTS`**（PostgreSQL 支持），写上去直接语法错误。

我们的做法是查 `information_schema.COLUMNS`，用动态 SQL 包一层：

```sql
-- 只新增列，不改既有列语义；MySQL 不支持 ADD COLUMN IF NOT EXISTS，
-- 按 information_schema 判定保证二遍执行幂等
SET @c := (SELECT COUNT(*) FROM information_schema.COLUMNS
           WHERE TABLE_SCHEMA = DATABASE()
             AND TABLE_NAME = 'gen_table'
             AND COLUMN_NAME = 'version');
SET @s := IF(@c = 0,
  'ALTER TABLE gen_table ADD COLUMN version INT NOT NULL DEFAULT 0 COMMENT ''乐观锁版本''',
  'SELECT 1');
PREPARE stmt FROM @s;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
```

四个细节：

1. `TABLE_SCHEMA = DATABASE()` 不能省，否则多库环境下会误判别的库的同名表；
2. 字符串里的单引号要**双写**（`''乐观锁版本''`），这是动态 SQL 最常见的语法坑；
3. 列已存在时执行 `SELECT 1` 占位——`PREPARE` 必须有语句，空的 `@s` 会报错；
4. `DEALLOCATE PREPARE` 别忘了，同一个连接里重复 PREPARE 同名 statement 会冲突。

**H2 侧不一样**：H2 的 MySQL 兼容模式支持 `ADD COLUMN IF NOT EXISTS`，副本脚本直接用：

```sql
ALTER TABLE gen_table ADD COLUMN IF NOT EXISTS version INT NOT NULL DEFAULT 0;
```

这就是双库最麻烦的地方：**同一个语义，两边写法不同**。我们用一个 `convert_sql_to_h2.py` 从 `docs/sql` 生成 H2 副本，转换记录写在文件头，人工只维护 MySQL 真源。

## 四、写法三：种子数据用 `INSERT IGNORE`

DDL 幂等了，DML 又会炸。种子脚本里的数据用了固定 ID（9601、9602……），第二遍撞主键：

```sql
-- ❌ Duplicate entry '9601' for key 'PRIMARY'
INSERT INTO gen_batch_job (id, batch_no, ...) VALUES (9601, 'B20261130...', ...);

-- ✅ 已存在就跳过
INSERT IGNORE INTO gen_batch_job (id, batch_no, ...) VALUES (9601, 'B20261130...', ...);
```

`INSERT IGNORE` 会把主键/唯一键冲突降级为警告而不是错误——对种子数据正合适：**重复跑不报错，也不会把数据改坏**。

替代方案是 `INSERT ... ON DUPLICATE KEY UPDATE`，但种子数据的语义是"补齐"不是"覆盖"，用 IGNORE 更安全：如果有人在本机改过种子行，重跑不会把他的修改冲掉。

**注意**：`INSERT IGNORE` 也会吞掉其他类型的错误（比如 NOT NULL 字段写了 NULL），所以种子脚本上线前仍要第一遍全量验证，别拿 IGNORE 当遮羞布。

## 五、写法四：版本号按数字段排序，别按文件名字符串

`docs/sql` 里的文件名有三种形态：`V9.21__*.sql`、`V9.21.1__*.sql`、`V9.30__*.sql`。按字符串排序，`V9.21.1` 会排在 `V9.21` 后面是对的，但 `V9.9` 会排在 `V9.30` 后面——**字符串排序和语义排序不一致**。

CI 里的排序函数（`verify.yml`）按数字段拆开比较：

```python
def version_key(p):
    m = re.match(r'V(\d+(?:\.\d+)*)', p.name)
    # V9.21.1 → [9, 21, 1]；V9.30 → [9, 30]；非版本文件 → [999]
    return ([int(x) for x in m.group(1).split('.')] if m else [999], p.name)

files = sorted(Path('docs/sql').glob('*.sql'), key=version_key)
```

**为什么这条也算幂等的一部分**：如果执行顺序不稳定，不同机器上脚本跑的顺序不同，补丁版本（`V9.21.1`）跑到主版本（`V9.30`）之后，结果就不一致了——表面看是"顺序问题"，实际破坏的是可重复执行的前提。

## 六、比幂等更隐蔽的坑：H2 全绿 ≠ 真库可用

第四种坑不属于"跑第二遍"，但和迁移脚本直接相关，而且代价最大。

我们给后处理引擎加 V9.31 的规则表时，DDL 写进了 `docs/sql` 和 H2 副本，单测和冒烟全绿。结果本机真库调用 `/gen/polish/rules` 直接 500：

```
Table 'gen_platform.gen_polish_rule' doesn't exist
```

**H2 测试库是启动时按 `application-h2.yml` 的 schema-locations 现建的，而开发机的 MySQL 真库是历史遗留的，没人跑新 DDL**。我们把它记成坑库 N+20：新版本 DDL 只进 H2 没进本地 MySQL 旧库。

排查方法很机械——拿 `information_schema` 做三方对照：

```sql
-- 真库里有哪些表
SELECT TABLE_NAME FROM information_schema.TABLES
WHERE TABLE_SCHEMA = 'gen_platform' AND TABLE_NAME LIKE 'gen_%';

-- DDL 里定义了哪些表（grep）
grep -h -oE 'CREATE TABLE (IF NOT EXISTS )?\`?gen_[a-z_]+' docs/sql/V*.sql

-- 两边做差集，缺的表就是要补执行的 DDL
```

我们的纪律是：**新增表/列的版本，必须在真库跑一次 information_schema 对照**。CI 的 H2 冒烟再绿，也替代不了这一步。

## 七、一张表总结四种写法

| 场景 | MySQL 写法 | H2 写法 | 坑 |
|---|---|---|---|
| 建新表 | `CREATE TABLE IF NOT EXISTS` | 同 | 只防重跑崩溃，不校验结构一致 |
| 加新列 | `information_schema` 判定 + `PREPARE` 动态 SQL | `ADD COLUMN IF NOT EXISTS` | MySQL 不支持 IF NOT EXISTS；字符串双写单引号 |
| 种子数据 | `INSERT IGNORE` | 同 | 会吞掉 NOT NULL 等其他错误 |
| 执行顺序 | 按数字段 `version_key` 排序 | 同 | 字符串排序会把 V9.9 排到 V9.30 后面 |

## 结语：把"跑两遍"写进发布清单

四种写法本身都不难，难的是**纪律**：

- 每个新版本 DDL 写完，本地先在同一库连跑两遍；
- `docs/sql` 和 `db/h2` 副本版本号集合必须一致，缺一边就是 N+20 的温床；
- 新版本上线前，拿真库 `information_schema` 和 DDL 清单做一次差集；
- CI 的第二遍冒烟不许 `--no-twice` 跳过（这个开关只是调试用）。

这套规矩建起来之后，V9.33 那两个连续 CI 失败就不会再发生——而"迁移脚本能重跑"带来的最大好处不是优雅，是**你敢在周五下午发版**。

---

## 如果这个项目帮到了你

- **点个 Star** ⭐：Gitee https://gitee.com/hustxiayuhong/CodeGen （无需登录代理，顺手一点）｜ GitHub https://github.com/hustxia/majiang-codegen —— 让更多开发者少写一天 CRUD
- **国内克隆**：直接用 Gitee 镜像：`git clone https://gitee.com/hustxiayuhong/CodeGen.git`
- **先看效果再决定**：[在线演示](https://hustxia.github.io/majiang-codegen/) 展示真实生成系统的首页与数据看板
- **遇到问题**：提 [Discussions](https://github.com/hustxia/majiang-codegen/discussions) 或 Issue，我会回复
