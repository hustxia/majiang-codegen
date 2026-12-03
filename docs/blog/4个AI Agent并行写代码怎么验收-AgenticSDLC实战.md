# 4 个 AI Agent 并行写代码，我怎么验收：Agentic SDLC 在真实项目里的落地

> **代码仓库**：Gitee https://gitee.com/hustxiayuhong/CodeGen ｜ GitHub https://github.com/hustxia/majiang-codegen （觉得有用请点个 Star ⭐）
> **在线演示**：https://hustxia.github.io/majiang-codegen/ （浏览器直接看真实生成效果，无需安装任何东西）

2026 年 GitHub Universe 把一个词推上了台面：**Agentic SDLC**——软件交付从"人写代码、AI 补全"，变成了"人定义任务、Agent 执行交付"。CSDN 热榜上"多智能体协同""Agent 开发实战"的文章阅读量翻了一倍不止，但绝大多数还停留在"让两个 Agent 聊天"的 Demo 层面。

这篇文章不讲概念。我拿自己开源的代码生成器做了一次真实的多 Agent 并行开发：**4 个 AI Agent 并行编写 Spring Cloud 全家桶的代码生成模块，主 Agent 收口接线，最终 38 项专项测试全绿**。全过程踩的坑、验收方法，全部如实记录。

---

## 一、任务是什么

给代码生成器加"微服务 + 分布式事务"产物支持，涉及四块互相独立的代码生成逻辑：

| 分工 | 产出内容 |
|---|---|
| Agent 1（Cloud） | Nacos 配置、Gateway 路由、docker-compose、父 pom 依赖注入 |
| Agent 2（Feign） | Feign 客户端、降级类、超时配置、网关鉴权过滤器、auth 透传拦截器 |
| Agent 3（Tx） | 事务策略选型、TCC 服务骨架、本地消息表、幂等守卫、txId 透传 |
| Agent 4（Observability） | Micrometer Tracing 配置、traceparent 透传、异步任务装饰器、跨模块联调测试 |

四块共享同一份输入（`GenScaffoldDTO`），产出互不依赖的文件内容——这正是可以并行的前提。

## 二、并行之前，先把"纯函数"画出来

多 Agent 并行最容易翻车的地方不是 Agent 写不好代码，而是 **Agent 之间互相踩文件**。我的做法是：先由主 Agent 定义一条硬边界——

```java
// 每个 Writer 只做一件事：输入 DTO，输出字符串内容。无 IO、无状态、无副作用。
public interface ScaffoldWriter {
    /**
     * @param pkg      目标包名
     * @param stem     工程名（用于 artifact / nacos dataId）
     * @param ctx      本次的生成上下文（端口、服务名列表、开关）
     * @return 文件相对路径 -> 文件内容
     */
    Map<String, String> write(String pkg, String stem, ScaffoldContext ctx);
}
```

三个约束写进每个 Agent 的任务书：

1. **禁止碰文件系统**：只返回 `Map<路径, 内容>`，写盘由主 Agent 统一执行；
2. **禁止互相引用**：Agent 2 不知道 Agent 1 存在，重名文件视为接线冲突，接线时裁决；
3. **每个 Writer 必须自带单测**：不接环境、不起 Spring 上下文，纯断言产物内容。

这样四个 Agent 的产出天然可并行、可单测、可回滚——**Agent 并行的前提不是"任务切得开"，而是"产物形状一致"**。

## 三、上下文工程：给 Agent 的任务书里放什么

每个 Agent 拿到的上下文是精心裁剪过的，不是整个代码库扔进去：

```
【必须包含】
- 接口签名契约（Writer 接口 + DTO 字段表，逐字段列出类型与含义）
- 命名约定（类名前缀 Scaffold、文件路径模板、包名规则）
- 已有同类代码样例（给 1 个已完成的 Writer 做参照）
- 禁止事项（禁止 IO、禁止修改共享类、禁止引入新依赖——依赖由主 Agent 统一注入 pom）

【明确不包含】
- 其他 Agent 的任务书（避免风格互相污染）
- 全库代码（约 7 万行，塞进去只会稀释注意力）
```

这就是 2026 年社区说的 **Context Engineering**：上下文不是越多越好，是越准越好。四个 Agent 用同一份契约、不同的领域样例，产出风格才能对齐。

## 四、主 Agent 收口：接线才是真正的难点

四个 Agent 交付后，主 Agent 做三件事：

**1. 接线**：把 Writer 挂进生成流水线，处理三类冲突——

- 方法签名冲突：增强版 UserContext 的 `getUserId()` 返回 String，与原版 Long 冲突 → 改名 `GatewayUserContext` 独立落盘；
- 路由重复：Gateway 路由表被两个 Writer 各写了一份 → 修正为每条路由一个 Path 定义；
- 开关联动：`testEnabled` 的语义变成 `(!multi || cloudOn)` → 接线时统一定义。

**2. 接线契约测试**：不测 Writer 内容，测"挂得对不对"：

```java
@Test
void cloudEnabled_shouldProduceGatewayRoute() {
    GenScaffoldDTO dto = baseDto().cloudEnabled(true).build();
    Map<String, String> files = service.generate(dto);
    assertTrue(files.containsKey("gateway/src/main/resources/application.yml"));
    assertTrue(files.get("gateway/src/main/resources/application.yml").contains("/order/**"));
}

@Test
void cloudDisabled_shouldKeepMonolith() {
    // 关闭开关后，产物必须与旧版逐字节一致（零 diff 契约）
    assertEquals(monoFiles, service.generate(baseDto().cloudEnabled(false).build()));
}
```

**3. 端到端验证**：真实跑一次生成，检查产物可编译、目录层级正确、docker-compose 服务齐全。

## 五、验收结果与踩坑实录

最终验收链：**31 个 Writer 单测 + 5 个接线契约测试 + 2 个端到端测试 = 38 项全绿**。

过程中翻的车，比成功更值得记：

| 坑 | 现象 | 根因与修法 |
|---|---|---|
| 零 diff 契约被打破 | 关闭新开关后，产物仍比旧版多了几行 | 某个 Writer 无条件输出文件；接线层改为按开关过滤 |
| Agent 擅自改共享类 | 两个 Agent 都给 UserContext 加了方法，签名打架 | 任务书里"禁止修改共享类"必须加粗；冲突靠接线改名解决 |
| 端到端路径少一层 | 测试找不到生成目录 | 产物路径多了 `backendModule` 层级，测试断言没同步 |
| 脏工作区污染全量测试 | 其他会话的半成品代码导致 `mvn test` 失败 | 并行开发期间必须先确认工作区干净，再跑全量门禁 |

## 六、可复用的结论

1. **能并行的不是"人"，是"纯函数"**。先把产物形状定义死，再拆 Agent；反过来先拆 Agent 再定契约，一定翻车。
2. **Agent 数量上限 = 冲突域数量下限**。四个 Writer 互不引用是并行安全的前提，有共享状态的任务宁可串行。
3. **验收代码必须由主 Agent 写**，不能让执行 Agent 自测自验——既是职责分离，也是把"Agent 写的测试"当第一等公民放进 CI 门禁。
4. **上下文给样例不给全库**。一个高质量参照样例，比十万行代码上下文的产出一致性高得多。

这套"纯函数 Writer + 单点收口 + 契约测试"的模式，已经作为能力内置在我的开源代码生成器里——你生成微服务工程时，走的正是这条流水线。生成作业的编排界面长这样：

![AI 生成工作台](images/10-workbench.png)

---

## 如果这个项目帮到了你

- **点个 Star** ⭐：Gitee https://gitee.com/hustxiayuhong/CodeGen （无需登录代理，顺手一点）｜ GitHub https://github.com/hustxia/majiang-codegen —— 让更多开发者少写一天 CRUD
- **国内克隆**：直接用 Gitee 镜像：`git clone https://gitee.com/hustxiayuhong/CodeGen.git`
- **先看效果再决定**：[在线演示](https://hustxia.github.io/majiang-codegen/) 展示真实生成系统的首页与数据看板
- **遇到问题**：提 [Discussions](https://github.com/hustxia/majiang-codegen/discussions) 或 Issue，我会回复
