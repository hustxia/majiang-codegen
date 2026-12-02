# Harness 落地实录：我用 8 阶段状态机 + 3 个人工卡点，让 AI 生成的 Spring Boot 代码敢进主干

> **代码仓库**：Gitee https://gitee.com/hustxiayuhong/CodeGen ｜ GitHub https://github.com/hustxia/majiang-codegen （觉得有用请点个 Star）
> **在线演示**：https://hustxia.github.io/majiang-codegen/ （浏览器直接看真实生成效果，无需安装任何东西）

12 月 2 日 CSDN 上最火的 AI 工程词不是「Prompt」，也不是「Agent」，而是 **Harness**。一篇 DevPress 热文里那句被反复转述的话很扎心：*只要你做的不是模型本身，那你搭的东西大概率就是 Harness。*

行业里现在通行一个公式：`Agent = Model + Harness`。模型负责聪明，Harness 负责让你敢把它的输出放进主干。GitHub 那天的前 15 个 trending 项目里，增长最快的也是 skill 包、MCP 和代码审查——全是「外层机制」，没有一个是新模型。

我维护的开源项目「码匠 CodeGen」用一年多时间做了一件事：输入数据库表结构或一句话需求，生成可编译、可运行的 Spring Boot 3 + Vue3 全栈系统。但直到 V9.37，它才真正回答那个让人睡不着的问题：**AI 生成的代码，谁敢直接合？**

答案不是「再调一次提示词」，而是把整套 Harness 装上去。

---

## 一、先看一眼这条链长什么样

![一句话生成系统的演示动图](https://raw.githubusercontent.com/hustxia/majiang-codegen/main/docs/blog/images/majiang-mcp-demo.gif)

V9.35 引入的 AI 生成工作台是一条 **8 阶段状态机**：

```
Intake → Clarify → Spec → Plan → Model → Build → Verify → Handoff
 需求     澄清     规格   计划   建模    构建    验证    交付
```

每个阶段的工件都落库，不活在聊天记录里。V9.37 把它从「能跑」推进到「能审计」：护栏、门禁、签名三个卡点都带 AI 建议，但最终拍板必须有人。

这里有个设计原则我踩过坑才想明白：**每一道关都不重新实现前一道的能力**。门禁只调 `QualityGateService.run(ids)`，巡检复用 `InspectService`，签名复用同一个 `sign(dto)`。编排层只做状态迁移和证据汇总——一旦编排层开始写业务规则，它就会变成第二套没人敢改的逻辑。

---

## 二、三个卡点：AI 给建议，人做决定

| 卡点 | 位置 | AI 做什么 | 人必须做什么 | 系统怎么拦 |
|---|---|---|---|---|
| **Spec 确认** | Clarify → Spec | 召回跨会话记忆，生成规格草稿与澄清问题 | 确认/修改需求边界 | 未显式 confirm 不得进 Plan |
| **门禁复核** | Build → Verify | 对 BLOCKER 给出 错误→正确 修复建议 | 裁决「真问题 / 误报」并放行 | 命中 BLOCKER 阻断写盘 |
| **交付签名** | Verify → Handoff | 汇总四张表与证据包 | PASS 或 REJECT 并留痕 | 缺前置状态直接 400，SIGNED/REJECTED 为终态 |

第三个卡点最容易做假。很多系统的「审批」只是一个表单，谁都能点通过。我们的实现里，想签 PASS，链必须处于 `INSPECT_PASS`（门禁与巡检双通过）；想 REJECT，任意未签名态都可以驳回——因为门禁失败的产物恰恰最需要被驳回。

这个细节是联调时改出来的：最初把「绑定巡检任务」写成签名前置条件，结果门禁 FAIL 的链连驳回都做不到。一个从来不 BLOCK 的门禁，等于没接。

---

## 三、门禁：确定性规则管概率化生成

Harness 文章里反复出现一句话：**闸门退出码即控制流**。我们的门禁在写盘之前执行，命中 BLOCKER 就中止落盘，报告落 `gen_quality_report`，行级明细落 `gen_quality_issue`，每条带文件路径、行号、规则编码和修复示例。

接口很薄：

```java
public interface QualityGateService {
    /** 扫描指定表的渲染产物并落报告，命中 BLOCKER 由调用方中止落盘 */
    GenQualityGateVO run(List<Long> ids);
    /** 报告详情（含行级明细） */
    GenQualityGateVO reportDetail(Long reportId);
}
```

真实联调时，这一关真拦住过东西。我做 V9.30 全链路冒烟，想找一张「门禁能 PASS」的表跑通后续链路，连试 5 张表，全部命中同一条规则 **Q002**：生成的测试类查询漏了 `deleted=0`，在逻辑删除的表上会查出已删数据。

不是误报。产物确实这么生成了，门禁也确实拦住了。最后我只能放弃「接口层跑通 PASS 链」这个目标，改用种子里的全绿链覆盖 PASS 分支——因为真实产物就是过不了门禁。

这件事比任何指标都让我确信：Harness 的价值不在于让 AI 更聪明，而在于让 AI 的错误**可控地失败**。

---

## 四、证据包：每次交付都能回放

V9.37 新增了验收报告 ZIP 导出，里面是三件套：

- `run_summary` — 本次运行的项目、阶段、耗时、结论
- `stages_detail` — 8 个阶段逐条工件与状态迁移
- `signature_record` — 谁在什么时候签了什么，含 PASS/REJECT 与意见

对应的 MCP 工具也同步补上了：`codegen_workbench_run` 启动编排，`codegen_workbench_status` 查当前状态。也就是说，你可以在 Claude Code / Cursor 里一句话发起，然后拿回一个可回放的证据包，而不是一段聊完就散的对话。

```json
{
  "name": "codegen_workbench_status",
  "arguments": { "runId": 1024 }
}
```

顺手说一句：AI 建议只出现在护栏和门禁两个卡点，**不会替人签名**。这是刻意的边界。模型可以给理由，责任必须落到人。

---

## 五、它和「又一个 Prompt 框架」有什么不同

三点，都是被真实项目逼出来的：

1. **工件落库，不落聊天记录**。跨会话记忆召回依赖的是 SDD 工件链，不是把上一轮对话再塞一遍。
2. **确定性规则与概率化生成分离**。52 条门禁规则是代码，不是提示词；LLM 只对命中项给解释和建议。
3. **终态不可变**。`SIGNED` / `REJECTED` 之后禁止再改，想重来就开新 run。审计链一旦可回写，就没有审计了。

---

## 六、怎么亲手试

- 在线看效果（免安装）：https://hustxia.github.io/majiang-codegen/
- 本次对应的 Release：**https://github.com/hustxia/majiang-codegen/releases/tag/9.37**（changelog 覆盖 V9.34~V9.39）
- 操作文档：[全流程演示](https://github.com/hustxia/majiang-codegen/blob/main/docs/operations/%E5%85%A8%E6%B5%81%E7%A8%8B%E6%BC%94%E7%A4%BA-%E6%93%8D%E4%BD%9C%E6%96%87%E6%A1%A3.md)
- MCP 卫星仓：https://github.com/hustxia/majiang-codegen-mcp

如果你也在给自家 AI 编码工具搭 Harness，我建议先别急着加 skill。先回答一个问题：**它有没有一个「从来不 BLOCK 就说明没接」的门禁？** 没有的话，模型再强也只是把风险放大器接得更快。

---

## 如果这个项目帮到了你

- **点个 Star**：Gitee https://gitee.com/hustxiayuhong/CodeGen （无需登录代理，顺手一点）｜ GitHub https://github.com/hustxia/majiang-codegen —— 让更多开发者少写一天 CRUD
- **国内克隆**：`git clone https://gitee.com/hustxiayuhong/CodeGen.git`
- **先看效果再决定**：[在线演示](https://hustxia.github.io/majiang-codegen/)
- **遇到问题**：提 [Discussions](https://github.com/hustxia/majiang-codegen/discussions) 或 Issue，我会回复
