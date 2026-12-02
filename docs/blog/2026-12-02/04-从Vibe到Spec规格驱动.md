# 从 Vibe Coding 到 Spec Coding：我把 AI 代码生成器改成了规格驱动，SPEC 才是唯一事实源

> **代码仓库**：Gitee https://gitee.com/hustxiayuhong/CodeGen ｜ GitHub https://github.com/hustxia/majiang-codegen （觉得有用请点个 Star）
> **在线演示**：https://hustxia.github.io/majiang-codegen/ （浏览器直接看真实生成效果，无需安装任何东西）

12 月 2 日 CSDN 上有一篇选型长文很火，把 BMAD / SpecKit / Superpowers / OpenSpec 四个 SDD 工作流摆在一起对比；同一天掘金上也有一篇 OpenSpec 在订单状态机重构里的落地记录。两篇文章不约而同说了同一句话：**自然语言没有契约性**。

我维护的开源项目「码匠 CodeGen」做了一年多代码生成：输入表结构或一句话需求，输出可编译的 Spring Boot 3 + Vue3 全栈系统。直到 V9.35 引入 8 阶段工作台，我才承认一件事——**缺的不是生成能力，是规格层**。生成得快没有用，AI 按自己的理解把需求"补完"，你验收时才知道它补错了。

这篇文章讲我怎么把生成器改造成规格驱动，以及 SPEC 为什么必须是唯一事实源。

![一句话生成系统的演示动图](https://raw.githubusercontent.com/hustxia/majiang-codegen/main/docs/blog/images/majiang-mcp-demo.gif)

---

## 一、Vibe Coding 在真实工程里为什么会翻车

那篇 OpenSpec 落地记录里总结了三个痛点，和我这一年遇到的几乎一模一样。

| 痛点 | 现场表现 | 根因 |
| --- | --- | --- |
| 上下文漂移 | 对话几十轮后，AI 开始自由发挥，"带分页的列表"变成"带自动归档的列表" | 需求只活在对话里，窗口一长就滑出去 |
| 方案来回横跳 | 同一个需求跑三遍，出来函数式、类封装、消息队列三种架构 | 没有可对照的图纸，每次都是重新猜 |
| 验收没标准 | 你说"做得不错"，它就交差；你说"改一下"，它把整个模块重写 | 需求没有可测试的验收条件 |

最典型的一次：我让 AI 把"班级成员导入"改成支持 Excel，它顺手把审批流也重构了，理由是"这样更完整"。代码能跑，但没人知道为什么要改审批流。

**问题不在模型能力，在于输入没有契约。** "别影响退款流程"这句话，AI 的理解是"不要修改退款相关文件"，而我的意思是"退款流程的行为必须保持不变"——前者靠不碰文件就能满足，后者要求它在改状态机时验证所有下游分支。这两件事差着一个验收标准。

---

## 二、SPEC 在我这套 8 阶段里站在哪一层

V9.35 的工作台是一条 8 阶段状态机：

```text
Intake → Clarify → Spec → Plan → Model → Build → Verify → Handoff
 需求     澄清     规格   计划   建模    构建    验证    交付
```

我把规格层放在第 3 站，前后各有一道明确的边界：

- **Clarify 之前**：允许模糊。歧义被记录成澄清问题（例如 `Q002`），不猜测、不直接改下游。
- **Spec 确认之后**：SPEC 被锁定，后面 Plan / Model / Build / Verify 都只消费这份 SPEC，不再回头解释需求。
- **每个阶段的工件落库**，不活在聊天记录里。这是"唯一事实源"的物理前提——聊天记录会滑出上下文，数据库不会。

在 Claude Code / Cursor 里，这一步通过两个网关工具完成：`codegen_spec_save` 保存规格工件，`codegen_spec_confirm` 确认锁定。确认动作是三道人工卡点里的第一道。

三种做法的差别可以这样看：

| 维度 | Vibe Coding | 一般 SDD 工具（OpenSpec / SpecKit 等） | 码匠 CodeGen |
| --- | --- | --- | --- |
| 需求载体 | 对话 | 仓库里的 Markdown 规格 | 工作台里落库的 SPEC 工件 |
| 谁拍板 | 无 | 人工 review | SPEC 确认 / 门禁复核 / 交付签名三道卡点 |
| 下游消费 | AI 自行理解 | AI 读 specs 目录 | 状态机按阶段推进，工件可追溯 |
| 验收证据 | 没有 | 靠 AC 清单 | ZIP 包：run_summary / stages_detail / signature_record |

---

## 三、spec 怎么写才不是"中文伪代码"

我第一版 spec 是这样写的，被同事一句话打回来：

```markdown
## 取消订单
- 判断订单状态
- 如果状态是待支付，直接改状态
- 如果状态是已支付，调用退款服务
- 更新库存
```

这不是 spec，这是把脑子里的实现翻译成了中文。它描述的是"怎么做"，而且隐含了一堆没说清的分支。

改成规格驱动以后，格式固定成三块：**事实、提案、验收**。

```markdown
## R-01 班级成员 Excel 导入

### 事实（specs，可作为既定行为被依赖）
- 成员表唯一键为 (class_id, student_no)，重复导入必须幂等。
- 导入操作必须有操作人、操作时间、批次号三项审计字段。

### 提案（changes，需人工确认，确认前不得影响下游）
- 支持 .xlsx，单批上限 2000 行。
- 失败行写入错误明细表，不中断整批。

### 验收标准（可测试）
- AC1：同一文件导入两次，成员表行数不变，第二批全部标记为跳过。
- AC2：故意放入 1 行学号格式错误，其余行成功，错误明细表有且仅有 1 行。
- AC3：审计字段三列在生成代码中显式声明，不依赖 BaseEntity 隐式补齐。
```

**把"事实"和"提案"分开是关键。** 我踩过的坑是：所有内容堆在一个目录里，AI 会把"待讨论的新行为"当成"已经存在的既定行为"，直接改动下游依赖它的模块。现在 Clarify 阶段的歧义进澄清问题，Spec 阶段的提案必须等人工确认，状态机才允许推进。

还有一条经验：**spec 写可观测行为，不写实现路径**。"状态必须是 canceled 且库存回滚"是行为；"调用 updateStatus 再调用 refund"是实现。后者会把 AI 锁死在你已经过时的技术选型上。

---

## 四、第一道卡点：SPEC 确认

三道人工卡点的分工是这样的：

| 卡点 | 机器做什么 | 人做什么 |
| --- | --- | --- |
| SPEC 确认 | 汇总歧义、给出建议规格、标出事实与提案 | 拍板规格，决定哪些提案进入事实 |
| 门禁复核 | 确定性规则跑门禁，失败即 BLOCKER 阻断写盘 | 复核门禁报告，决定放行或驳回 |
| 交付签名 | 汇总截图巡检、差异对账、ZIP 证据包 | 最终签名，交付给下游 |

V9.37 的改动是给三个卡点都加了 AI 建议，但**最终拍板必须有人**。这不是不信任模型，而是责任划分——机器要对确定性负责，人要对意图负责。

关于"反向同步"（发现 Bug 或需求变更后先改文档再改代码）：目前我用状态机做了一个笨但有效的版本——**任何 SPEC 变更必须重新走 Clarify → Spec，起一个新的 run，不允许直接改代码**。旧 run 的工件和签名原样保留，可回放。自动反向同步是下一步，不装作已经有了。

---

## 五、可复现的操作：在 Claude Code 里跑一遍

配置只需要在 MCP 客户端加一段，服务端环境变量在需要平台能力时才填：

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

调用顺序：

```text
1. codegen_spec_save       保存规格工件（事实 / 提案 / AC）
2. codegen_spec_confirm    人工确认，锁定基线
3. codegen_workbench_run   按 8 阶段推进，卡点处暂停等确认
4. codegen_workbench_status 查询阶段状态与阶段工件
5. Handoff 导出 ZIP：run_summary + stages_detail + signature_record
```

不配 `CODEGEN_URL` 时，本地三个确定性工具（SQL 迁移体检 / 表结构差异 / DDL 护栏）仍然零配置可用，这点是故意设计的：**规格层可以有重形态，但入口必须轻**。

---

## 六、边界：SDD 不是银弹

说点实话：

- 小需求不值得走全套。改个按钮文案还写 SPEC，是仪式化，不是工程化。
- SPEC 质量决定输出质量。一份含糊的规格只会把含糊放大八倍。
- SDD 解决"做什么"，Harness 解决"怎么保证稳定执行"。两者不是替代关系——我上一篇文章写的是 Harness，这一篇写的是它上游的规格层。
- 8 阶段和 3 卡点意味着更多等待。换取的是跨会话不漂移、验收有依据、出问题能回放。

如果你正在用 Claude Code / Cursor，又被"上下文漂移、需求跑偏、验收没标准"折磨，可以先只做一件事：**把需求从对话里抽出来，写成带验收标准的结构化文档，再让 AI 动手**。工具不重要，这一步最重要。

---

## 如果这个项目帮到了你

- **点个 Star**：Gitee https://gitee.com/hustxiayuhong/CodeGen （无需登录代理，顺手一点）｜ GitHub https://github.com/hustxia/majiang-codegen —— 让更多开发者少写一天 CRUD
- **国内克隆**：`git clone https://gitee.com/hustxiayuhong/CodeGen.git`
- **先看效果再决定**：https://hustxia.github.io/majiang-codegen/
- **想让我补哪块规格能力**：去 https://github.com/hustxia/majiang-codegen/issues/8 留一句，这条 issue 也在征集 Pages 演示改进

本文主打热词：SDD / 规格驱动开发 / Vibe Coding / Spec Coding / OpenSpec / 上下文漂移 / SPEC 唯一事实源。
