# MCP 工具别一次塞满上下文：把 10 个工具拆成 Skill / MCP / 制品三层，模型只看见 3 个

> **代码仓库**：Gitee https://gitee.com/hustxiayuhong/CodeGen ｜ GitHub https://github.com/hustxia/majiang-codegen （觉得有用请点个 Star）
> **在线演示**：https://hustxia.github.io/majiang-codegen/ （浏览器直接看真实生成效果，无需安装任何东西）

12 月 2 日 CSDN 上那篇 FastMCP 4.2.6 的文章把一件事说透了：**标准 MCP 用法有两个地方随规模变贵**——每个工具的名字、描述、参数 schema 都要先塞进上下文，几十上百个工具就是几万 token，还没读用户的问题就花出去了；然后一次调一个工具来回跑，中间结果全要回流进上下文。

它给的解法是 CodeMode：Agent 只看到 `search` / `get_schema` / `execute` 三个元工具，先搜再查参数，最后写一段代码一次跑完。同一周的 CSDN 热文《Agent Skills 终极指南》讲的是另一半：**渐进式披露**——Skill 的元数据常驻，正文按需加载，脚本和参考文件 Level 3 才读，代码本身不进上下文，只有输出进。

我的项目《码匠 CodeGen》的 MCP Server 有 10 个工具。我没有上 CodeMode，而是用更土的办法解决了同一个问题：**按部署条件分层注册，让模型默认只看见 3 个**。

![majiang-codegen-mcp 演示动图](https://raw.githubusercontent.com/hustxia/majiang-codegen/main/docs/blog/images/majiang-mcp-demo.gif)

---

## 一、先算一笔上下文成本账

这 10 个工具不是平铺的：

| 层 | 工具 | 何时进入模型上下文 | 配置要求 |
| --- | --- | --- | --- |
| 本地确定性层 | `sql_migrate_check`、`table_diff`、`ddl_guard` | 连接建立即注册，常驻 | 零配置，`npx -y majiang-codegen-mcp@0.2.1` 即可 |
| 平台网关层 | `codegen_spec_save` / `codegen_spec_confirm` / `codegen_converge_run` / `codegen_pipeline_run` / `codegen_pipeline_status` / `codegen_workbench_run` / `codegen_workbench_status` | **仅当配置了 `CODEGEN_URL` 才注册** | 需要 `CODEGEN_URL` + `CODEGEN_TOKEN` |

关键在服务端入口的这一行：

```ts
const gatewayUrl = process.env.CODEGEN_URL;
if (gatewayUrl) {
  // 只有这里才把 7 个 codegen_* 工具注册进 server
  for (const t of PLATFORM_TOOLS) { server.tool(t.name, ...); }
}
```

没配 `CODEGEN_URL` 的用户，模型从始至终只看到 3 个本地工具。这和 CodeMode"别把整本菜单塞给模型"是同一个思路，只是我的实现是**按能力域按需注册**，而不是在客户端做元工具封装。代价是分层在服务端定死，好处是零额外客户端依赖。

还有一条容易被忽略的成本：**中间结果回流**。SQL 体检一次可能吐出几十条 finding，如果每个工具都把全量明细塞回上下文，几轮下来窗口就满了。我的处理是把规则写成确定性脚本，模型只拿到摘要表格；脚本代码和整份规则数据从来不进上下文。

---

## 二、四层分工：谁负责什么

更上层的划分其实有四个位置，不只有 Tool 和 Skill：

| 层 | 回答的问题 | 形态 | 何时加载 | 项目里的对应物 |
| --- | --- | --- | --- | --- |
| **Skill** | 这类任务"怎么做" | `SKILL.md` + scripts + references | 元数据常驻，正文与脚本按需 | `sql-migration-safety`：6 条规则 + 检查脚本 + 翻车案例库 |
| **MCP** | 能连什么、能调什么 | stdio JSON-RPC 工具 | 连接时注册，按部署条件裁剪 | 本地 3 工具 + 网关 7 工具 |
| **制品** | 跨会话记住什么 | 文件 / 数据库 / ZIP | 需要回放或续接时读取 | 8 阶段工件、WORKING/FACT/EPISODE 记忆、验收 ZIP |
| **Harness** | 怎么保证稳定执行 | 状态机 + 权限 + 门禁 | 全程 | 8 阶段编排 + 3 个人工卡点 |

CSDN 上那篇《AI 应用可扩展性设计》有个比喻很准：插件是锤子，Skill 是使用锤子组装书架的说明书。补上后两层就更完整了——制品是施工日志，Harness 是工地管理制度。

有一篇掘金文章引用了对 238 个真实技能的实证研究：**超过 99% 的 `SKILL.md` 至少有一处编写缺陷**。这提醒我们别把 Skill 当成"长一点的提示词"。我现在写 Skill 的硬标准是：元数据一句话说清触发条件；正文只写工作流和硬规则；可确定性执行的部分一律放脚本；错误码和真实案例放 references，需要时再读。

---

## 三、本地 3 个工具：零配置能用的部分

这是我认为最值得抄的一层设计——**先让用户零成本跑起来**。

| 工具 | 做什么 | 典型场景 |
| --- | --- | --- |
| `sql_migrate_check` | 扫迁移目录，查裸 `ADD COLUMN`（1060）、字典序版本陷阱（1146）、`CREATE TABLE` 缺 `IF NOT EXISTS`（1050）、迁移内建库语句、`DELIMITER`、同版本号多文件 | CI 里跑一遍，重跑脚本不再炸 |
| `table_diff` | 对比两份 DDL：新增/删除表、列、类型变更 | 生成前后的结构契约检查 |
| `ddl_guard` | 需求文本 + DDL 双输入，28 条行业规则 + DDL 静态契约 | 建模阶段拦截黑名单字段和缺失前置模块 |

配置只有五行：

```json
{
  "mcpServers": {
    "majiang-codegen-mcp": {
      "command": "npx",
      "args": ["-y", "majiang-codegen-mcp@0.2.1"]
    }
  }
}
```

验证回链不需要启动 MCP 客户端：

```bash
npx -y majiang-codegen-mcp@0.2.1 --help
```

`--help` 和 `--version` 都走 **stderr**。这点很关键：stdio MCP 的 stdout 是 JSON-RPC 通道，任何一行日志打进去都会让客户端解析失败。0.2.1 还给每个工具结果的文本末尾加了文档与 Release 回链——写在 JSON-RPC 的 `text` 字段里，不写 stdout，既做了导流又不破坏协议。

---

## 四、什么时候才把网关 7 个工具放出来

只有你需要平台能力时：

```json
{
  "mcpServers": {
    "majiang-codegen": {
      "command": "npx",
      "args": ["-y", "majiang-codegen-mcp@0.2.1"],
      "env": {
        "CODEGEN_URL": "http://localhost:8080",
        "CODEGEN_TOKEN": "<平台 token>"
      }
    }
  }
}
```

这一层我加了**按 schema 动态校验**：`required`、参数类型、`additionalProperties` 都从平台返回的 schema 里读，参数不对直接在网关层报错，不让脏参数打到后端。原因是模型在多工具场景下最常犯的错不是逻辑错，而是参数形状错。

工具按用途分三组：

- **规格组**：`codegen_spec_save`、`codegen_spec_confirm`
- **执行组**：`codegen_converge_run`、`codegen_pipeline_run`、`codegen_pipeline_status`
- **工作台组**：`codegen_workbench_run`、`codegen_workbench_status`（8 阶段编排 + AI 卡点建议）

原则很简单：**能用确定性规则解决的事，不要进模型上下文；必须让模型决策的事，才给它工具。**

---

## 五、一份可抄的拆分清单

如果你也在给自己的系统做 MCP，这是我现在遵循的顺序：

1. **原子操作保留为 Tool**。查、比、校验这类无状态动作，做成工具最省事。
2. **流程性知识写成 Skill**。按 Level 1/2/3 分层：元数据常驻、正文按需、脚本和参考文件只在需要时读。脚本输出进上下文，脚本代码不进。
3. **状态和证据落制品**。跨会话的记忆、阶段工件、验收 ZIP 都写文件系统或数据库，不要指望对话窗口。
4. **编排和权限留在 Harness**。状态机、门禁、人工卡点、超时取消，这些不能交给 Skill 自己决定。
5. **每个工具结果留回链**。用 JSON-RPC 的 `text` 字段，不用 stdout。
6. **凭证不进代码**。平台 token 用环境变量；服务端入库用 AES-GCM 加密，详情回显脱敏。

---

## 六、三个坑

- **把 Skill 当提示词合集**。结果是几十个 SKILL.md 互相冲突、谁也不确定该调哪个。上面的 99% 缺陷率不是吓唬人。
- **工具只加不删**。每加一个工具都要问：它值得常驻上下文吗？不值得就做条件注册或元工具封装。
- **在 stdout 打调试日志**。这是 stdio MCP 最常见的低级事故，排查半天发现是一行 `console.log`。

工具和 Skill 不是替代关系，是分层关系。底层原子操作留 Tools，上层业务封装用 Skills，跨会话状态交给制品，稳定性交给 Harness——四层各司其职，上下文才够用。

---

## 如果这个项目帮到了你

- **点个 Star**：Gitee https://gitee.com/hustxiayuhong/CodeGen （无需登录代理，顺手一点）｜ GitHub https://github.com/hustxia/majiang-codegen —— 让更多开发者少写一天 CRUD
- **MCP Server 源码**：https://github.com/hustxia/majiang-codegen-mcp ，`majiang-codegen-mcp@0.2.1` 已发布
- **先看效果再决定**：https://hustxia.github.io/majiang-codegen/
- **想让我加哪条确定性规则**：去 https://github.com/hustxia/majiang-codegen-mcp/issues/9 留一句

本文主打热词：CodeMode / 元工具 / MCP Server / Agent Skills / 渐进式披露 / 上下文工程 / 确定性门禁。
