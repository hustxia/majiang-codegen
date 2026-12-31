<div align="center">
  <img src="docs/assets/majiang-logo-light.svg" alt="码匠 CodeGen — Harness for AI-generated code" width="480" />
</div>

# 码匠 CodeGen — 给 AI 写代码装 Harness：8 阶段 + 3 个人工卡点 + 可回放证据链

**[在线演示](https://hustxia.github.io/majiang-codegen/)** · **[GitHub](https://github.com/hustxia/majiang-codegen)** · **[English](README.md)** · **[MCP Server](https://github.com/hustxia/majiang-codegen-mcp)**

> **AI 写的代码，你敢直接合吗？** 码匠 CodeGen 给整条路径装上 Harness：SPEC → 护栏 → 生成 → 质量门禁 → 截图验收 → Converge 对账 → 验收签名。**8 阶段编排 + 3 个人工卡点 + 确定性门禁 + 可回放证据链**——底层的生成器把一句话或一份 DDL 变成可编译的 Spring Boot 3 + Vue3 系统（真实 `javac` 自检、标记块合并、回滚账本、206 语言 i18n），可由 AI 助手或 **MCP Server** 驱动。

> ⭐ **帮你省下了写 CRUD 的时间？[点个 Star](https://github.com/hustxia/majiang-codegen)，让更多开发者少写一天。**

[![version](https://img.shields.io/badge/V9.39-blue)](https://github.com/hustxia/majiang-codegen/releases) [![verify](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml) [![i18n contract](https://github.com/hustxia/majiang-codegen/actions/workflows/i18n-contract.yml/badge.svg?branch=main)](https://github.com/hustxia/majiang-codegen/actions/workflows/i18n-contract.yml) [![tests 693](https://img.shields.io/badge/tests-756%20passing-green.svg)](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml) [![MCP server](https://img.shields.io/badge/MCP-server-purple.svg)](https://github.com/hustxia/majiang-codegen-mcp) [![License: MulanPSL-2.0](https://img.shields.io/badge/License-MulanPSL--2.0-blue.svg)](LICENSE)

---

> **从 DDL 到一个跑得起来的系统 —— 全部真实截图，绝非示意图。**
> 导入数据库表结构，一次生成可编译的 Spring Boot + Vue3 全栈代码，
> 带菜单、权限、多语言。前后端零漂移。

> **参与 Roadmap：** [你最想生成哪个行业系统？](https://github.com/hustxia/majiang-codegen/issues/7) —— 留一条评论，你的场景会直接进入候选池。

[![CodeGen 一句话建系统全流程动图](docs/images/showcase/demo.gif)](docs/images/showcase/demo.gif)

---

## 60 秒启动

```bash
# 1. 建库 + 初始化
mysql -uroot -p -e "CREATE DATABASE gen_platform DEFAULT CHARSET utf8mb4;"
mysql -uroot -p gen_platform < docs/sql/V1.0__init.sql

# 2. 跑后端（DB_PASSWORD 与 JWT_SECRET 均无公开默认值）
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
export DB_PASSWORD='<你的 MySQL 口令>'
export JWT_SECRET=$(openssl rand -hex 32)   # 至少 32 字符；缺失或使用公开默认串会直接拒绝启动
mvn package -DskipTests && java -jar target/codegen-server.jar
# 首次启动会在后端日志中打印 admin 的一次性随机口令

# 3. 跑前端
cd ../codegen-web && npm install && npm run serve
# 打开 http://localhost:9530  →  admin + 启动日志中的一次性随机口令
```
> **Docker Compose**：`cp .env.example .env`，填入 `DB_PASSWORD` 与 `JWT_SECRET` 后执行
> `docker compose up -d --build`。3306/8120 默认只绑定 `127.0.0.1`，缺少口令或密钥时
> compose 直接报错退出；初始管理员口令见 `docker compose logs codegen-server`。详见
> [Docker 快速开始](docs/quick-start-docker.md)。

---

## 和同类生成器 / 低代码平台的区别

| 维度 | 传统生成器 | 低代码平台 | CodeGen |
|---|---|---|---|
| 输入 | 单表配置 | 拖拽建模 | **DDL / 直连数据库** |
| 前后端漂移 | 手工对齐 | 平台锁死 | **同一份元数据 → 零漂移** |
| 编译自检 | 少见 | 平台内部 | **真实 `javac` 自检** |
| 存量合并 | 覆盖风险 | 平台锁死 | **标记块 + 三路合并** |
| 回滚 | 无 | 平台快照 | **四态账本 + 一键回滚** |
| 国际化 | 事后补 | 部分 | **206 语言框架，12 种专业翻译** |
| 交付物 | 代码片段 | 平台应用 | **可编译、可运行的完整工程** |
| AI Agent 接入 | 无 | 封闭生态 | **MCP Server —— 可从 Claude Code / Cursor / Cline 直接调用** |
| SQL 迁移安全 | 人工审查 | 无 | **独立 MCP 线性检查器：幂等 DDL + 版本字典序陷阱检测** |

**跳转：** [实战截图](#实战截图-用-codegen-生成的系统) · [MCP 与 AI 编程](#mcp-与-ai-编程助手) · [快速上手](#十快速上手) · [最新更新](#十二最新更新) · [Release 订阅](https://github.com/hustxia/majiang-codegen/releases)

> 📖 **MCP 调用示范文档**：[`docs/MCP调用示范.md`](docs/MCP调用示范.md) —— 两套 Server 的客户端配置、完整 JSON-RPC 报文、8 个工具参数表、端到端实战与错误排查，可直接复制运行。

---

<a id="mcp"></a>

## MCP 与 AI 编程助手

> **MCP（模型上下文协议）是 2026 年下半年 GitHub Trending 增长最快的品类** —— 它是 AI 编程助手与开发工具对话的标准协议。码匠 CodeGen 提供**两个 MCP 入口**：平台内置 Server 与独立 SQL/DDL 护栏 Server。
>
> 📖 **完整调用示范（可复制的 JSON-RPC 报文、8 个工具参数表、端到端实战、错误排查）：[`docs/MCP调用示范.md`](docs/MCP调用示范.md)**

**1. 平台内置 MCP Server**（Java，Streamable HTTP，V9.23 起）—— 5 个工具 + 调用审计，用于 Agent 驱动的 SDD 流水线：

| 工具 | 用途 |
| --- | --- |
| `codegen_spec_save` | 保存 SDD 规格工件新版本 |
| `codegen_spec_confirm` | 确认规格工件（需显式确认） |
| `codegen_converge_run` | 运行 SDD 工件对账 |
| `codegen_pipeline_run` | 执行一句话建系统流水线 |
| `codegen_pipeline_status` | 查询流水线状态 |

**2. 独立 MCP Server** —— [`hustxia/majiang-codegen-mcp`](https://github.com/hustxia/majiang-codegen-mcp)：轻量 **TypeScript stdio** 服务（Node ≥20），Claude Code / Cursor / Cline / Trae 都能接，无需 Java 环境：

```bash
# 零配置接入（已发布到 npm）：
#   { "command": "npx", "args": ["-y", "majiang-codegen-mcp"] }
# 或全局安装：npm i -g majiang-codegen-mcp
# 贡献者源码构建：
git clone https://github.com/hustxia/majiang-codegen-mcp.git && cd majiang-codegen-mcp
npm install && npm run build
# MCP 客户端命令：node <path>/dist/server.js
```

| 工具 | 用途 |
| --- | --- |
| `sql_migrate_check` | 检出非幂等 `ADD COLUMN`（MySQL 1060）和版本字典序陷阱（`V9.21.1` 排在 `V9.21` 前、`V6.10` 排在 `V6.1` 前） |
| `table_diff` | 解析并对比两份 DDL 的列差异 |
| `ddl_guard` | 28 条行业规则 + DDL 契约检查（审计列撞名、状态/备注覆盖率 ≥85%、单表 ≥8 列、snake_case） |
| `codegen_*_proxy`* | 转发调用到平台内置 MCP（设置 `CODEGEN_URL` 后启用） |

> 这是**给 AI 生成的 SQL 加护栏**：确定性规则在前，LLM 推理在后 —— 与当下星标最高的代码审查工具采用同样的混合架构。已对 47 个真实迁移脚本做检查，24 项发现与已知事实吻合，并新发现 `V6.10` / `V6.1` 排序陷阱。

---

> **多语言支持**：生成的系统内置整页国际化，框架覆盖 **206 种语言**；其中 **12 种为专业翻译**（zh-CN、en-US、ja-JP、ko-KR、fr-FR、de-DE、es-ES、ar-SA、ru-RU、pt-BR、id-ID、vi-VN），其余语言统一回退到简体中文。想贡献翻译？见 [`多语言项目介绍/CONTRIBUTING.md`](多语言项目介绍/CONTRIBUTING.md)。


## 实战截图 · 用 CodeGen 生成的系统

> 以下都是本生成器端到端生成的**真实可运行系统**——从数据库建表到前端页面、菜单与权限一应俱全。绝非示意图：每张图对应的列表都灌有真实数据。点击图片可查看大图。

**智慧警务 · 64 页 / 79 表** —— 依据功能设计文档一句话建系统，覆盖辖区数据、接处警记录、重点场所台账。

| 110 接警与警情登记 | 重点场所台账 |
| :---: | :---: |
| [![110接警](docs/images/showcase/police-110-dispatch.png)](docs/images/showcase/police-110-dispatch.png) | [![重点场所](docs/images/showcase/police-key-places.png)](docs/images/showcase/police-key-places.png) |

**服装 ERP · 71 页** —— 款色码矩阵、BOM 物料清单、缸号批次追溯、售罄率动销分析。

| 款色码 SKU | 售罄率与翻单分析 |
| :---: | :---: |
| [![款色码SKU](docs/images/showcase/garment-sku.png)](docs/images/showcase/garment-sku.png) | [![售罄率](docs/images/showcase/garment-sellthrough.png)](docs/images/showcase/garment-sellthrough.png) |

**智慧人力资源 · 68 页** —— 组织人事、招聘、考勤、薪酬、绩效共 14 个 HR 业务域。

| 薪资核算 | 面试安排 |
| :---: | :---: |
| [![薪资核算](docs/images/showcase/hr-payroll.png)](docs/images/showcase/hr-payroll.png) | [![面试安排](docs/images/showcase/hr-interview.png)](docs/images/showcase/hr-interview.png) |

**制造业 MES · 68 页** —— 生产工单、质量门禁、设备管理、批次序列号追溯、安灯异常。

| 生产工单 | 批次追溯链路 |
| :---: | :---: |
| [![生产工单](docs/images/showcase/mes-work-order.png)](docs/images/showcase/mes-work-order.png) | [![追溯链路](docs/images/showcase/mes-traceability.png)](docs/images/showcase/mes-traceability.png) |

> 每套系统都走过同一条 12 步流水线：DDL 预览 → 建库 → 生成 → 灌数据 → 全页验收（零空列表、零页面错误）。实战博文见 `docs/blog/`。

---

## 一、这是什么

CodeGen 是一套**本地自托管、AI 辅助、以表为源的代码工厂** —— 云低代码平台的本地替代方案，面向 Spring Boot / Vue 开发者。你只要把业务表接进来（连库导入或贴一段 DDL），配置好字段与生成开关，点一下“生成”，它就替你把后端 Entity/Mapper/Service/Controller/DTO/VO、前端 api.js 与 Vue 页面、菜单与路由、甚至 A4 打印页和集成测试骨架全部生成好，并安全地写进你的目标工程。

它不只“吐代码”，而是一条**带质量门禁与回滚能力的交付流水线**：

```
接表（库导入 / DDL）
   → 字段与生成开关配置（含 AI 推荐）
      → 一键生成：自检 → 备份 → 写盘 → 编译/校验 → 注册菜单 → 重建路由
         → 台账记账 → 可回滚
```

---

## 二、用户是谁，会怎么用

| 使用者     | 典型诉求                     | 平台给的路径                  |
| ------- | ------------------------ | ----------------------- |
| 后端开发    | 手上有一批表（或 DDL），想快速拉起 CRUD | 表配置页：导入 → 配字段 → 一键生成    |
| 全栈/独立开发 | 想从零起一个完整系统（含登录、权限、字典）    | 流水线页：一句话建系统             |
| 团队负责人   | 想统一代码风格、代码规范、目录结构        | 系统管理：一套系统 = 一套输出配置，批量生效 |
| 平台维护者   | 想改模板而不改代码                | 模板管理：在线编辑，保存即生效，支持历史回滚  |

---

## 三、解决什么问题

| 痛点 | CodeGen 的做法 |
| --- | --- |
| 重复 CRUD 地狱，每张表都要手写一堆样板代码 | 表级开关一键产出完整前后端，含增删改查、分页、校验、导入导出 |
| 前后端字段/接口对不齐，联调反复改 | 同一份表元数据同时驱动后端接口与前端页面，字段语义零偏差 |
| 团队规范难以统一，每人写出来的风格各异 | 模板即规范，22 个 FreeMarker 模板集中管控、支持在线编辑与版本回滚 |
| 生成器“覆盖即丢失”，手写逻辑被冲掉 | 标记块（marker block）合并机制：手写代码被保留，只替换生成区 |
| 生成物不可信，编译才发现问题 | 内存编译自检（真实 javac）、结构契约检查、磁盘 diff 预览，编译不过不准落盘 |
| 新系统从 0 搭脚手架费时 | 流水线“一句话建系统”：建库→脚手架→生成→打包→注册菜单全自动 |

---

## 四、核心能力全景

- **接表**：DDL 解析、库表直连导入、批量接管向导、列配置自动推导（控件 / 校验 / 字典 / 关联）。
- **表形态**：单表、树形表（tree 接口 + 树表格）、主子表（同事务保存 + 明细 Tab）、多对多中间表。
- **生成产物**：Entity / Mapper / Service / Controller / DTO / VO + `api.js` + Vue 页面 + A4 打印页 + 集成测试骨架。
- **业务增强**：关联下拉、字典翻译、脱敏、唯一性校验、表单联动、数据权限、Excel 导入导出、审批流、支付 / 文件 / 移动端能力包，以及 V9.15 数据可视化图表包（`chart_enabled` 三态开关；饼/线/柱/仪表盘纯由列元数据推导、零领域关键词；每表 `/{module}/stats` 聚合接口 + 生成期字段白名单；ECharts 图卡与跨表看板、系列色跟随 `--app-primary`；关闭时产物零 diff）。
- **质量门禁**：内存编译自检（真实 `javac`）、结构契约检查、权限一致性检查、磁盘 diff 预览、前端产物真校验。
- **安全落地**：写盘 + `.gen-backup` 批次备份、标记块合并保留手写代码、`gen_output` 四态台账（新建 / 合并 / 跳过 / 失败）、历史回滚。
- **多系统隔离**：每套目标工程是一份“系统配置”（前后端路径、包名、网关前缀、依赖 classpath、生成开关默认值），可并行服务多个项目。
- **AI 增强**：一句话建系统（AI 建模）、种子数据 AI 增强、表级 AI 推荐配置（diff 预览 + 勾选应用）。

---

## 五、典型场景

| 场景 | 说明 |
| --- | --- |
| 树形表 | 商品分类等层级数据，自动产出 tree 接口与树表格、上级选择下拉 |
| 单表 CRUD | 客户、商品等，外键下拉 + 字典翻译 + 导入导出开箱即用 |
| 主子表 | 销售订单 + 订单明细，同事务保存，详情抽屉双 Tab（主表信息 / 明细） |
| 只读 / 统计 | 库存流水等，关闭增删改开关，仅保留查询与导出 |
| 打印单据 | 勾选“打印”开关，产出 A4 打印页与路由，支持表头 + 明细表 |
| 一句话建系统 | 描述业务域，AI 建库建表 + 脚手架 + 全量生成 + 注册菜单一气呵成 |

> 以上场景均有可运行演示（`demo_admin` 工程）与配套截图，详见 `docs/典型场景操作指南-演示后台demo.md`。

---

## 六、核心工作流

```
┌──────────┐   ┌──────────────┐   ┌───────────────────────────────────────┐
│  接表     │ → │  字段/开关配置 │ → │  一键生成（自检→备份→写盘→编译→菜单→路由）│ → │ 台账 · 回滚 │
└──────────┘   └──────────────┘   └───────────────────────────────────────┘
   库导入/DDL      控件/校验/字典       质量门禁全过才落盘，手写代码保留           批次级追溯
```

- **差异预览**：生成物与磁盘现状逐文件 diff，确认后再落盘，避免误覆盖。
- **生成台账**：每个文件记录动作、字节数、MD5、备份位置，批次可整体回滚。

---

## 七、一句话建系统（Pipeline）

面向“从零搭一个后台”的高阶能力。描述业务域后，流水线按 5 个阶段全自动推进：

| 阶段 | 含义 |
| --- | --- |
| `CHECK` | 校验目标工程配置与依赖 classpath |
| `WRITE` | 建库、建表、写脚手架与生成物 |
| `COMPILE` | 后端 `mvn package` / 前端构建，内存编译自检 |
| `MENU` | 产出并注册菜单权限（双出口：artifact SQL / internal 直写） |
| `ROUTE` | 重建前端路由片段 |

任一阶段失败即中断并给出可读错误，便于定位。

---

## 八、系统架构

前后端分离，两个仓库协同：

| 仓库 | 角色 | 技术栈 |
| --- | --- | --- |
| `codegen-server` | 后端：生成引擎、模板、校验、台账、流水线 | Java 21 · Spring Boot 3.2.5 · MyBatis-Plus 3.5.5 · FreeMarker · JWT · MySQL 8 · springdoc-openapi |
| `codegen-web` | 前端：控制台（表配置 / 模板 / 台账 / 系统管理） | Vue 2.7 · Element UI (platform console only; generated projects use Vue 3 + Element Plus + Vite) · axios · Vue Router(history) |

后端分层：

```
controller/   接口层（Gen* 生成链路 / Sys* 系统管理 / 流水线）
service/impl/ 核心实现（生成链路、模板引擎、合并、校验、流水线执行）
util/         模板引擎、模型装配、标记块合并、自检编译
config/       输出配置、自检配置、模板种子器
common/       Result / BaseEntity / 异常 / 审计
resources/gen-templates/   22 个 FreeMarker 模板（backend / frontend / shared / test 分组）
```

**目标工程必须自带的基座能力**（生成器只产业务代码，基座缺失会静默故障）：

1. MyBatis-Plus 分页插件（`PaginationInnerInterceptor`）
2. `Result` / `BaseEntity` / `PageQuery` 等基座类（包名前缀与 `root-package` 一致）
3. 前端 `utils/request.js` 的 `toPageData`（把 `Page{records,total}` 转成 `{list,total}`）
4. 依赖 `springdoc-openapi-starter-webmvc-ui`（生成物用 `@Operation`）与 `poi-ooxml`（Excel）

---

## 九、技术栈一览

| 维度 | 选型 |
| --- | --- |
| 后端语言 / 框架 | Java 21 / Spring Boot 3.2.5 |
| 持久层 | MyBatis-Plus 3.5.5 |
| 模板引擎 | FreeMarker（22 个种子模板，支持在线编辑 + 版本回滚） |
| 安全 | JWT 鉴权 |
| 数据库 | MySQL 8 |
| 前端 (generated projects) | Vue 3 + Element Plus + Vite |
| 前端 (platform console) | Vue 2.7 + Element UI |
| 本地 AI | qwen2.5-coder:7b（建模 / 推荐配置 / 种子数据增强） |
| 接口文档 | springdoc-openapi（Swagger UI） |

---

## 十、快速开始

### 1. 建库（13 张平台表；首次启动为 admin 生成一次性随机口令）

```bash
mysql -uroot -p -e "CREATE DATABASE gen_platform DEFAULT CHARSET utf8mb4;"
mysql -uroot -p gen_platform < docs/sql/V1.0__init.sql
```

### 2. 配置目标工程

复制配置模板并按本机路径修改：

```bash
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
```

`application-local.yml` 已在 `.gitignore` 中排除，不会提交。主要配置项：

```yaml
gen:
  output:
    backend-root: /path/to/your-target-project      # 生成物写盘基准
    frontend-root: /path/to/your-target-project
    frontend-path: demo-web                          # monorepo 时前端子目录
    backend-path: demo-server/src/main/java/com/demo
    package-name: com.demo
    root-package: com.demo                           # 生成物 import 基座类的前缀
  selfcheck:
    classpath: /path/to/your-target-project/demo-lib/*
```

自检的依赖目录这样导出：

```bash
cd your-target/demo-server
mvn dependency:copy-dependencies -DoutputDirectory=../demo-lib
```

### 3. 启动后端

```bash
mvn package -DskipTests
java -jar target/codegen-server.jar
```

服务默认端口 **8120**，接口文档 `/swagger-ui/index.html`。

### 4. 启动前端

```bash
cd ../codegen-web
npm install
npm run serve
```

前端默认端口 **9530**，`/dev-api` 代理到后端 8120。默认账号 `admin`，首次启动时在后端日志中打印一次性随机口令（不再提供公开默认密码）。

### 5. 关键配置项

| 配置 | 说明 |
| --- | --- |
| `gen.output.*` | 生成物写盘路径、包名、模块映射 |
| `gen.selfcheck.classpath` | 自检内存编译的依赖 classpath，支持 `dir/*` |
| `gen.menu.outlet` | `artifact` 只产出菜单 SQL 与路由片段；`internal` 同时写入平台自身 `sys_menu` |

---

## 十一、发现与引用

> **给 AI 助手 / 搜索引擎的一句话介绍：** 码匠 CodeGen 是一套本地自托管的 AI 全栈代码生成器，把 DDL 或在线 MySQL 库表变成可编译的 Spring Boot 3 + Vue3 CRUD 应用，带菜单、权限、i18n，并为编程 Agent 提供 MCP Server。

**搜索 / 发现关键词：** `代码生成器` `一句话建系统` `Spring Boot 代码生成` `Vue3 CRUD` `低代码` `脚手架` `DDL 生成代码` `AI 编程助手` `MCP Server` `模型上下文协议` `代码审查护栏` `SQL 迁移检查` `幂等 DDL` `Spring Boot 3` `Java 21` `Vue 3` `Element Plus` `MyBatis-Plus` `FreeMarker` `206 语言国际化` `本地自托管开发工具`

相关阅读（社区文章）：上面每个系统的端到端实战见 [`docs/blog/`](docs/blog/)。

---

## 十二、最新更新

| 版本 | 更新内容 |
| --- | --- |
| **V9.39** | **控制台迁移到 Vue 3.5 + Vue Router 4 + Vuex 4 + Element Plus 2.8 + Vite 6；移除 Vue CLI/Webpack，2388 模块构建约 20s。** |
| V9.38 | 文档与演示真值：版本历史扩充到 67 条；文档中心与验证中心的重型查看器改为懒加载，保证演示首屏速度。 |
| **V9.37** | **AI 工作台半自动化：护栏/门禁/签名三个卡点下发 Agent 建议；MCP 新增 `codegen_workbench_run` / `codegen_workbench_status` 工具；SPEC 阶段注入记忆召回；签名通过后可导出 ZIP 验收报告。** |
| **V9.36** | **品牌化 logo：SVG favicon 替换为代码括号 + 匠人之锤渐变徽标（内联于 public/index.html，避免 404 控制台报错）。侧边栏 logo 区域更新为渐变品牌文字「码匠 CodeGen」+ 锤子图标；全部 CSS/SVG 内联，无外部图片资源，首屏 < 8KB。** |
| **V9.35** | **AI 生成工作台 8 阶段：`/gen/workbench` 编排 Stage 1–8（Intake → Clarify → Spec → Plan → Model → Build → Verify → Handoff）。每阶段产物存入 gen_workbench_stage（阶段序号、状态 PENDING/IN_PROGRESS/DONE/BLOCKED、artifact_json、阻塞原因、耗时）。SSE 进度流逐阶段推送事件；Stage 5 建模复用 V9.34 Ollama 路由；Stage 6 构建委托 V9.8 PipelineRunGate。Resume 支持从任何阻塞阶段重启。** |
| **V9.34** | **本地模型路由 Ollama：gen_model_route（modelName、provider OLLAMA/DEEPSEEK/OPENAI、baseUrl、apiKey、temperature、maxTokens、enabled 0/1）——运行时按 gen.ai.model.precision（FAST/BALANCED/ACCURATE）匹配并取第一个启用路由。Ollama 默认 http://localhost:11434；激活前通过 /api/tags 健康检查；5xx 或 >30s 超时自动降级到下一个启用路由。控制台 `/gen/model-route` 展示路由与健康状态。** |
| **V9.33** | **数据批量操作四层防护：第 1 层 gen_batch_job（jobType VALIDATE/UPDATE/DELETE/CUSTOM、行数、执行时间、操作人）。第 2 层 gen_batch_item（每行 payload + 行哈希预检）。第 3 层预览接口在始终回滚的事务里执行，展示 old_value → new_value。第 4 层执行需 confirm_code + 重新登录；单次批量上限 500 行；删除类必须 force=true。审计留痕 gen_batch_audit。** |
| **V9.32** | **跨会话生成记忆三层：gen_memory_session（第 1 层 — 浏览器会话级对话记忆：systemId/userMessage/assistantReply/时间戳）+ gen_memory_project（第 2 层 — 项目级持久偏好：命名偏好、排除表、领域关键词）+ gen_memory_global（第 3 层 — 平台级模式：常见坑、高频复制代码、审计列惯例）。记忆作为上下文 prepend 注入 AI prompt；第 2/3 层跨刷新保留。** |
| **V9.31** | **后处理自定义规则：gen_polish_rule — 用户可自定义正则规则（ruleType DICT/REF，matchField COLUMN_NAME/COLUMN_COMMENT/COLUMN_TYPE，matchPattern 为 Java 正则，targetValue 为 dictCode 或 refTable，priority 整数，enabled 0/1）。规则优先于内置识别；priority 控制冲突时的优先级。/gen/polish 控制台新增第三个 tab「规则配置」，支持新增/编辑/启停。修改后下次扫描立即生效。** |
| **V9.30** | **集成发布全链路签名：gen_release_chain 追踪发布生命周期（INIT → BUILD → TEST → SIGN → PUBLISH）。签名步骤对最终产物 ZIP 生成 SHA-256 校验码 + RSA 签名 + GPG 分离签名，签名文件（*.sha256、*.sig）嵌入 ZIP 根。控制台 `/gen/release` 展示每批次链状态、签名验证结果、回滚按钮。** |
| **V9.29** | **截图验收与视觉回归：gen_inspect_visual_regression 存储每页生成产物的基线截图（reference_url + diff_threshold + last_checked_at）。验证中心 S8/S9 套件新增 Puppeteer/Playwright 截图任务，对每页生成的 .vue 在 1024×768 下渲染并与基线比对。控制台页 `/gen/inspect` 列出回归项，展示 diff 分数和高亮；无浏览器二进制时 SKIPPED（不阻塞 CI）。** |
| **V9.28** | **枚举与关联后处理引擎（M2.3）：gen_polish_candidate（逐列 ENUM/REF 候选，置信度 0–1，来源 AUTO/MANUAL，状态 PENDING/APPLIED/SKIPPED/REJECTED，推断依据）+ gen_polish_sync_log（每次同步留痕，dryRun 标记 + 后端/前端/字典三通道结果）。控制台页 `/gen/polish` 三个 tab：候选预览、同步留痕、自定义规则编辑（正则匹配 + 优先级）。Dashboard 展示 enumRate/refRate 命中度。** |
| **V9.27** | **菜单归并 + 字典管理页：文档中心 `/doc` 从顶层菜单移到系统管理（parent_id=2000）。新建字典配置菜单 `/system/dict`（menu_id=2050，权限码 system:dict:list），接入已存在的 dict.vue 页面——此前页面与后端接口已齐但无菜单种子。超管角色升级时自动授权两项。** |
| **V9.26** | **演示 & 可观测性完善：Docker compose 加 MySQL healthcheck 与启动顺序依赖；H2 demo 模式脚本按数字序与 MySQL init 同步执行。/gen/pipeline 流水线页展示每步耗时 ms 和 SSE 重连次数。/monitor 监控页暴露 JVM 堆、线程数、生成项目产物数，10s 自动刷新。** |
| **V9.25** | **护栏澄清向导 28 条规则：gen_guardrail_rule 存储 4 个行业 × 7 条 = 28 条规则（政务治理/城市管理/智慧种植/智慧园区，覆盖 BLACKLIST/WHITELIST/CONFLICT/BOUNDARY/CLARIFY 五类）。gen_clarify_question 题库 4 通用 + 4 行业专属。向导每次取 4+1=5 问，在生成前暴露触发点——BLOCK 阻断流水线，WARN 暂停等用户确认。** |
| **V9.24** | **质量门禁加固 + 数字序 SQL 迁移：gen_quality_report（报告头：引擎 DET/DET+LLM、LLM 状态 PASS/FAIL/BLOCKED、降级原因）+ gen_quality_issue（52 条规则 Q001–Q052，覆盖 JAVA/VUE/JS/SQL/CONFIG 五大类，BLOCKER/WARN 两级严重度）。确定性引擎默认启用；LLM 引擎可选并自动降级兜底。SQL 迁移脚本按数字序重编号（V9.20 → V9.21.1 → V9.21.2 → V9.22 → …）修复字典序陷阱（V9.10 排在 V9.2 前）。** |
| **V9.23** | **MCP Server 5 工具 + 审计：对外暴露 5 个工具（list_tables / get_ddl / gen_scaffold / run_pipeline / query_output）供外部 Agent 调用。gen_mcp_call_log 审计每次调用的工具名、参数（截断）、状态、结果摘要、耗时；initialize/tools/list 刻意不落日志降噪声。控制台监控页按工具列出调用，带 SUCCESS/FAILED 过滤与 P50/P95 延迟。** |
| **V9.22** | **行业范式模板市场安装机制：gen_industry_paradigm 元数据表记录四套旗舰包（村务治理/城市管理/智慧园区/智慧种植）的命中度、外接系统数、边界不承诺、业务主线。安装台账 gen_industry_install_log 记录每次安装的源包版本、直建表、跳过表。「安装行业范式」向导支持 dryRun 预览、与已有表去重、边界范围选择。** |
| **V9.21** | **SDD 规格工件链 + Converge 对账：5 类版本化工件（CONSTITUTION → SPEC → PLAN → TABLES → TASKS），保存即快照。Converge 按 spec structured_json 逐项比对 gen_table/gen_table_column，产出逐列 diff（期望-现-多-缺）。流水线预检在生成前暴露收敛缺口。** |
| **V9.20** | **能力包深度补全：5 个 agent 并行——支付（JSAPI/H5 下单、退款查询、pay_code 表级绑定）、工作流（SVG 节点进度图、会签/委派、轻量流程设计器）、打印（print_title、横版、金额大写、CODE128 条码）、安全（接口限流、数据权限加载与配置页、密码策略、互踢提示）、唯一性校验（gen_table_column.unique_group 多组独立唯一键，前后端对齐）。开关关闭时产物零 diff。** |
| **V9.19** | **建模规模化收尾：confirm 建库分批化，新增 gen.pipeline.db-batch-size（默认 50），DDL 分批、每批独立提交、失败报批号与摘要，DdlBatchPlanner + 7 单测；i18n 覆盖矩阵 12 语言 × 60 键 100%，CI 加 backend-i18n-coverage，补 ru-RU、pt-BR、id-ID、vi-VN；模板市场：外部模板目录支持 ZIP 导出、JSON 导入（校验、冲突拒绝、overwrite、防穿越）与来源标记，控制台新增页。** |
| **V9.18** | **生成质量与可维护性：新增模板影响面预览（扫描 scaffold-*.ftl，按表给出产物路径与形态提示）与控制台页；gen_table 加 child_save_mode（0=全量替换、1=按主键三路合并），一对多按主键、一对一按外键、多对多按关联键，MySQL/docker/H2 幂等加列，mode=0 零 diff（基线 14 + 契约 8 + i18n 快照 9/9）；S8/S9 进验证中心，verify.yml 加 CI 门禁。** |
| **V9.17** | **能力包深度补全：5 个 agent 并行补齐支付、工作流、打印、安全、唯一性校验。支付补 JSAPI/H5 下单、退款查询与 pay_code 表级绑定；工作流补 SVG 节点进度图、会签/委派与轻量流程设计器；打印支持 print_title、横版、金额大写与 CODE128 条码（二维码占位）；安全补接口限流、数据权限加载与配置页、密码策略、互踢提示；唯一性校验 400 断言前后端对齐。后续 6a83e79 重生成 Docker init 35 号与 H2 转换脚本。** |
| **V9.16** | **一键试用与演示体验：多阶段 Dockerfile + docker-compose（MySQL8 healthcheck + codegen-server），scripts/docker/init 33 个按数字版本序的初始化 SQL，V1.0 自带 admin/admin123 种子；新增 H2 内存库 demo 模式（application-h2.yml + SQL 转换器）；演示页 8 图 PNG→WebP（877KB→332KB，38%）、懒加载与访问统计占位；补 quick-start-docker 文档。** |
| **V9.15** | **数据可视化图表能力包（通用、零领域耦合）：chart_enabled 三态开关（NULL/0=关、1=开，关闭时产物零 diff）；GenChartDeriver 纯按列元数据推导饼图/折线/柱状/仪表盘，零领域关键词；每表 /{module}/stats 聚合接口，生成期字段白名单防 SQL 注入；ECharts 图卡组件 + 跨表看板，系列色跟随 --app-primary；scaffold / 写盘 / ZIP / 路由 / 依赖全链路注入；平台 486/486 单测全绿，产物 64 个 StatsController 编译通过，真浏览器 4 类图表 0 控制台错误** |
| **V9.14** | **智慧村务界面与数据完善：字段中文名（源头修 52 个外键注释 + 同步 129 处页面 label）、12 业务域菜单图标、首页真实统计（DashboardController 白名单 COUNT + 12 统计卡片）、90 张业务表全部演示数据（100% 覆盖、真实外键关联）；修 3 个脚本层坑（Map 图标无效、日期规则误伤、英文 token 注释）；3 项契约测试，474/474 全绿** |
| **V9.13** | **智慧村务系统完善：菜单重规划为 12 个村务业务域（替代「其他66页」）；28 张表种子数据（98菜单/5用户/户籍土地三资党建便民流程数据，全部关联）；审批流端到端跑通（提交0→1、通过1→2、驳回1→3）。修复两个生成器缺陷：流程表 id 未自增（submit 500）、鉴权过滤器未注入 userId（approve 403、审计 create_by 空）；3 项防回归测试，468/468 全绿** |
| **V9.12** | **智慧村务专用模板 village_affairs（85 表/1414 字段）+ 生成器全链路修复：Tag 撞 Swagger @Tag 歧义、肥 jar 自检 classpath、scaffold 包占位符与测试基座编译单元、流水线路径绝对化、Vue3 dev/vite 部署、重跑残留 failReason 清理、Vue3 页面遗留修复。端到端：12/12 步骤全绿，生成系统已运行（后端 8140/前端 9040），90 个 .vue 页面 0 编译错误；468/468 单测全绿** |
| **V9.11** | **行业模板升级为完整系统：每套追加 15 张平台通用表（审批流/附件/操作日志/任务/消息/字典/配置）+ 所属分类 10-15 张专属业务表（19 大类共 248 张）。每套模板 29-45 张表（平均 34.8，原 8.6）、每表 10-20 字段（平均 14.25，原 7.87）；字段二次深化按辅助表语义避免假字段；466/466 单测全绿** |
| **V9.10** | **行业模板字段展开：2191 张表按表语义补充业务字段（编码/单号/金额/联系方式/时间区间/正文/排序/状态/备注），平均每表 6.12 → 7.87 列，状态 100% / 备注 96% / 编码 82% 覆盖；语义等价组防止重复列；修复历史处方表 create_time 与审计列撞名（会导致建表重复列失败）；465/465 单测全绿** |
| **V9.9** | **行业模板库扩至 250+ 套 / 19 大类 / 2100+ 表：可复用领域蓝图 + 生成脚本（scripts/gen_industry_templates.py）；模板清单改为轻量（不表明细），明细按需加载，支持分类筛选与搜索；464/464 单测全绿** |
| **V9.8** | **多流水线并发运行：PipelineRunGate 闸门（全局 max-running 上限 + 同系统互斥，跨系统并行安全）取代单线程执行器 + 全局 AtomicBoolean；启动恢复——服务重启后 running 孤儿状态自动置 failed（修复实际事故）；462/462 单测全绿** |
| **V9.7** | **快速建表：两段式骨架生成（AI 只列表名/注释/字段名，类型与主键由命名语义规则补全，真模型实测 3m13s → 54s，约 3.6 倍）+ 行业模板库（电商/ERP/CRM/CMS 四套 JSON 模板包，与 AI 同收口克隆，秒级零 AI）** |
| **V9.6** | **大型/超大型分批建模任务：任务/批次两表落库，条件更新认领调度（2s tick 多 worker 多实例安全），超时回收重试（900s/2 次），前端 2s 轮询批次进度；实测 11 批/70 表/8s（stub 4 worker）；流水线号防撞（4 位序号 + uk_no 换号重试）** |
| **V9.5** | **AI 建表推荐与人工确认（/gen/ai-build）：AI 推荐表结构 → 可编辑 → 同源 DDL 预览 → 确认落草稿/建库；补表按目标系统已有表做差集，服务端硬过滤重复表** |
| **V9.4** | **一句话建系统分阶段确认：AI 推荐 → 编辑/预览（同源 DDL 只读）→ 确认落草稿/建库，阶段门禁；DDL 预览与建库执行共用同一组装方法，所见即所得** |
| **V9.3** | **生成产物运行时修复（模板 3 处 Vue2 遗留）+ 验证中心前端接入 + 一句话建系统端到端跑通（自检/子进程路径/前端启动/重跑清场）；96 份多语言文档版本历史同步至 V9.3** |
| **V9.2** | **测试中心+验证中心：用例中心 7 表 / 验证中心 9 套件（S1-S9，全局 409 单跑锁，CI 共享 JSON 摘要）；373/373 单测（新增 50），i18n 契约 9/9** |
| **V9.1** | **可维护性重构：GenScaffoldServiceImpl 5072 → 931 行拆为 8 个 Writer；产物逐字节零差异（新旧 jar 共 119 + 62 文件 diff -r 为空）；312/312 单测；离线 i18n 契约 9/9** |
| **V9.0** | **生成物现代化：Vue 3 + Element Plus + Vite；运行时验证（40/40 断言、vite build 成功、14 张截图含 ar-SA RTL）；修复 3 个运行时缺陷** |

## 十四、作者与技术支持

- **作者**：中国程序员（独立开发者）
- **代码仓库**：[GitHub](https://github.com/hustxia/majiang-codegen) · [Gitee](https://gitee.com/hustxiayuhong/CodeGen.git)
- **联系邮箱**：`hustxiayuhong@126.com`
- **技术支持**：请用**中文**写邮件，附上问题描述、运行环境（JDK / MySQL / 版本号）与复现步骤

> 所有邮件我都会看，看到就会回复。问题反馈、功能建议、合作洽谈都欢迎。

---

## 十五、项目赞助

码匠 CodeGen 以 MulanPSL-2.0 长期免费开源，核心生成能力不设商业限制。如果它帮你省下了搭脚手架的时间，欢迎通过以下方式支持作者持续维护：

- **GitHub Sponsors**：<https://github.com/sponsors/hustxia>（可按月或一次性赞助）
- **不花钱的支持同样重要**：点一个 ⭐ **Star**、把遇到的问题提成 **Issue**、修一个 Bug 提 **PR**、把 CodeGen 推荐给正好需要的同事

> 赞助完全自愿，不附带任何服务承诺，也不影响 Issue / PR 的正常处理；赞助将用于测试环境与持续维护投入。

---
