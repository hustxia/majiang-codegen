# 我用 MCP + Spring Boot 3 做了个一句话生成 68 页系统的代码生成器

> **代码仓库**：Gitee https://gitee.com/hustxiayuhong/CodeGen ｜ GitHub https://github.com/hustxia/majiang-codegen （觉得有用请点个 Star ⭐）
> **在线演示**：https://hustxia.github.io/majiang-codegen/ （浏览器直接看真实生成效果，无需安装任何东西）
> **MCP 卫星仓**：https://github.com/hustxia/majiang-codegen-mcp （零配置 SQL 迁移体检，Claude Code / Cursor 直接接）

2026 年 GitHub Trending 上增长最快的品类是什么？**MCP Server**。从 `chrome-devtools-mcp`（5.9 万星）到 `anthropics/skills`（20 万星），AI 编程助手正在从"聊天的玩具"变成"能干活的 Agent"。但一个尴尬的现实是：绝大多数 MCP Server 是查资料、控浏览器、读文档的——**没有人用 MCP 来真正写业务代码**。

我做了个不一样的东西：把一套已经在生产里跑通的 Spring Boot 3 + Vue3 代码生成器接上 MCP，让 Claude Code / Cursor 一句话就能生成整套可运行的业务系统；同时开源了一个零配置的 SQL 迁移体检 MCP Server，专门抓那些让 CI 半夜挂掉的真实错误。

这篇文章讲清楚三件事：它是什么、怎么用、以及那些坑是怎么来的。

---

## 一、先看效果：一句话生成 68 页系统

![MCP 代码生成器演示](images/demo.gif)

这不是示意图。选中一个行业模板，输入一句"帮我建一个制造业 MES 系统，含工单、质检、设备、批次追溯"，生成器会自动完成：DDL 预览 → 建库 → 生成前后端代码 → 灌真实数据 → 全页验收。最终产出 68 个页面、几十张表，代码可编译、可运行。

已生成的真实系统包括：智慧警务（64 页 / 79 表）、服装 ERP（71 页）、智慧 HR（68 页）、制造业 MES（68 页）。每套系统都走过同一条 12 步流水线，列表页不是空壳，全部灌有真实数据。

---

## 二、它不是普通的代码生成器

市面上 9 万多个 code generator 仓库，绝大多数是"填表生成 CRUD 片段"。这套东西的差异点在于它是一条**带质量门禁和回滚能力的交付流水线**：

| 维度 | 传统生成器 | 低代码平台 | 本项目 |
|---|---|---|---|
| 输入 | 单表配置 | 拖拽建模 | **DDL / 直连数据库** |
| 前后端漂移 | 手工对齐 | 平台锁死 | **同一份元数据 → 零漂移** |
| 编译自检 | 少见 | 平台内部 | **真实 `javac` 自检** |
| 存量合并 | 覆盖风险 | 平台锁死 | **标记块 + 三路合并** |
| 回滚 | 无 | 平台快照 | **四态账本 + 一键回滚** |
| 交付物 | 代码片段 | 平台应用 | **可编译、可运行的完整工程** |
| AI Agent 接入 | 无 | 封闭生态 | **MCP Server —— 编程助手直接调用** |

关键设计：**表驱动，不是提示词驱动**。LLM 负责理解你的业务意图，但生成的确定性来自数据库表结构——同一张表，无论让哪个模型来，产出结构一致。这解决了 vibe coding 最大的痛点：每次生成结果都不一样，代码没法维护。

---

## 三、MCP 接进来之后发生了什么

平台内置了一个 Java MCP Server（Streamable HTTP，5 个工具 + 调用审计）：

| 工具 | 用途 |
|---|---|
| `codegen_spec_save` | 保存 SDD 规格工件新版本 |
| `codegen_spec_confirm` | 确认规格工件（需显式确认） |
| `codegen_converge_run` | 运行 SDD 工件对账 |
| `codegen_pipeline_run` | 执行一句话建系统流水线 |
| `codegen_pipeline_status` | 查询流水线状态 |

在 Claude Code / Cursor 里配置后，你可以直接对 Agent 说："用 codegen_pipeline_run 帮我建一个仓储管理系统"——Agent 会调用平台完成建库、生成、编译、注册菜单的全流程。

但内置 Server 有个前提：你得先自部署平台。所以我又做了一个**零配置的独立 MCP Server**，Node ≥20 即可，不需要 Java、不需要数据库、不需要 token：

```json
{
  "mcpServers": {
    "majiang-codegen-mcp": {
      "command": "npx",
      "args": ["-y", "majiang-codegen-mcp"]
    }
  }
}
```

它提供 3 个独立工具：

- **`sql_migrate_check`**：SQL 迁移脚本静态体检，6 条规则全部来自真实 CI 翻车现场
- **`table_diff`**：两份 DDL 的结构契约对比
- **`ddl_guard`**：28 条行业规则 + DDL 静态契约检查

---

## 四、那些让 CI 半夜挂掉的真实坑

`sql_migrate_check` 的 6 条规则，每一条背后都是一次真实的线上事故：

### 1. 裸 ADD COLUMN → MySQL 1060

```sql
-- ❌ 错误写法：重跑一次就 Duplicate column
ALTER TABLE gen_table ADD COLUMN status VARCHAR(20);

-- ✅ 修复写法：information_schema 条件 DDL
SET @col_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'gen_table' AND COLUMN_NAME = 'status');
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE gen_table ADD COLUMN status VARCHAR(20)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
```

### 2. 字典序陷阱 → MySQL 1146

`V9.21.1__patch.sql`（补丁）在字典序里排在 `V9.21__base.sql`（基线）**前面**——因为 `.`（46）的 ASCII 小于 `_`（95）。结果脚本先跑补丁，表还没建，直接 1146。我甚至在新项目里发现了 `V6.10` 排在 `V6.1` 前面的坑。CI 和本地冒烟都不能按文件名排序，要按数字版本段排。

### 3. CREATE TABLE 缺 IF NOT EXISTS → MySQL 1050
### 4. 迁移脚本里写 CREATE DATABASE / USE → 全新库 CI 直接断
### 5. DELIMITER 块 → JDBC / Spring SQL 解析器不认
### 6. 两个文件共用同一版本号 → 执行顺序不稳定

这 6 条规则合起来，对主仓库 47 个真实迁移脚本做了体检，检出 24 项发现——全部与已知事实吻合。这就是"确定性规则在前，LLM 推理在后"的价值：AI 会幻觉，正则不会。

---

## 五、28 条行业护栏规则怎么来的

`ddl_guard` 内置 4 个行业 × 7 条规则（村务 / 城管 / 种植 / 园区），分四类：

- **KEYWORD**（12 条）：行业黑名单关键词，例如城管场景的"渣土车 GPS 轨迹入库"会触发基础黑名单
- **MISSING**（8 条）：必备前置条件，例如事件中心依赖检查
- **COMBO**（4 条）：规则冲突，提供 `answers` 后升级为 error
- **CLARIFY**（4 条）：需求澄清问题

加上 DDL 静态契约：审计列不能重复声明（`create_time` 等由 BaseEntity 提供）、status/remark 列覆盖率 ≥85%、单表至少 8 列、snake_case 命名。

这套规则不是拍脑袋定的，是从生成器实际交付的几十套行业系统里沉淀出来的——哪些字段必须有、哪些组合会翻车，全是踩过的坑。

---

## 六、怎么跑起来

### 平台本体（完整生成能力）

```bash
# 1. 建库 + 初始化
mysql -uroot -p -e "CREATE DATABASE gen_platform DEFAULT CHARSET utf8mb4;"
mysql -uroot -p gen_platform < docs/sql/V1.0__init.sql

# 2. 后端（Spring Boot 3.2.5 + Java 21）
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
mvn package -DskipTests && java -jar target/codegen-server.jar

# 3. 前端（平台控制台 Vue 2.7；生成的项目是 Vue 3 + Element Plus + Vite）
cd ../codegen-web && npm install && npm run serve
# 打开 http://localhost:9530 → admin / admin123
```

### 独立 MCP Server（零配置体检）

```bash
git clone https://github.com/hustxia/majiang-codegen-mcp.git
cd majiang-codegen-mcp
npm install && npm run build
# MCP 客户端配置：node <path>/dist/server.js
```

在 Claude Code / Cursor 里接上后，直接问："帮我检查一下 docs/sql 目录的迁移脚本有没有幂等问题。"

---

## 七、写在最后

做这个项目的最大感受是：**2026 年开源项目的流量逻辑变了**。传统 CRUD 代码生成器是 9 万个仓库的红海，但"给 AI Agent 用的代码生成 + 护栏工具"是只有几十个仓库的窄细分。同样的技术，换个叙事角度、接上 MCP，就从无人问津变成踩在风口上。

下一步计划：

- npm 发布 `majiang-codegen-mcp`，让 `npx` 一键可用
- 每周一篇实战文，覆盖更多行业场景
- Roadmap 场景征集：**你最想生成哪个行业系统？** 欢迎去 issue #7 留言，你的场景会直接进入候选池

---

## 如果这个项目帮到了你

- **点个 Star** ⭐：Gitee https://gitee.com/hustxiayuhong/CodeGen （无需登录代理，顺手一点）｜ GitHub https://github.com/hustxia/majiang-codegen —— 让更多开发者少写一天 CRUD
- **国内克隆**：直接用 Gitee 镜像：`git clone https://gitee.com/hustxiayuhong/CodeGen.git`
- **先看效果再决定**：[在线演示](https://hustxia.github.io/majiang-codegen/) 展示真实生成系统的首页与数据看板
- **MCP 卫星仓**：https://github.com/hustxia/majiang-codegen-mcp —— 觉得 SQL 体检有用也请点个 Star
- **遇到问题**：提 [Discussions](https://github.com/hustxia/majiang-codegen/discussions) 或 Issue，我会回复
