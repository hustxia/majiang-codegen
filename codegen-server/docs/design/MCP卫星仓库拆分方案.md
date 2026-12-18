# MCP 卫星仓库拆分方案

> 目标：用最小代价把主仓库已存在的 MCP 能力变成 GitHub 流量入口。2026-11-29。

## 一、现状盘点（方案的事实基础）

| 事实 | 位置 | 对拆分的影响 |
| --- | --- | --- |
| 5 个 MCP 工具（spec_save / spec_confirm / converge_run / pipeline_run / pipeline_status） | `GenMcpServiceImpl.TOOLS` | 全部依赖运行中的平台 + MySQL + JWT 登录，陌生人零配置用不了 |
| MCP Server 为 Spring 内嵌 Streamable HTTP，端点 `/mcp` | `McpServerConfig` | 保留在主仓库即可，无需迁走 |
| `/mcp` 复用平台 JWT 鉴权（AuthContextFilter → UserContext） | `McpServerConfig` 注释 | 远程调用必须有 token，网关需要透传认证 |
| 护栏 28 条规则存 DB（`GenGuardrailRuleMapper`） | `GuardrailServiceImpl` | 想做成独立工具，规则必须 JSON 化移植，不能依赖引擎直接读库 |
| SQL 幂等/字典序是刚踩过的真实坑（N+8/N+9） | 坑库 mysql.md | 可做成独立静态检查工具，内容故事现成 |

**核心矛盾**：流量入口要求"陌生人 5 分钟可用"，而现有 5 工具要求"先部署整个平台"。方案必须双轨。

## 二、拆分策略：一个卫星仓库，两层工具

新仓库 **`majiang-codegen-mcp`**（Node/TypeScript，npm 发布 `majiang-codegen-mcp`），不复制任何 Java 代码。

### 第 1 层：免费独立工具（对外引流，零配置）

不依赖平台、不依赖数据库，npx 即用。首期 3 个：

1. **`sql_migrate_check`** —— 静态检查 SQL 迁移脚本的幂等性与执行顺序：裸 `ADD COLUMN`（1060 风险）、`V9.21.1` 字典序陷阱、缺 `DROP ... IF EXISTS`。这是我们 CI 真实翻车的坑，检查逻辑在 `smoke-fresh-db.mjs` + 条件 DDL 模板里已有雏形，移植成规则即可。**README 首屏主打工具**。
2. **`ddl_guard`** —— 把 28 条护栏规则从种子 SQL 导出成纯 JSON（只留规则正文，去掉平台字段），对输入的 DDL/建表语句做静态体检：审计列撞名、状态列覆盖率、命名规范。数据源：`V9.25.1__guardrail_seed.sql` 导出。
3. **`table_diff`** —— 两份 schema（DDL 文件或 `information_schema` 导出 JSON）的 diff 摘要，输出"新增列/改类型/丢索引"，给生成器前后的表结构做契约对比。

### 第 2 层：平台网关（对内提效，需 token）

`codegen_*` 5 个业务工具的 stdio 网关：本地起一个 stdio MCP 进程，把工具调用 HTTP 转发到已部署平台的 `/mcp`，透传 `CODEGEN_TOKEN`。给两种人用：已部署平台的企业用户、以及用户自己（在 Claude Code 里直接驱动自己的流水线，不用复制粘贴）。配置片段：

```json
{ "mcpServers": { "majiang-codegen": {
    "command": "npx", "args": ["-y", "majiang-codegen-mcp"],
    "env": { "CODEGEN_URL": "http://localhost:8080", "CODEGEN_TOKEN": "<你的token>" }
} } }
```

### 分层逻辑

- 陌生人：用第 1 层 → 产生价值 → 点进主仓库（引流）。
- 已部署者：用第 2 层 → 留存与口碑（转化）。
- 主仓库 MCP 不动：Spring 形态适合企业内网部署，不迁移、不重复实现。

## 三、仓库结构

```
majiang-codegen-mcp/
├── src/
│   ├── server.ts              # stdio MCP 入口，注册两层工具
│   ├── tools/
│   │   ├── sql-migrate-check/ # 第 1 层：纯静态
│   │   ├── ddl-guard/         # rules.json + 检查器
│   │   ├── table-diff/
│   │   └── codegen-proxy/     # 第 2 层：HTTP 转发 /mcp
│   └── rules/                 # 从 V9.25.1 导出的 guardrail-rules.json
├── examples/                  # 好示例/坏示例 SQL（含踩坑案例）
├── docs/                      # Claude Code / Cursor 配置教程
├── .github/workflows/         # test + npm publish（tag 触发）
├── README.md                  # 首屏 = 一段 JSON 配置 + 30s GIF + 主仓库链接
└── package.json               # bin: "majiang-codegen-mcp"
```

## 四、README 首屏打法

1. 一句话：「在 Claude Code / Cursor 里校验 SQL 迁移、体检表结构、驱动 Majiang CodeGen 流水线」
2. 首屏即贴第 1 层的零配置 JSON（无需任何 token）。
3. 30 秒 GIF：sql_migrate_check 检出裸 ADD COLUMN 报 1060 的真实案例（素材直接用坑库 N+8 的翻车 SQL）。
4. 文末：主仓库（完整平台）· 在线演示 · issue #7 场景征集，三件套固定。

## 五、里程碑与工作量

| 阶段 | 内容 | 预估 | 验收 |
| --- | --- | --- | --- |
| M1 | 脚手架 + `sql_migrate_check` + `table_diff` | 2 天 | 对 xyh_dev 全部 47 个迁移脚本跑出与本地模拟一致的结果 |
| M2 | `ddl_guard`（规则 JSON 导出 + 检查器）+ codegen-proxy 网关 | 2 天 | 28 条规则静态检查通过既有单测口径；网关在本机 8080 跑通 5 工具 |
| M3 | npm 发布 + README + GIF + 配套 CSDN 文 | 1 天 | `npx majiang-codegen-mcp` 在干净环境可跑；主仓库 README 挂上卫星仓链接 |

总计约 5 个工作日。技术栈 Node 22 + TypeScript + `@modelcontextprotocol/sdk`（stdio）。

## 六、风险与对策

| 风险 | 对策 |
| --- | --- |
| 规则 JSON 与 DB 种子双源漂移 | 导出脚本进主仓库 CI：种子变更时自动重导出并告警 |
| 独立工具被质疑"阉割版" | README 明确写两层定位：独立工具是体检，完整生成走主仓库 |
| npm 名被占 | M3 前先 `npm view majiang-codegen-mcp` 查重，备选 `@majiang/codegen-mcp` |
| 维护精力分散 | 独立工具规则冻结在 28 条 + SQL 检查规则 ≤10 条；功能膨胀一律指向主仓库 |
| 主仓库 `/mcp` 的 token 如何给外人 | 第 2 层不承诺公网可用，README 标注"自部署场景"；公网托管版列为候选 Roadmap（issue #7 供投票） |

## 七、流量预期与度量

- 发布后 48h / 7d 两个观测点，看三个数：npm 周下载量、卫星仓独立访客（Traffic API）、主仓库独立访客增量。
- 判定线：7 天内卫星仓独立访客 ≥ 20（自产基线是 10/14 天），即视为第一个真实外部渠道成立；未达标则复盘 README/GIF 而不是加功能。
