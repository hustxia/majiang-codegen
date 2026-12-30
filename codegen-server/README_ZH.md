# 码匠 CodeGen — 一句话 AI 全栈代码生成器 · DDL 变 Spring Boot + Vue3 · 带 MCP Server

[![先 Star 再 clone](https://img.shields.io/github/stars/hustxia/majiang-codegen?style=for-the-badge&logo=github&label=%E5%85%88%20Star%20%E5%86%8D%20clone&color=ffd700)](https://github.com/hustxia/majiang-codegen)

> **先 Star 再 clone** —— 一个点击就能让作者有动力继续维护，也能帮更多开发者找到这个项目。

**[在线演示](https://hustxia.github.io/majiang-codegen/)** · **[GitHub](https://github.com/hustxia/majiang-codegen)** · **[English](README.md)** · **[MCP Server](https://github.com/hustxia/majiang-codegen-mcp)**

> **用一句话描述业务域 → 得到可编译、可运行的 Spring Boot + Vue3 系统。** DDL/直连数据库驱动、真实 `javac` 自检、标记块合并、回滚账本、206 语言 i18n。面向 **AI 编程助手** 的代码工厂，内置 **MCP Server** —— 为 2026 年 Agent 原生 SDLC 而生。

[![version](https://img.shields.io/badge/V9.33-blue)](https://github.com/hustxia/majiang-codegen/releases) [![verify](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml) [![i18n contract](https://github.com/hustxia/majiang-codegen/actions/workflows/i18n-contract.yml/badge.svg?branch=main)](https://github.com/hustxia/majiang-codegen/actions/workflows/i18n-contract.yml) [![tests 693](https://img.shields.io/badge/tests-693%20passing-green.svg)](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml) [![MCP server](https://img.shields.io/badge/MCP-server-purple.svg)](https://github.com/hustxia/majiang-codegen-mcp) [![License: MulanPSL-2.0](https://img.shields.io/badge/License-MulanPSL--2.0-blue.svg)](LICENSE)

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
cd ../codegen-web && npm install && npm run dev
# 打开 http://localhost:9530  →  admin + 启动日志中的一次性随机口令
```
> **Docker Compose**：`cp .env.example .env`，填入 `DB_PASSWORD` 与 `JWT_SECRET` 后执行
> `docker compose up -d --build`。3306/8120 默认只绑定 `127.0.0.1`，缺少口令或密钥时
> compose 直接报错退出；初始管理员口令见 `docker compose logs codegen-server`。详见
> [Docker 快速开始](docs/quick-start-docker.md)。

> 排错提示：Vite 只绑定 `localhost`（IPv6 `[::1]`），请用 `http://localhost:9530` 访问；用 `http://127.0.0.1:9530` 会连接失败。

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
npm run dev
```

前端默认端口 **9530**，`/dev-api` 代理到后端 8120。默认账号 `admin`，首次启动时在后端日志中打印一次性随机口令（不再提供公开默认密码）。请用 `http://localhost:9530` 访问（不要用 `127.0.0.1`，Vite 只绑定 localhost）。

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
| **V9.33** | 数据批量操作能力包：批量增删改 + CSV 导入，四层设防（滑动窗口限流、线程池隔离 + `CallerRunsPolicy`、信号量、`update_time` CAS），幂等键 + 指纹、失败明细隔离、生成侧批量模板与看板。693 项单测 / 冒烟 30/30 全绿。 |
| **V9.32** | 跨会话生成记忆：WORKING/FACT/EPISODE 三层、本地 bigram TF 向量召回（零外部依赖）、幂等自动捕获、中文标签记忆看板。冒烟 25/25 全绿。 |
| **V9.31** | 后处理规则可配置并接入生成流水线；规则看板支持启停。 |
| **V9.30** | 集成发布全链路：门禁与签名状态机、审批与驳回路径、视觉回归证据绑定。冒烟 23/23 全绿。 |
| **V9.29** | 截图验收与视觉回归：CDP 逐页巡检、空表格检测、像素差异基线、验收签名。 |
| **V9.28** | 枚举与关联后处理：候选扫描、一键应用、三处同步真实写盘（数据字典表 / 后端枚举类 / 前端字典 JSON）、命中度仪表盘。 |
| **V9.27** | 菜单按功能域归位与后台 UI 优化：系统监控 / 测试中心 / 验证中心归入系统管理，MCP 归入项目与数据，三级 flyout 导航，主题色入口恢复，功能菜单全量对账（28 叶子 / 5 分组）。含 V9.26.1–V9.27.3 全部修复。 |
| **V9.26** | 菜单按功能域重构；行业范式 404 通过三级 flyout 路由修复。 |
| **V9.25** | 护栏澄清向导 + 28 条行业规则（SDD 工件链 M2.1）。 |
| **V9.24** | 质量门禁加固：SQL 按数字版本序迁移、幂等加列、H2 脚本补齐、模板契约修复 —— 620 项测试全绿。 |
| **V9.23** | MCP Server：Java Streamable HTTP 五工具 + 调用审计。 |
| **V9.22** | 行业范式模板市场与安装机制。 |
| **V9.21** | SDD 规格工件链 + Converge 对账（M1.1）。 |
| **V9.20** | 能力包 8 项缺口补齐：支付端点、打印扫码、安全数据范围、工作流设计器、多组唯一键、演示页加速。 |
| **V9.19** | 建模规模化收尾：DDL 分批创建、i18n 覆盖自动化（12 语言）、模板市场原型。 |
| **V9.18** | 生成质量提升：模板影响面预览、child_save_mode 三方合并、S8/S9 验证门禁。 |

## 十四、作者与技术支持

- **作者**：中国程序员（独立开发者）
- **代码仓库**：[GitHub](https://github.com/hustxia/majiang-codegen) · [Gitee](https://gitee.com/hustxiayuhong/CodeGen.git)
- **联系邮箱**：`hustxiayuhong@126.com`
- **技术支持**：请用**中文**写邮件，附上问题描述、运行环境（JDK / MySQL / 版本号）与复现步骤

> 所有邮件我都会看，看到就会回复。问题反馈、功能建议、合作洽谈都欢迎。

---
