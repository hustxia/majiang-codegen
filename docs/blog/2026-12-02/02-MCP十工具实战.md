# MCP Server 别只会查资料：我把代码生成器拆成 10 个工具，Claude Code 一句话跑完 8 阶段

> **代码仓库**：Gitee https://gitee.com/hustxiayuhong/CodeGen ｜ GitHub https://github.com/hustxia/majiang-codegen （觉得有用请点个 Star）
> **在线演示**：https://hustxia.github.io/majiang-codegen/ （浏览器直接看真实生成效果，无需安装任何东西）

12 月 2 日的 GitHub Trending 里，`Claude-BugHunter` 一天涨了 1,587 星，`superpowers` 涨了 1,022，`stitch-skills`、`last30days-skill`、`diagram-design` 全在榜上。信号已经很明显：**MCP Server 和 Skill 包不再是「能把文档搜出来」的玩具，而是要能改仓库、跑门禁、出交付物。**

但翻一圈现成的 MCP Server，大多数还是查资料、控浏览器、读网页——真正能写业务代码并把质量关守住的很少。于是我把自己维护的代码生成器「码匠 CodeGen」拆成了 **10 个 MCP 工具**，分两层：本地确定性工具 + 平台网关工具。这篇文章讲清楚它们各自干什么、怎么接、以及我在 stdio 协议上翻过的车。

---

## 一、整体架构：本地 3 个 + 网关 7 个

```
Claude Code / Cursor / Trae
        │  stdio JSON-RPC
        ▼
majiang-codegen-mcp  (v0.2.0)
   ├── 本地工具：sql_migrate_check / table_diff / ddl_guard
   └── 网关工具：7 个 codegen_* → Streamable HTTP → 自部署平台 /mcp
```

这么分是因为两类任务的可靠性要求不一样：

- **本地工具**必须零网络、零配置、纯确定性。CI 挂掉的时候你要能立刻跑它。
- **网关工具**要驱动平台里的 8 阶段编排、工件库和签名链，必须有状态和记忆，放在服务端更合适。

卫星仓：https://github.com/hustxia/majiang-codegen-mcp ｜ npm：`majiang-codegen-mcp@0.2.0`

---

## 二、本地三工具：专门抓「半夜把 CI 挂掉」的错误

### `sql_migrate_check`

静态检查一个目录里的迁移脚本，6 条规则全部来自我们自己踩过的真实事故：

| 规则 | 抓什么 | 症状 |
|---|---|---|
| `bare-add-column` | `ALTER TABLE ... ADD COLUMN` 没有 `information_schema` 守卫 | 重跑报 `ERROR 1060 Duplicate column` |
| `lexicographic-order-trap` | 补丁脚本 `V9.21.1` 排在基线 `V9.21` 前面 | `ERROR 1146 Table doesn't exist` |
| `create-table-no-if-not-exists` | 非幂等建表 | `ERROR 1050 Table already exists` |
| `db-statement-in-migration` | 迁移文件里写 `CREATE DATABASE` / `USE` | 空库 CI 直接中止 |
| `delimiter-statement` | `DELIMITER` 块 | JDBC / Spring SQL 解析器卡死 |
| `duplicate-version` | 两个文件共用版本号 | 执行顺序不稳定 |

第一条是我最想安利给所有 Java 团队的：MySQL 没有 `ADD COLUMN IF NOT EXISTS`，正确写法得查 `information_schema`：

```sql
SET @col_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'gen_project'
    AND COLUMN_NAME = 'owner_id'
);
SET @sql := IF(@col_exists = 0,
  'ALTER TABLE gen_project ADD COLUMN owner_id BIGINT NULL',
  'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
```

注意 H2 用来跑单测时语法不同，要用 `ALTER TABLE ... ADD COLUMN IF NOT EXISTS`。我们在 V9.37 里把两套 DDL 分开写，就是为了这个。

### `table_diff`

对比两份 schema DDL（文件路径或内联文本），输出新增/删除表、新增/删除列、列类型变化。生成前后各跑一次，就是一份契约检查。

### `ddl_guard`

双输入护栏体检：

- 传需求文本 + 行业（村务 / 城管 / 种植 / 园区），套用 28 条行业规则：基础黑名单关键词、敏感数据红线、事件中心前置条件、外部边界项、澄清问题。
- 传完整 DDL，做静态契约检查：审计列是否显式声明（平台 BaseEntity 已提供 `create_time` 等）、状态/备注列覆盖率 ≥85%、每表至少 8 列、snake_case 命名。

比如给 `industry: "cm_city"` 喂一句「渣土车 GPS 轨迹入库」，它会同时报出黑名单模式、缺失的事件中心前置条件，并抛出 `Q_DEVICE` 澄清问题。

---

## 三、网关七工具：真正驱动生成的那层

卫星仓的 `codegen-proxy.ts` 用了一个最小 Streamable HTTP 客户端：`initialize → notifications/initialized → tools/call`，兼容 JSON 与 SSE 两种返回，透传 `mcp-session-id`。平台侧 7 个工具是：

| 工具 | 作用 |
|---|---|
| `codegen_spec_save` | 保存 SDD 规格工件的新版本 |
| `codegen_spec_confirm` | 显式确认 SDD 规格（不确认不能进 Plan） |
| `codegen_converge_run` | 跑 Converge 对账 |
| `codegen_pipeline_run` | 启动生成流水线 |
| `codegen_pipeline_status` | 查流水线状态 |
| **`codegen_workbench_run`** | V9.37 新增：启动 8 阶段编排，护栏/门禁卡点带 AI 建议 |
| **`codegen_workbench_status`** | V9.37 新增：查工作台阶段状态与卡点信息 |

一次典型调用：

```json
{
  "name": "codegen_workbench_run",
  "arguments": { "projectId": 1024, "requirement": "校园社团活动管理系统" }
}
```

返回里会带当前阶段、下一个人工卡点和工件位置；人确认后再用 `codegen_workbench_status` 推进或查看证据包。

---

## 四、客户端怎么接

Claude Code / Cursor 的 MCP 配置（stdio）：

```json
{
  "mcpServers": {
    "majiang-codegen": {
      "command": "npx",
      "args": ["-y", "majiang-codegen-mcp@0.2.0"],
      "env": {
        "CODEGEN_URL": "http://你的平台地址",
        "CODEGEN_TOKEN": "你的平台令牌"
      }
    }
  }
}
```

不配 `CODEGEN_URL` 也能用，本地三个工具照常工作；只是网关七 tool 会提示需要自部署平台。

> 小坑：如果你机器上 `npx` 不在 PATH 或行为异常，直接把卫星仓 clone 下来用 `node dist/index.js` 的绝对路径替代，效果一样。

---

## 五、stdio 协议上翻的两个车

**第一个：CLI 首屏日志污染了 JSON-RPC。** stdio 模式下 stdout 是协议通道，任何 `console.log` 都会破坏帧。我们把首次运行的回链提示改写到 `process.stderr`，stdout 只留 MCP 消息。

**第二个：入参校验太松。** 早期 `longArg()` 遇到缺失参数直接 NPE，LLM 随便传个 `{}` 就能把 server 打挂。V9.37 按 tool schema 动态校验：

- `required`：缺字段直接返回可读错误
- `types`：类型不符拒绝
- `additionalProperties`：多传字段拒绝

对 MCP Server 来说，这类防御性校验就是 Harness 的一部分——**模型会乱传参数是常态，不是异常**。

---

## 六、想看完整调用序列

仓库里有专门的调用示范文档：[MCP调用示范.md](https://github.com/hustxia/majiang-codegen/blob/main/docs/MCP调用示范.md)，包含客户端配置、JSON-RPC 请求样例、全部工具 schema 和排错清单。

- npm 包：https://www.npmjs.com/package/majiang-codegen-mcp （0.2.0）
- MCP 卫星仓：https://github.com/hustxia/majiang-codegen-mcp
- 主仓 Release 9.37：https://github.com/hustxia/majiang-codegen/releases/tag/9.37
- 在线演示：https://hustxia.github.io/majiang-codegen/

---

## 如果这个项目帮到了你

- **点个 Star**：Gitee https://gitee.com/hustxiayuhong/CodeGen （无需登录代理，顺手一点）｜ GitHub https://github.com/hustxia/majiang-codegen —— 让更多开发者少写一天 CRUD
- **MCP 卫星仓也欢迎 Star**：https://github.com/hustxia/majiang-codegen-mcp
- **先看效果再决定**：[在线演示](https://hustxia.github.io/majiang-codegen/)
- **遇到问题**：提 [Discussions](https://github.com/hustxia/majiang-codegen/discussions) 或 Issue，我会回复
