# AI 生成的代码谁敢直接上线？我给代码生成器加了"门禁 → 巡检 → 签名"三道关

> **代码仓库**：Gitee https://gitee.com/hustxiayuhong/CodeGen ｜ GitHub https://github.com/hustxia/majiang-codegen （觉得有用请点个 Star ⭐）
> **在线演示**：https://hustxia.github.io/majiang-codegen/ （浏览器直接看真实生成效果，无需安装任何东西）

2026 年 11 月的 GitHub Trending 有个很明显的信号：15 个热门项目里 13 个和 Agent 有关，增长最快的不是"再写一个模型"，而是**技能包、MCP 和代码评审**。CSDN 热榜上同样扎堆出现"AI Agent 工程化""MCP""AI 生成代码质量""上下文工程"这些词。

但热词之外，一线开发者真正卡住的问题只有一个：**AI 生成的代码，谁敢直接上线？**

我维护的开源项目「码匠 CodeGen」做了一年多的代码生成——一句话生成可编译、可运行的 Spring Boot 3 + Vue3 全栈系统，已经跑出智慧警务（64 页 / 79 表）、服装 ERP（71 页）、智慧 HR（68 页）、制造业 MES（68 页）等真实系统。但在 2026 年上半年之前，它回答不了上面那个问题：生成完就结束了，好不好用、能不能上线，靠人肉看。

今年 11 月，我用三个版本（V9.24 → V9.29 → V9.30）把这件事补成了一条闭环：**门禁 → 巡检 → 签名**。这篇讲这套闭环的设计与真实联调结果，包括几个翻车现场。

---

## 一、先看结果：一条能"出厂"的链长什么样

![验收巡检看板实机截图](V9.29-验收巡检看板-实机验证.png)

一条交付链的状态机是这样的：

```
INIT ──跑门禁──> GATE_FAIL（可重跑）
       └──────> GATE_PASS
GATE_PASS ──跑巡检──> INSPECT_PASS（全部页面通过）
            └─────> 停留 GATE_PASS（有失败页，可重试）
INSPECT_PASS ──签名 PASS──> SIGNED（终态）
任意未签名态 ──签名 REJECT──> REJECTED（终态）
```

三道关各自守一件事：

| 关卡 | 守什么 | 实现方式 | 失败时的行为 |
|---|---|---|---|
| 质量门禁 | 生成代码本身有没有硬伤 | 确定性规则 + LLM 复核，52 条可执行规则 | 命中 BLOCKER 直接阻断写盘，给行级 ❌→✅ |
| 逐页巡检 | 生成系统跑起来有没有错 | CDP 直连浏览器逐页打开，收集四类错误 | 任务不通过，签名被拒 |
| 人工签名 | 谁为这次交付负责 | PASS / REJECT 留痕，绑定任务与结论 | 缺卡点想签 PASS 直接 400 |

核心设计原则只有一条：**每一道关都不重新实现前一道的能力**。门禁调 `QualityGateService.run(ids)`，巡检复用 `InspectService.createTask/run`，签名复用 `InspectService.sign(dto)`。链服务只做状态迁移和证据汇总——这样三套能力各自可单测、可复用，联调层不会变成第二套业务逻辑。

---

## 二、第一关：门禁不是"给个评分"，是能拦住写盘

很多 AI 编程工具的"代码检查"只是列一堆建议，你点不点"修复"都能继续。这在生产里等于没有。

我们的门禁在**写盘之前**执行，命中 BLOCKER 就中止落盘。报告落 `gen_quality_report`，行级明细落 `gen_quality_issue`，每一条都带文件路径、行号、规则编码和 ❌→✅ 的修复示例。

接口很薄：

```java
public interface QualityGateService {
    /** 扫描指定表的渲染产物并落报告，命中 BLOCKER 由调用方中止落盘 */
    GenQualityGateVO run(List<Long> ids);
    /** 报告详情（含行级明细） */
    GenQualityGateVO reportDetail(Long reportId);
}
```

真实联调的时候，这一关真拦住了东西。我在做 V9.30 全链路冒烟时，需要找一张"门禁能 PASS"的表来跑通后续链路，于是连试了 5 张不同的表。结果全部命中同一条规则 **Q002**：生成的测试类查询漏了 `deleted=0`，在逻辑删除的表上会查出已删数据。

这不是误报。产物确实这么生成了，门禁也确实拦住了。最后我只能放弃"接口层跑通 PASS 链"这个目标，改用种子里的全绿链覆盖 PASS 路径——因为**真实产物就是过不了门禁**。

这件事给我的感受比任何指标都深：门禁有没有价值，不看它能报多少问题，看它会不会让你难受。一个从来不 BLOCK 的门禁，等于没接。

---

## 三、第二关：巡检要抓"跑起来才知道"的问题

静态检查过了，不代表系统能用。生成的 62 个页面里，可能某个页面 console 一堆报错、某个列表明明有数据却显示空表格、某个改版把布局搞崩了——这些只有打开浏览器才知道。

V9.29 的巡检服务做了这几件事：

- **CDP 直连 Chrome**，逐页打开目标系统，不引入 Playwright 等新依赖；
- 收集四类错误：`console_err` / `page_err` / `http_err` / `failed_req`，另加截图与耗时；
- **空表格检测用双条件**：表格 0 行 **且** 分页总数 N>0，才判异常。只凭"表格为空"会误报一大堆本来就没数据的页面；
- **视觉回归**：把当前截图和基线做像素采样比对，差异率严格大于阈值（默认 0.15）才判崩坏，阈值可配；
- 结果落四张表：任务、页面明细、基线、签名留痕，全部带审计列。

巡检执行器的约定写在类注释里，是目前这套东西最值得抄的部分：

```java
/**
 * 复用 scripts/inspect-page.mjs（CDP 直连，无新增 npm 依赖）；
 * 脚本 stdout 为单个 JSON（四类错误数组 + 空表格 + 截图路径），退出码 0/1/2；
 * ok 不含 httpErrors，故本类自行统计四类错误判失败；
 * --path 以独立 argv 传参，不经 shell，无 Git Bash 路径转换问题；
 * 视觉比对用 java.awt.image 采样像素差异率，阈值严格大于才判崩坏。
 */
```

这几行注释每一行背后都有一个坑，第二篇我会单独拆开讲。

视觉比对的阈值边界是刻意设计的：**严格大于**才算崩坏。等于阈值时不报警，避免正常的小幅渲染抖动把整条链卡死。视觉回归只负责抓"明显崩坏"，不追求像素级完全一致——这是它能长期跑下去的前提。

---

## 四、第三关：签名是"人在回路"，不是走个表单

GitHub 热榜上今年很明确的趋势是 **Agentic SDLC**：人从"写代码的人"变成"审批 Agent 产出的人"。审批要能追责，就必须留痕。

我们的签名卡点复用同一个 `InspectService.sign(dto)`，链服务只在状态校验上做文章：

- 想签 **PASS**：链必须处于 `INSPECT_PASS`（门禁和巡检双通过）；
- 想签 **REJECT**：任意未签名态都可以驳回；
- 签名写入 `gen_inspect_signature`，同时回写链的 `signature_id / sign_conclusion / sign_by / sign_time`；
- `SIGNED` 和 `REJECTED` 都是终态，禁止再改。

这里我在联调时改过一次真实缺陷。最初的实现把"绑定巡检任务"写成了签名的前置条件——这意味着**门禁 FAIL 的链连驳回都做不到**。但门禁失败的产物恰恰是最需要被驳回的。改成 REJECT 不依赖巡检任务后，逻辑才自洽：

```java
if (passSign && !GenReleaseChain.STATUS_INSPECT_PASS.equals(chain.getStatus())) {
    throw new BusinessException(400,
        "PASS 签名要求链状态为 INSPECT_PASS（门禁与巡检双通过），当前 " + chain.getStatus());
}
// REJECT 不要求绑定巡检任务：门禁直接失败的链也必须能驳回
```

这就是"人在回路"和"人在走流程"的区别：审批人应该在任何异常态下都有明确的动作可做，而不是被系统卡在一个没有出口的状态里。

---

## 五、两个真实翻车现场

### 坑 1：雪花 ID 直接返回给前端，JS 精度丢了

联调时创建链成功，但后续所有接口全是 404。查了半天，发现浏览器把 `2127221083682717700` 解析成了 `...698`——JavaScript 的 `Number` 只有 53 位精度，装不下雪花 ID。

**错误写法**：

```java
@PostMapping
public Result<Long> create(@RequestBody @Valid ReleaseChainCreateDTO dto) {
    return Result.ok(releaseChainService.create(dto));
}
```

**修复**：主键在 HTTP 边界统一字符串化。不仅返回值要改，**请求体里的表 ID 也必须传字符串**，否则前端照样丢精度。

```java
@PostMapping
public Result<String> create(@RequestBody @Valid ReleaseChainCreateDTO dto) {
    return Result.ok(String.valueOf(releaseChainService.create(dto)));
}
```

这条已经写进项目的接口约定：`Long` 主键字符串化下发，分页接口 POST + JSON body，错误也是 HTTP 200 + `body.code`。

### 坑 2：DDL 漏了 BaseEntity 的审计列

页面表建完后，`selectById` 直接报 `Column not found`。原因很简单：实体继承 `BaseEntity`，包含 `id / createTime / updateTime / createBy / updateBy / deleted`，但 DDL 里少写了 `create_by` 和 `update_by`。

修法没有技巧，就是把审计列补齐，并把"DDL 必须含全部审计列"写进设计文档的全局约束。这类坑只有踩过一次才会真的记住。

---

## 六、这套东西的边界，说清楚

我不想把它吹成万能方案：

- **确定性来自表结构，不来自提示词**。LLM 负责理解业务意图，但同一张表无论用哪个模型，产出结构一致——这是"表驱动"而不是"提示词驱动"的价值；
- **视觉回归只测明显崩坏**。字体抗锯齿、动画帧差异都会引入噪声，所以阈值默认 0.15 且可配；
- **门禁的 LLM 复核只做警告，不阻断**。误报成本低，漏报成本高，这个取舍不能反；
- **巡检需要种子数据**。空库巡检出来的"零 console 错误"没有意义，所以每期都配套测试数据工厂。

---

## 七、接下来做什么

这条链是 V4.30「质量闭环版」的最后一环。按 2026-11-28 定的日期版规划，后面还有两个版本：

- **V1.30 开放底座**（2027-01-30）：SDD 规格工件链、行业范式模板市场、MCP Server，把生成能力变成 Agent 可调用的开放产品；
- **V4.30 质量闭环**（2027-04-30）：护栏、门禁、后处理、验收、集成发布——就是本文这条链；
- **V7.30 生成工作台**（2027-07-30）：跨会话记忆、本地模型路由降本、团队协作与 License。

全案唯一的硬指标放在最后：第二个同类系统的人日 ≤ 第一个的 60%。能不能做到，要靠这条链把质量责任收敛下来之后才有资格谈。

---

## 如果这个项目帮到了你

- **点个 Star** ⭐：Gitee https://gitee.com/hustxiayuhong/CodeGen （无需登录代理，顺手一点）｜ GitHub https://github.com/hustxia/majiang-codegen —— 让更多开发者少写一天 CRUD
- **国内克隆**：直接用 Gitee 镜像：`git clone https://gitee.com/hustxiayuhong/CodeGen.git`
- **先看效果再决定**：[在线演示](https://hustxia.github.io/majiang-codegen/) 展示真实生成系统的首页与数据看板
- **遇到问题**：提 [Discussions](https://github.com/hustxia/majiang-codegen/discussions) 或 Issue，我会回复
