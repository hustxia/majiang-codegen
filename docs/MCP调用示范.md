# MCP 调用示范文档

> 适用版本：V9.27+ · 覆盖两套 MCP Server：**平台内置**（Streamable HTTP，5 工具）与**独立卫星仓**（stdio，3 工具 + 5 网关工具）
> 所有示例均来自实际代码定义（`McpServerConfig.java` / `GenMcpServiceImpl.java` / `majiang-codegen-mcp/src/server.ts`），可直接复制运行。

---

## 目录

- [1. 两套 Server 怎么选](#1-两套-server-怎么选)
- [2. 客户端接入配置](#2-客户端接入配置)
- [3. 平台内置 MCP 调用示范（Streamable HTTP）](#3-平台内置-mcp-调用示范streamable-http)
- [4. 独立 MCP Server 调用示范（stdio）](#4-独立-mcp-server-调用示范stdio)
- [5. 端到端实战：一句话建系统](#5-端到端实战一句话建系统)
- [6. 常见错误与排查](#6-常见错误与排查)
- [7. 调用审计](#7-调用审计)

---

## 1. 两套 Server 怎么选

| | 平台内置 MCP Server | 独立 MCP Server（卫星仓） |
|---|---|---|
| 仓库 | 本仓库 `codegen-server` | [majiang-codegen-mcp](https://github.com/hustxia/majiang-codegen-mcp) |
| 传输 | Streamable HTTP（端点 `/mcp`） | stdio |
| 前提 | 平台已启动（默认 `localhost:8120`）+ Bearer token | Node ≥20，**零配置**、无需 Java / DB / token |
| 工具 | 5 个：`codegen_spec_*` / `codegen_converge_run` / `codegen_pipeline_*` | 3 个独立工具 + 5 个平台网关工具（设置 `CODEGEN_URL` 后） |
| 定位 | 真正驱动生成流水线 | 体检 SQL / DDL；可选作平台网关 |
| 适合 | 想让 Agent 直接建系统 | 只想让 Agent 帮忙查迁移脚本问题 |

**典型组合**：日常用独立 Server 做 SQL/DDL 体检（零配置）；需要生成系统时，配 `CODEGEN_URL` 让它转发到平台，或直接在客户端里同时挂两个 Server。

---

## 2. 客户端接入配置

### Claude Desktop / Claude Code

配置文件位置：
- macOS：`~/Library/Application Support/Claude/claude_desktop_config.json`
- Windows：`%APPDATA%\Claude\claude_desktop_config.json`
- Claude Code：项目根目录 `.mcp.json`

```json
{
  "mcpServers": {
    "majiang-guard": {
      "command": "npx",
      "args": ["-y", "majiang-codegen-mcp"]
    },
    "majiang-codegen": {
      "type": "http",
      "url": "http://localhost:8120/mcp",
      "headers": { "Authorization": "Bearer <平台token>" }
    }
  }
}
```

> npm 包发布前，把 `"command": "npx", "args": ["-y", "majiang-codegen-mcp"]` 换成
> `"command": "node", "args": ["D:/workspace/xyh-devbranch/majiang-codegen-mcp/dist/server.js"]`。

### Cursor / Cline / Trae

都在各自的 MCP 设置里添加同样的 stdio 配置：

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

Cursor：Settings → MCP → Add New MCP Server（类型 `command`）；Cline：MCP Servers → Configure MCP Servers；Trae：设置 → MCP → 添加。

### 让独立 Server 带网关工具

设置 `CODEGEN_URL`（可选 `CODEGEN_TOKEN`）后，独立 Server 会**额外注册** 5 个 `codegen_*` 工具，转发到平台的 `/mcp`：

```json
{
  "mcpServers": {
    "majiang-codegen-mcp": {
      "command": "npx",
      "args": ["-y", "majiang-codegen-mcp"],
      "env": {
        "CODEGEN_URL": "http://localhost:8120",
        "CODEGEN_TOKEN": "<平台token>",
        "CODEGEN_TIMEOUT_MS": "120000"
      }
    }
  }
}
```

> `CODEGEN_URL` 填平台根地址，不要带 `/mcp`——网关客户端会自己拼。

---

## 3. 平台内置 MCP 调用示范（Streamable HTTP）

端点：`POST http://localhost:8120/mcp`，协议 MCP 2024-11-05，鉴权 `Authorization: Bearer <token>`。

### 3.1 握手（initialize）

```bash
curl -s http://localhost:8120/mcp \
  -H "Content-Type: application/json" \
  -H "Accept: application/json, text/event-stream" \
  -H "Authorization: Bearer <平台token>" \
  -d '{
    "jsonrpc":"2.0","id":1,"method":"initialize",
    "params":{
      "protocolVersion":"2024-11-05",
      "capabilities":{},
      "clientInfo":{"name":"demo-client","version":"1.0"}
    }
  }'
```

返回（节选）：

```json
{
  "jsonrpc": "2.0", "id": 1,
  "result": {
    "protocolVersion": "2024-11-05",
    "serverInfo": { "name": "codegen-server", "version": "M1.3" },
    "capabilities": { "tools": {} }
  }
}
```

**关键**：如果响应头带 `mcp-session-id`，后续每次请求都要原样带回：

```bash
-H "mcp-session-id: <上一步返回的会话ID>"
```

再发一条通知表示初始化完成：

```bash
curl -s -X POST http://localhost:8120/mcp \
  -H "Content-Type: application/json" \
  -H "Accept: application/json, text/event-stream" \
  -H "Authorization: Bearer <平台token>" \
  -H "mcp-session-id: <会话ID>" \
  -d '{"jsonrpc":"2.0","method":"notifications/initialized"}'
```

> 这条返回 `202 Accepted` 且**没有 JSON body**，属于正常现象，不要当成错误。

### 3.2 列出工具（tools/list）

```bash
curl -s http://localhost:8120/mcp \
  -H "Content-Type: application/json" \
  -H "Accept: application/json, text/event-stream" \
  -H "Authorization: Bearer <平台token>" \
  -H "mcp-session-id: <会话ID>" \
  -d '{"jsonrpc":"2.0","id":2,"method":"tools/list","params":{}}'
```

返回 5 个工具：`codegen_spec_save` / `codegen_spec_confirm` / `codegen_converge_run` / `codegen_pipeline_run` / `codegen_pipeline_status`。

### 3.3 工具参数速查

| 工具 | 必填参数 | 可选参数 | 需要 `confirmed:true` |
|---|---|---|---|
| `codegen_spec_save` | `projectId`(int), `artifactType`(enum), `title`(string), `confirmed`(bool=true) | `yamlMeta`, `contentMd`, `structuredJson`（均为 JSON/Markdown 字符串） | ✅ |
| `codegen_spec_confirm` | `artifactId`(int), `confirmed`(bool=true) | — | ✅ |
| `codegen_converge_run` | `projectId`(int), `confirmed`(bool=true) | — | ✅ |
| `codegen_pipeline_run` | `pipelineId`(int), `confirmed`(bool=true) | — | ✅ |
| `codegen_pipeline_status` | `pipelineId`(int) | — | ❌ |

`artifactType` 取值：`CONSTITUTION` / `SPEC` / `PLAN` / `TABLES` / `TASKS`。

> 所有工具都设了 `additionalProperties: false`——多传一个字段就会被 schema 校验拒绝。

### 3.4 调用示范：保存规格工件

```bash
curl -s http://localhost:8120/mcp \
  -H "Content-Type: application/json" \
  -H "Accept: application/json, text/event-stream" \
  -H "Authorization: Bearer <平台token>" \
  -H "mcp-session-id: <会话ID>" \
  -d '{
    "jsonrpc":"2.0","id":3,"method":"tools/call",
    "params":{
      "name":"codegen_spec_save",
      "arguments":{
        "projectId":1,
        "artifactType":"SPEC",
        "title":"仓储管理系统规格",
        "contentMd":"## 范围\n工单、库存、批次追溯三个模块。",
        "confirmed":true
      }
    }
  }'
```

返回 `content[0].text` 是 JSON 字符串，含新工件 ID；下一步 `codegen_spec_confirm` 要用到它。

### 3.5 调用示范：启动流水线并查状态

```bash
# 启动
-d '{"jsonrpc":"2.0","id":4,"method":"tools/call","params":{
  "name":"codegen_pipeline_run",
  "arguments":{"pipelineId":12,"confirmed":true}}}'

# 查状态（不需要 confirmed）
-d '{"jsonrpc":"2.0","id":5,"method":"tools/call","params":{
  "name":"codegen_pipeline_status",
  "arguments":{"pipelineId":12}}}'
```

流水线五阶段：`CHECK` → `WRITE` → `COMPILE` → `MENU` → `ROUTE`，任一阶段失败立即中止并返回可读错误。

---

## 4. 独立 MCP Server 调用示范（stdio）

不需要 HTTP 握手，直接往 stdin 写 JSON-RPC 行（每行一个 JSON 对象）。

### 4.1 启动与握手

```bash
cd majiang-codegen-mcp
npm install && npm run build
node dist/server.js
```

依次发送：

```json
{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2024-11-05","capabilities":{},"clientInfo":{"name":"demo","version":"1.0"}}}
{"jsonrpc":"2.0","method":"notifications/initialized"}
{"jsonrpc":"2.0","id":2,"method":"tools/list","params":{}}
```

`tools/list` 返回 3 个基础工具（配了 `CODEGEN_URL` 则是 8 个）：`sql_migrate_check` / `table_diff` / `ddl_guard`。

### 4.2 `sql_migrate_check` — SQL 迁移体检

参数：`dir`（字符串，**包含 .sql 文件的目录绝对路径**）。

```json
{"jsonrpc":"2.0","id":3,"method":"tools/call","params":{
  "name":"sql_migrate_check",
  "arguments":{"dir":"D:/workspace/xyh-devbranch/codegen-server/docs/sql"}
}}
```

返回示例（真实结果，47 个脚本）：

```
## 目录 .../docs/sql（47 个脚本） 检查结果
共 24 项发现：3 个 error，21 个 warn。
- [ERROR] lexicographic-order-trap @ V6.10__x.sql:1
  V6.10 排在 V6.1 前？字典序 ('.'<'_') 陷阱
- [WARN] bare-add-column @ V9.21.2__gen_table_missing_cols.sql:3
  ALTER TABLE ... ADD COLUMN 裸加列 → 重跑 ERROR 1060
```

6 条检查规则：

| 规则 | 抓取的问题 | 症状 |
|---|---|---|
| `bare-add-column` | 裸 `ADD COLUMN` | MySQL 1060 Duplicate column |
| `lexicographic-order-trap` | 补丁 `V9.21.1` 排在基线 `V9.21` 前 | MySQL 1146 Table doesn't exist |
| `create-table-no-if-not-exists` | 非幂等建表 | MySQL 1050 Table already exists |
| `db-statement-in-migration` | 迁移里写 `CREATE DATABASE` / `USE` | 新库 CI 中断 |
| `delimiter-statement` | `DELIMITER` 块 | JDBC / Spring SQL 解析器不兼容 |
| `duplicate-version` | 两个文件共用版本号 | 执行顺序不稳定 |

> Windows 路径要用 `D:/...` 盘符格式，不要用 Git Bash 的 `/d/...`——Node 读不到。

### 4.3 `table_diff` — DDL 结构对比

参数：`before`、`after`（字符串，各为 `.sql` 文件路径**或** DDL 文本）。

```json
{"jsonrpc":"2.0","id":4,"method":"tools/call","params":{
  "name":"table_diff",
  "arguments":{
    "before":"D:/work/schema-old.sql",
    "after":"CREATE TABLE sys_user (id BIGINT, name VARCHAR(64));"
  }
}}
```

输出 Markdown 摘要：新增/删除表、新增/删除列、列类型变更。

### 4.4 `ddl_guard` — 护栏体检

全部参数可选，但至少给一个输入才有意义：

| 参数 | 类型 | 说明 |
|---|---|---|
| `industry` | enum | `gov_affairs` / `cm_city` / `agr_crop` / `park_park`，不填用全行业规则 |
| `systemName` | string | 系统名称 |
| `description` | string | 需求文本 |
| `moduleNames` | string[] | 计划模块清单 |
| `ddl` | string | 全量建表 DDL（提供时执行静态契约检查） |
| `answers` | object | 澄清问题答案，key 为 `questionCode`（如 `Q_DEVICE`） |

需求文本 + 行业示例：

```json
{"jsonrpc":"2.0","id":5,"method":"tools/call","params":{
  "name":"ddl_guard",
  "arguments":{
    "industry":"cm_city",
    "systemName":"智慧城管",
    "description":"渣土车 GPS 轨迹入库与违规告警",
    "moduleNames":["车辆管理","轨迹追踪","告警中心"]
  }
}}
```

返回：黑名单关键词命中 + 缺失前置条件 + 澄清问题（用 `answers` 回答后，COMBO 冲突升级为 error）。

DDL 契约检查示例：

```json
{"jsonrpc":"2.0","id":6,"method":"tools/call","params":{
  "name":"ddl_guard",
  "arguments":{"ddl":"CREATE TABLE biz_order (id BIGINT, status VARCHAR(20), remark VARCHAR(200), ...);"}
}}
```

检查项：审计列不能显式声明（`create_time` 等由 BaseEntity 提供）、status/remark 覆盖率 ≥85%、单表至少 8 列、snake_case 命名。

### 4.5 网关工具（配置 `CODEGEN_URL` 后）

工具名与平台内置一致（`codegen_spec_save` 等 5 个），参数也一致——独立 Server 只是把它们转发到平台的 `/mcp`。在 Agent 里无需区分，直接按第 3 节的参数表调用即可。

---

## 5. 端到端实战：一句话建系统

下面的对话展示了 Agent 如何组合调用两个 Server：

**① 用户**："帮我检查 docs/sql 里的迁移脚本有没有问题"

→ Agent 调用独立 Server 的 `sql_migrate_check`，返回 24 项发现。

**② 用户**："帮我建一个仓储管理系统，要有工单、库存、批次追溯"

→ Agent 调用平台 `codegen_spec_save` 保存规格 → 返回工件 ID
→ Agent 调用 `codegen_spec_confirm` 确认规格（`confirmed: true`）
→ Agent 调用 `codegen_converge_run` 做规格对账
→ Agent 调用 `codegen_pipeline_run` 启动流水线（`confirmed: true`）
→ Agent 轮询 `codegen_pipeline_status` 直到 `ROUTE` 阶段完成

**③ 结果**：可编译的 Spring Boot + Vue3 工程，菜单/权限/路由全部注册完毕，落盘前经过真实 `javac` 自检。

**人机确认设计**：4 个写操作都要求 `confirmed: true`，Agent 不能在你不知情的情况下偷偷改规格或触发生成——这是刻意的护栏。

---

## 6. 常见错误与排查

| 现象 | 原因 | 解决 |
|---|---|---|
| `MCP error -32602: Required at dir` | 参数名写错（`path` 而非 `dir`） | 按本文参数表逐字核对 |
| `ENOENT: no such file or directory, scandir 'C:\d\...'` | Windows 下用了 Git Bash 路径 `/d/...` | 改用 `D:/...` |
| `notifications/initialized` 返回 202 但解析 JSON 报错 | 该通知本来就无 body | 客户端跳过解析 |
| 平台返回 401 | 缺 Bearer token 或 token 过期 | 检查 `Authorization` 头 |
| `tools/list` 只有 3 个工具 | 没设 `CODEGEN_URL` | 按第 2 节配置环境变量 |
| `isError: true` 且提示"读取失败" | 目录不存在或无 .sql 文件 | 检查路径与文件后缀 |
| 平台工具报 schema 校验失败 | 传了多余字段 | 所有工具 `additionalProperties: false` |

---

## 7. 调用审计

平台对每次工具调用（成功或失败）写 `gen_mcp_call_log` 表：工具名、参数、状态、结果摘要（截断 2000 字符）、耗时、时间戳。

管理接口：

```bash
# 连接配置
GET  /gen/mcp/config
# 工具目录
GET  /gen/mcp/tools
# 调用日志分页
POST /gen/mcp/logs
Body: {"pageNum":1,"pageSize":20,"toolName":"codegen_pipeline_run","status":"SUCCESS"}
```

`status` 取值：`SUCCESS` / `FAILED`。

---

## 相关文档

- [README.md](../README.md) — 项目总览
- [代码生成器-技术文档.md](代码生成器-技术文档.md) — 架构与实现
- [代码生成器-操作手册.md](代码生成器-操作手册.md) — 平台界面操作
- [MCP卫星仓库拆分方案.md](design/MCP卫星仓库拆分方案.md) — 卫星仓设计动机
- MCP 卫星仓：[https://github.com/hustxia/majiang-codegen-mcp](https://github.com/hustxia/majiang-codegen-mcp)
