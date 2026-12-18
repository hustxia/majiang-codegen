# 简历项目经验 · 码匠 CodeGen 智能代码生成器

> 时间：2026.10 – 2026.12　｜　角色：核心开发（独立主导）

**项目名称**：码匠 CodeGen · 智能代码生成器平台（开源 majiang-codegen）  
**技术栈**：Java 21、Spring Boot 3.2.5、MyBatis-Plus、FreeMarker、Vue 3、Element Plus、Vite、Spring Cloud（Nacos / Gateway / OpenFeign / Seata）、Micrometer Tracing、MCP、Ollama  
**项目描述**：以数据库表结构为源，通过自然语言「一句话需求」自动生成可编译、可运行的 Spring Boot + Vue 全栈管理系统，覆盖建模、写盘、备份、回滚完整闭环。42 天迭代 67 个版本、255 次提交，源码约 7.3 万行，落地 5 个行业真实系统。

**核心工作**：

1. **智能生成流水线**：设计 9 步生成流水线与「AI 出骨架、规则补确定性」混合生成机制，将大模型建模耗时从 3m13s 压缩至 54s，提速约 3.6 倍。
2. **微服务与分布式事务**：主导 Spring Cloud 全家桶落地（Nacos / Gateway / Feign / Seata AT·TCC·本地消息表·SAGA / Micrometer Tracing），以 4 个 Agent 并行编写纯函数 Writer + 单点收口，38 项测试全绿。
3. **规格驱动与对账闭环**：构建 SDD 规格工件链（CONSTITUTION→SPEC→PLAN→TABLES→TASKS）与 Converge 逐列对账机制，解决「一句话生成跑偏」，实现规格缺失/冗余双向闭环。
4. **Agent 生态**：实现 MCP Server（5 工具 + 调用审计）与三层跨会话项目记忆（本地向量召回），将平台从人工工具升级为可被外部 Agent 调用的服务。
5. **质量体系**：建立零 diff 契约与三态开关，全量 693 单测 + 三道 CI 门禁 + 截图视觉回归 + 验收签名 + 发布链三重签名，大规模重构前后产物逐字节一致。
6. **规模化能力**：沉淀 250+ 套行业模板（覆盖 8828 张表）、10 个三态能力包，支撑 9 种生成模式与 5 个行业真实系统落地。

---

## 超精简版（3 条，适合空间紧张的简历）

**项目描述**：以表为源、自然语言驱动的全栈代码生成平台，42 天 67 版、源码 7.3 万行，落地 5 个行业系统。技术栈：Java 21 / Spring Boot 3 / Spring Cloud / Vue 3 / MyBatis-Plus / MCP。

- 设计 9 步生成流水线与「AI 出骨架、规则补确定性」混合生成机制，建模耗时提速 3.6 倍（3m13s→54s）。
- 主导 Spring Cloud 全家桶与分布式事务（Seata AT/TCC/本地消息/SAGA）落地，4 Agent 并行开发 + 单点收口，38 项测试全绿。
- 构建 SDD 规格对账闭环、MCP Server 与三层跨会话记忆，配套 693 单测 + CI 门禁 + 零 diff 契约，支撑 250+ 行业模板规模化交付。
