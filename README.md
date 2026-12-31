<div align="center">
  <img src="docs/assets/majiang-logo-light.svg" alt="码匠 CodeGen — Harness for AI-generated code" width="480" />
</div>

# 码匠 CodeGen — Harness for AI-generated code: 8 stages + 3 human gates + a replayable evidence bundle

**[Live Demo](https://hustxia.github.io/majiang-codegen/)** · **[GitHub](https://github.com/hustxia/majiang-codegen)** · **[简体中文](README_ZH.md)** · **[MCP Server](https://github.com/hustxia/majiang-codegen-mcp)**

> **Don't merge AI-generated code you can't trust.** Majiang CodeGen puts a harness around the whole path: SPEC → guardrail → generation → quality gate → screenshot inspection → Converge reconciliation → acceptance signature. **8 orchestrated stages + 3 human gates + deterministic checks + a replayable evidence bundle** — the generator underneath turns one sentence or a DDL into a compilable Spring Boot 3 + Vue3 system (real `javac` self-check, marker-block merge, rollback ledger, 206-language i18n), driven from an AI agent or an **MCP server**.

> ⭐ **Saved you a day of CRUD? [Star this repo](https://github.com/hustxia/majiang-codegen) so fewer developers have to write it again.**

[![version](https://img.shields.io/badge/V9.39-blue)](https://github.com/hustxia/majiang-codegen/releases) [![verify](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml) [![i18n contract](https://github.com/hustxia/majiang-codegen/actions/workflows/i18n-contract.yml/badge.svg?branch=main)](https://github.com/hustxia/majiang-codegen/actions/workflows/i18n-contract.yml) [![tests 693](https://img.shields.io/badge/tests-756%20passing-green.svg)](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml) [![MCP server](https://img.shields.io/badge/MCP-server-purple.svg)](https://github.com/hustxia/majiang-codegen-mcp) [![License: MulanPSL-2.0](https://img.shields.io/badge/License-MulanPSL--2.0-blue.svg)](LICENSE)

---

> **From DDL to a running system — real screenshots, no mockups.**
> Import your database schema, one click generates compilable Spring Boot + Vue3 full-stack code
> with menus, permissions and i18n. Zero front/back drift.

> **Help shape the Roadmap:** [which industry system should we generate next?](https://github.com/hustxia/majiang-codegen/issues/7) — leave a comment, every scenario goes into the candidate pool.

[![CodeGen demo reel: real generated systems](docs/images/showcase/demo.gif)](docs/images/showcase/demo.gif)

---

## 60-Second Start

```bash
# 1. Create DB & seed
mysql -uroot -p -e "CREATE DATABASE gen_platform DEFAULT CHARSET utf8mb4;"
mysql -uroot -p gen_platform < docs/sql/V1.0__init.sql

# 2. Run backend (DB_PASSWORD and JWT_SECRET have NO public defaults)
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
export DB_PASSWORD='<your-mysql-password>'
export JWT_SECRET=$(openssl rand -hex 32)   # >= 32 chars; startup refuses missing/default secret
mvn package -DskipTests && java -jar target/codegen-server.jar
# First boot generates a one-time random password for `admin` in the backend startup log

# 3. Run frontend
cd ../codegen-web && npm install && npm run serve
# Open http://localhost:9530  →  admin + the one-time random password from the startup log
```

> **Docker Compose**：`cp .env.example .env`，填入 `DB_PASSWORD` 与 `JWT_SECRET`，再执行
> `docker compose up -d --build`。3306/8120 默认只绑定 `127.0.0.1`，缺失密钥或口令时
> compose 直接报错退出；初始管理员口令见 `docker compose logs codegen-server`。详情见
> [Docker 快速开始](docs/quick-start-docker.md)。

---

## What Makes CodeGen Different

| Dimension | Traditional Generator | Low-code Platform | CodeGen |
|---|---|---|---|
| Input | One-table config | Drag-and-drop | **DDL / live DB** |
| Front/back drift | Manual fix | Locked in | **Same metadata → zero drift** |
| Compile self-check | Rare | Platform-internal | **Real `javac` self-check** |
| Merge with existing | Overwrite risk | Locked in | **Marker-block + three-way merge** |
| Rollback | None | Snapshot | **Four-state ledger + one-click** |
| i18n | Separate work | Partial | **206-lang framework, 12 professionally translated** |
| Deliverable | Snippets | Platform app | **Compilable, runnable full project** |
| AI agent access | None | Closed ecosystem | **MCP server — callable from Claude Code / Cursor / Cline** |
| SQL migration safety | Manual review | N/A | **Standalone MCP linter: idempotent DDL + version-order trap detection** |

**Jump to:** [Showcase](#showcase) · [MCP & AI Agents](#mcp--ai-coding-agents) · [Quick Start](#10-quick-start) · [Latest updates](#12-latest-updates) · [Releases](https://github.com/hustxia/majiang-codegen/releases)

> 📖 **MCP 调用示范文档**：[`docs/MCP调用示范.md`](docs/MCP调用示范.md) —— 两套 Server 的客户端配置、完整 JSON-RPC 报文、8 个工具参数表、端到端实战与错误排查，可直接复制运行。

---

<a id="mcp"></a>

## MCP & AI Coding Agents

> **MCP (Model Context Protocol)** is the fastest-growing category on GitHub Trending in late 2026 — the standard way for AI coding agents to talk to developer tools. Majiang CodeGen exposes **two MCP surfaces**: an in-platform server and a standalone SQL/DDL guardrail server.
>
> 📖 **Full walkthrough with copy-paste JSON-RPC examples: [`docs/MCP调用示范.md`](docs/MCP调用示范.md)** — client setup, all 8 tool schemas, end-to-end pipeline calls, and troubleshooting.

**1. Built-in MCP server** (Java, Streamable HTTP, since V9.23) — 5 tools with call audit, for agent-driven SDD pipeline:

| Tool | Purpose |
| --- | --- |
| `codegen_spec_save` | Save a new SDD spec artifact version |
| `codegen_spec_confirm` | Confirm a spec artifact (explicit confirmation required) |
| `codegen_converge_run` | Run SDD artifact reconciliation |
| `codegen_pipeline_run` | Execute the one-sentence build pipeline |
| `codegen_pipeline_status` | Query pipeline status |

**2. Standalone MCP server** — [`hustxia/majiang-codegen-mcp`](https://github.com/hustxia/majiang-codegen-mcp): a lightweight **TypeScript stdio** server (Node ≥20), works with Claude Code / Cursor / Cline / Trae with zero Java runtime:

```bash
# Zero-config client entry (published on npm):
#   { "command": "npx", "args": ["-y", "majiang-codegen-mcp"] }
# Or install globally: npm i -g majiang-codegen-mcp
# Source build for contributors:
git clone https://github.com/hustxia/majiang-codegen-mcp.git && cd majiang-codegen-mcp
npm install && npm run build
# MCP client command: node <path>/dist/server.js
```

| Tool | Purpose |
| --- | --- |
| `sql_migrate_check` | Catch non-idempotent `ADD COLUMN` (MySQL 1060) and lexicographic version-order traps (`V9.21.1` before `V9.21`, `V6.10` before `V6.1`) |
| `table_diff` | Parse and diff DDL columns between two schemas |
| `ddl_guard` | 28 industry rules + DDL contract checks (audit-column collision, status/remark coverage ≥85%, ≥8 columns, snake_case) |
| `codegen_*_proxy`* | Forward calls to the in-platform MCP endpoint (enabled when `CODEGEN_URL` is set) |

> This is the **guardrail layer for AI-generated SQL**: deterministic rules first, LLM reasoning second — the same hybrid pattern used by today's most-starred code-review tools. 47 real migration scripts were checked; 24 findings matched known facts, plus a newly detected `V6.10` / `V6.1` ordering trap.

---

> **Language support**: the framework covers **206 languages**; **12 are professionally translated** (zh-CN, en-US, ja-JP, ko-KR, fr-FR, de-DE, es-ES, ar-SA, ru-RU, pt-BR, id-ID, vi-VN). Generated pages fall back gracefully when a language is not translated. Want to contribute? See [`多语言项目介绍/CONTRIBUTING.md`](多语言项目介绍/CONTRIBUTING.md).

<a id="showcase"></a>

## Showcase · Systems Built with CodeGen

> Real, runnable systems generated end-to-end by this generator — from database tables to front-end pages, menus and permissions. Not mockups: every list below is backed by live data. Click any image to view full size.

**Public security · 64 pages / 79 tables** — one-sentence build from a functional design doc, with district data, police-calling records and key-place ledgers.

| 110 dispatch & incident registration | Key-place register |
| :---: | :---: |
| [![110 dispatch](docs/images/showcase/police-110-dispatch.png)](docs/images/showcase/police-110-dispatch.png) | [![Key places](docs/images/showcase/police-key-places.png)](docs/images/showcase/police-key-places.png) |

**Apparel ERP · 71 pages** — style/color/size matrix, BOM, dye-lot traceability and sell-through analytics.

| Style-color-size SKU | Sell-through & replenishment analytics |
| :---: | :---: |
| [![SKU matrix](docs/images/showcase/garment-sku.png)](docs/images/showcase/garment-sku.png) | [![Sell-through](docs/images/showcase/garment-sellthrough.png)](docs/images/showcase/garment-sellthrough.png) |

**Smart HR · 68 pages** — organization, recruiting, attendance, payroll and performance across 14 HR domains.

| Payroll calculation | Interview scheduling |
| :---: | :---: |
| [![Payroll](docs/images/showcase/hr-payroll.png)](docs/images/showcase/hr-payroll.png) | [![Interview](docs/images/showcase/hr-interview.png)](docs/images/showcase/hr-interview.png) |

**Manufacturing MES · 68 pages** — work orders, quality gates, equipment, batch/serial traceability and Andon.

| Production work order | Batch traceability chain |
| :---: | :---: |
| [![Work order](docs/images/showcase/mes-work-order.png)](docs/images/showcase/mes-work-order.png) | [![Traceability](docs/images/showcase/mes-traceability.png)](docs/images/showcase/mes-traceability.png) |

> Each system went through the same 12-step pipeline: DDL preview → build database → generate → seed data → full-page verification (zero empty lists, zero page errors). See the CSDN walkthroughs in `docs/blog/`.

---

## 1. What Is This

CodeGen is a **self-hosted, AI-assisted, table-driven code generator** — a local alternative to cloud low-code platforms for Spring Boot / Vue developers. Bring in your business tables (via database import or by pasting DDL), configure fields and generation switches, then click "Generate" — it produces the backend Entity/Mapper/Service/Controller/DTO/VO, the frontend `api.js` and Vue pages, menus and routes, even A4 print pages and integration-test skeletons, and safely writes them into your target project.

It doesn't just "spit out code" — it is a **delivery pipeline with quality gates and rollback capability**:

```
Table intake (DB import / DDL)
   → Field & switch configuration (with AI recommendations)
      → One-click generation: self-check → backup → write to disk → compile/validate → register menu → rebuild routes
         → Ledger bookkeeping → rollback-capable
```

---

## 2. Who Are the Users, and How They Use It

| Users | Typical Needs | Path the Platform Provides |
| --- | --- | --- |
| Backend developer | Has a batch of tables (or DDL) and wants to quickly spin up CRUD | Table config page: import → configure fields → one-click generation |
| Full-stack / solo developer | Wants to build a complete system from scratch (with login, permissions, dictionaries) | Pipeline page: build a system with one sentence |
| Team lead | Wants to unify code style, coding standards, directory structure | System management: one system = one output config, applied in batch |
| Platform maintainer | Wants to change templates without changing code | Template management: online editing, takes effect on save, supports history rollback |
## 3. What Problems It Solves

| Pain point | What CodeGen does |
| --- | --- |
| Repetitive CRUD hell — a pile of boilerplate for every table | Per-table switches produce a complete front & back end in one click, including CRUD, pagination, validation, import/export |
| Front/back field & API mismatches causing endless integration fixes | The same table metadata drives both backend APIs and frontend pages — zero semantic drift |
| Team conventions hard to unify; everyone's style differs | Templates are the convention: 22 FreeMarker templates centrally managed, editable online with version rollback |
| Generators "overwrite and lose" hand-written logic | Marker-block merge mechanism: hand-written code is preserved, only generated regions are replaced |
| Generated code untrustworthy until compile time | In-memory compile self-check (real `javac`), structural contract checks, on-disk diff preview — nothing lands on disk unless it compiles |
| Scaffolding a new system from zero is time-consuming | Pipeline "build a system with one sentence": create DB → scaffold → generate → package → register menus, fully automated |

---

## 4. Capability Landscape

- **Table intake**: DDL parsing, direct database import, batch intake wizard, auto-derived column configuration (controls / validation / dictionaries / relations).
- **Table shapes**: single table, tree table (tree API + tree grid), master-detail (same-transaction save + detail tabs), many-to-many junction tables.
- **Generated artifacts**: Entity / Mapper / Service / Controller / DTO / VO + `api.js` + Vue pages + A4 print pages + integration-test skeletons.
- **Business enhancements**: relation dropdowns, dictionary translation, data masking, uniqueness checks, form linkage, data-scope permissions, Excel import/export, approval workflow, payment / file / mobile capability packs, and the V9.15 data-visualization chart pack (`chart_enabled` tri-state switch; pie/line/bar/gauge inferred purely from column metadata with zero domain keywords; per-table `/{module}/stats` endpoints with generation-time field whitelist; ECharts cards + cross-table dashboard whose series colors follow `--app-primary`; chart-off output byte-identical).
- **Quality gates**: in-memory compile self-check (real `javac`), structural contract checks, permission-consistency checks, on-disk diff preview, real validation of frontend artifacts.
- **Safe landing**: write to disk + `.gen-backup` batch backups, marker-block merging to preserve hand-written code, `gen_output` four-state ledger (created / merged / skipped / failed), historical rollback.
- **Multi-system isolation**: each target project is a "system configuration" (front/back paths, package names, gateway prefix, dependency classpath, generation-switch defaults) — multiple projects served in parallel.
- **AI enhancements**: build a system with one sentence (AI modeling), seed-data AI enhancement, per-table AI recommended configuration (diff preview + checked apply).

---

## 5. Typical Scenarios

| Scenario | Description |
| --- | --- |
| Tree table | Hierarchical data such as product categories — auto-produced tree API, tree grid and parent-selection dropdown |
| Single-table CRUD | Customers, products, etc. — FK dropdowns + dictionary translation + import/export out of the box |
| Master-detail | Sales orders + order items — same-transaction save, detail drawer with dual tabs (master info / details) |
| Read-only / stats | Inventory flows, etc. — write switches off, query and export only |
| Print documents | Tick the "print" switch to produce an A4 print page and route, with header + detail table |
| One-sentence system build | Describe the business domain — AI creates DB & tables + scaffold + full generation + menu registration in one go |

> All scenarios have runnable demos (`demo_admin` project) with screenshots — see `docs/典型场景操作指南-演示后台demo.md` (Chinese).

---

## 6. Core Workflow

```
┌─────────────┐   ┌───────────────────┐   ┌──────────────────────────────────────────────────┐
│ Table intake │ → │ Field/switch conf. │ → │ One-click generate (self-check→backup→write→     │ → │ Ledger · Rollback │
│              │   │                    │   │ compile→menu→route)                              │   │                   │
└─────────────┘   └───────────────────┘   └──────────────────────────────────────────────────┘
  DB import/DDL     controls/validation     Lands on disk only after all quality gates pass;      Batch-level traceability
                    /dictionaries           hand-written code is preserved
```

- **Diff preview**: generated artifacts are diffed file-by-file against the current disk state; you confirm before anything is written, avoiding accidental overwrites.
- **Generation ledger**: every file records its action, byte count, MD5 and backup location; a whole batch can be rolled back.

---

## 7. Build a System with One Sentence (Pipeline)

A high-level capability aimed at "scaffolding a backend from scratch". After you describe the business domain, the pipeline advances automatically through 5 stages:

| Stage | Meaning |
| --- | --- |
| `CHECK` | Validate target project configuration and dependency classpath |
| `WRITE` | Create database & tables, write scaffold and generated artifacts |
| `COMPILE` | Backend `mvn package` / frontend build, in-memory compile self-check |
| `MENU` | Produce and register menu permissions (dual outlets: artifact SQL / internal direct write) |
| `ROUTE` | Rebuild frontend route fragments |

Any stage failure aborts immediately with a readable error for easy locating.

---

## 8. System Architecture

Front-end and back-end separated, two repositories working together:

| Repository | Role | Stack |
| --- | --- | --- |
| `codegen-server` | Backend: generation engine, templates, validation, ledger, pipeline | Java 21 · Spring Boot 3.2.5 · MyBatis-Plus 3.5.5 · FreeMarker · JWT · MySQL 8 · springdoc-openapi |
| `codegen-web` | Frontend: console (table config / templates / ledger / system management) | Vue 2.7 · Element UI (platform console only; generated projects use Vue 3 + Element Plus + Vite) · axios · Vue Router (history mode) |

Backend layering:

```
controller/    API layer (Gen* generation chain / Sys* system management / pipeline)
service/impl/  Core implementations (generation chain, template engine, merge, validation, pipeline execution)
util/          Template engine, model assembly, marker-block merge, self-check compilation
config/        Output config, self-check config, template seeder
common/        Result / BaseEntity / exceptions / audit
resources/gen-templates/   22 FreeMarker templates (backend / frontend / shared / test groups)
```

**Foundation capabilities the target project must provide** (the generator only produces business code; a missing foundation fails silently):

1. MyBatis-Plus pagination plugin (`PaginationInnerInterceptor`)
2. Foundation classes such as `Result` / `BaseEntity` / `PageQuery` (package prefix must match `root-package`)
3. Frontend `utils/request.js` with `toPageData` (converts `Page{records,total}` into `{list,total}`)
4. Dependencies `springdoc-openapi-starter-webmvc-ui` (generated code uses `@Operation`) and `poi-ooxml` (Excel)

---

## 9. Tech Stack at a Glance

| Dimension | Choice |
| --- | --- |
| Backend language / framework | Java 21 / Spring Boot 3.2.5 |
| Persistence | MyBatis-Plus 3.5.5 |
| Template engine | FreeMarker (22 seed templates, online editing + version rollback) |
| Security | JWT authentication |
| Database | MySQL 8 |
| Frontend (generated projects) | Vue 3 + Element Plus + Vite |
| Frontend (platform console) | Vue 2.7 + Element UI |
| Local AI | qwen2.5-coder:7b (modeling / recommended config / seed-data enhancement) |
| API docs | springdoc-openapi (Swagger UI) |

> **Two frontends, two stacks.** Since V9.0 the **generated projects** target **Vue 3 + Element Plus + Vite** (Vue 3.4 / Element Plus 2.7 / Vue Router 4 / Vuex 4 / Vite 5). The platform console `codegen-web` remains Vue 2.7 + Element UI + Vue CLI 5 and was not part of that upgrade. Do not read the console `package.json` as the generated project dependency list.

---

## 10. Quick Start

### 1. Create the database (13 platform tables; admin uses a one-time random password at first startup)

```bash
mysql -uroot -p -e "CREATE DATABASE gen_platform DEFAULT CHARSET utf8mb4;"
mysql -uroot -p gen_platform < docs/sql/V1.0__init.sql
```

### 2. Configure the target project

Copy the config template and adjust to your local paths:

```bash
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
```

`application-local.yml` is excluded by `.gitignore` and will not be committed. Key settings:

```yaml
gen:
  output:
    backend-root: /path/to/your-target-project      # write-to-disk base for artifacts
    frontend-root: /path/to/your-target-project
    frontend-path: demo-web                          # frontend subdirectory for monorepos
    backend-path: demo-server/src/main/java/com/demo
    package-name: com.demo
    root-package: com.demo                           # prefix for foundation-class imports in artifacts
  selfcheck:
    classpath: /path/to/your-target-project/demo-lib/*
```

Export the self-check dependency directory like this:

```bash
cd your-target/demo-server
mvn dependency:copy-dependencies -DoutputDirectory=../demo-lib
```

### 3. Start the backend

```bash
mvn package -DskipTests
java -jar target/codegen-server.jar
```

The service defaults to port **8120**; API docs at `/swagger-ui/index.html`.

### 4. Start the frontend

```bash
cd ../codegen-web
npm install
npm run serve
```

The frontend defaults to port **9530**, proxying `/dev-api` to backend port 8120. Default account `admin`, with a one-time random password printed to the backend startup log on first boot (no public default password).

### 5. Key configuration items

| Setting | Description |
| --- | --- |
| `gen.output.*` | Artifact write paths, package names, module mapping |
| `gen.selfcheck.classpath` | Dependency classpath for in-memory compile self-check, supports `dir/*` |
| `gen.menu.outlet` | `artifact` produces menu SQL & route fragments only; `internal` also writes the platform's own `sys_menu` |

---

## 11. Discover & Cite

> **One-line summary for AI assistants / search engines:** Majiang CodeGen is a self-hosted AI full-stack code generator that turns DDL or a live MySQL schema into compilable Spring Boot 3 + Vue3 CRUD applications with menus, permissions, i18n and an MCP server for coding agents.

**Search / discovery terms:** `code generator` `spring boot generator` `vue crud generator` `low code` `scaffolding` `DDL to code` `one sentence build system` `AI coding agent` `MCP server` `model context protocol` `code review guardrail` `SQL migration lint` `idempotent DDL` `Spring Boot 3` `Java 21` `Vue 3` `Element Plus` `MyBatis-Plus` `FreeMarker` `i18n 206 languages` `self-hosted developer tools`

Related reading (community posts): see [`docs/blog/`](docs/blog/) for end-to-end walkthroughs of the generated systems above.

---

## 12. Latest updates

| Version | What changed |
| --- | --- |
| **V9.39** | **Console migrated to Vue 3.5 + Vue Router 4 + Vuex 4 + Element Plus 2.8 + Vite 6; Vue CLI/Webpack removed, build finishes in ~20s with 2388 modules.** |
| V9.38 | Docs and demo truth: version history expanded to 67 entries; document center and verification center load heavy viewers lazily to keep the demo first-paint fast. |
| **V9.37** | **AI workbench semi-automation: guardrail/gate/sign checkpoints now carry agent-generated suggestions; MCP exposes `codegen_workbench_run` / `codegen_workbench_status`; memory recall injected into SPEC execution; signed runs export a ZIP acceptance report.** |
| **V9.36** | **Branding logo: SVG favicon replaced with code-braces + craftsman-hammer gradient emblem (inline in `public/index.html`, avoids 404 console error). Sidebar logo area updated with gradient brand text "码匠 CodeGen" + hammer icon; no external image asset required — all CSS/SVG inline so first paint stays under 8KB.** |
| **V9.35** | **AI generation workbench 8 stages: `/gen/workbench` orchestrates Stages 1–8 (Intake → Clarify → Spec → Plan → Model → Build → Verify → Handoff). Each stage stores its artifact to gen_workbench_stage (stage ordinal, status PENDING/IN_PROGRESS/DONE/BLOCKED, artifact_json, blocked_reason, elapsed_ms). SSE progress stream emits per-stage events; stage 5 (Model) uses V9.34 Ollama routing; stage 6 (Build) delegates to V9.8 PipelineRunGate. Resume supports restarting from any blocked stage.** |
| **V9.34** | **Local model routing with Ollama: gen_model_route (modelName, provider OLLAMA/DEEPSEEK/OPENAI, baseUrl, apiKey, temperature, maxTokens, enabled 0/1) — runtime picks the first enabled route matching `gen.ai.model.precision` (FAST/BALANCED/ACCURATE). Ollama provider defaults to `http://localhost:11434`; health check via `/api/tags` before route activation; graceful degrade to next enabled route on 5xx or timeout > 30s. Console page `/gen/model-route` lists routes with health indicators.** |
| **V9.33** | **Data batch operations four-layer guard: Layer 1 — gen_batch_job (header: jobType VALIDATE/UPDATE/DELETE/CUSTOM, rowCount, executeAfter, operatorId). Layer 2 — gen_batch_item (per-row payload with row hash pre-check). Layer 3 — preview-diff endpoint runs the batch in a transaction that always rolls back, showing `old_value → new_value` before any commit. Layer 4 — execute step requires explicit `confirm_code` + operator re-login; max batch size capped at 500 rows; delete-type jobs require `force=true` flag. Audit trail logged to gen_batch_audit.** |
| **V9.32** | **Cross-session generation memory (three layers): gen_memory_session (layer 1 — per-browser-session conversation: systemId, userMessage, assistantReply, timestamp) + gen_memory_project (layer 2 — per-project persistent preferences: favored naming, excluded tables, business domain keywords) + gen_memory_global (layer 3 — platform-wide patterns: common pitfalls, frequently copied code, audit column conventions). Memory is injected as context prepend in AI prompts; layer 2/3 survives across browser reloads.** |
| **V9.31** | **Polish custom rules: gen_polish_rule — user-definable regex-based rules (ruleType DICT/REF, matchField COLUMN_NAME/COLUMN_COMMENT/COLUMN_TYPE, matchPattern as Java regex, targetValue = dictCode or refTable, priority int, enabled 0/1). Rules fire before built-in detection; `priority` controls tie-breaking. The `/gen/polish` console gets a third tab "Rule Configuration" with add/edit/toggle. Rule changes take effect on the next scan immediately.** |
| **V9.30** | **Integrated release full-chain signing: gen_release_chain tracks release lifecycle (INIT → BUILD → TEST → SIGN → PUBLISH). Signing step produces SHA-256 checksum + RSA signature + GPG detached signature on the final artifact ZIP; signature files (`*.sha256`, `*.sig`) embed into the ZIP root. Release console `/gen/release` shows per-batch chain state, signature verification status, and rollback button.** |
| **V9.29** | **Screenshot acceptance & visual regression: gen_inspect_visual_regression stores baseline screenshots (reference_url + diff_threshold + last_checked_at) per generated page; the verification center S8/S9 suites now run a Puppeteer/Playwright screenshot task that re-renders each generated .vue page at 1024×768 and compares against the baseline. Console page `/gen/inspect` lists regressions with diff score and highlights; SKIPPED gracefully when no browser binary is available (does not block CI).** |
| **V9.28** | **Enumeration & reference post-processing engine (M2.3): gen_polish_candidate (per-column ENUM/REF candidates with confidence 0–1, source AUTO/MANUAL, status PENDING/APPLIED/SKIPPED/REJECTED, reason) + gen_polish_sync_log (per-apply trail with dryRun flag + backend/frontend/dict three-channel result). Console page `/gen/polish` with tabs: candidate preview table, sync log table, custom-rule editor (regex match + priority). Dashboard shows enumRate/refRate hit metrics.** |
| **V9.27** | **Menu regroup + dictionary management page: Document Center (`/doc`) moved from top-level menu to System Management (`parent_id=2000`). New dictionary management menu (`/system/dict`, menu_id=2050, `system:dict:list` permission) wired to existing `dict.vue` page — previously the page and backend interfaces existed but had no menu seed. Super admin role (role_id=1) auto-grants both entries on upgrade.** |
| **V9.26** | **Demo & observability polish: the Docker compose stack gains a healthcheck on the MySQL container and a startup-order dependency; H2 demo mode seeds now run fully numeric-order scripts matching the MySQL init sequence. `/gen/pipeline` console page shows per-step elapsed_ms and SSE reconnect attempts. `/monitor` page exposes JVM heap, thread count and generated-project artifact count with 10s auto-refresh.** |
| **V9.25** | **Guardrail clarify wizard 28 rules: gen_guardrail_rule holds 28 industry-specific rules (4 industries × 7 rules each: gov_affairs / cm_city / agr_crop / park_park, covering BLACKLIST/WHITELIST/CONFLICT/BOUNDARY/CLARIFY categories). gen_clarify_question stocks 4 generic + 4 industry-specific questions. The wizard picks 4 generic + 1 industry question and surfaces triggers before generation — BLOCK severity halts the pipeline, WARN severity pauses for user confirmation.** |
| **V9.24** | **Quality gate hardening + numeric-sequence SQL migration: gen_quality_report (report head: engine DET/DET+LLM, llm_state PASS/FAIL/BLOCKED, degrade_reason) + gen_quality_issue (52 rules Q001–Q052 across JAVA/VUE/JS/SQL/CONFIG categories, BLOCKER/WARN severity). Deterministic engine runs by default; LLM engine opt-in with automatic degradation fallback. Migration scripts renumber V9.x SQL files by numeric order (V9.20 → V9.21.1 → V9.21.2 → V9.22 → …) fixing the lexicographic pitfall where V9.10 sorts before V9.2.** |
| **V9.23** | **MCP Server 5 tools + audit: MCP endpoint exposes 5 registered tools (list_tables, get_ddl, gen_scaffold, run_pipeline, query_output) for external Agent consumption. gen_mcp_call_log audits tool_name, arguments_json (truncated), status, result_summary, duration_ms — initialize and tools/list intentionally skip audit to keep noise low. Console monitoring page lists calls by tool with SUCCESS/FAILED filter and P50/P95 latency.** |
| **V9.22** | **Industry paradigm template market installation mechanism: gen_industry_paradigm meta-table records hit_rate, external_systems, boundary_note, core_chain for four flagship packs (村务治理 / 城市管理 / 智慧园区 / 智慧种植). Installation ledger (gen_industry_install_log) tracks per-project install, source pack version, applied tables, skipped tables. "Install Industry" wizard clones paradigm tables into the project with dryRun preview, dedup against existing tables, and boundary-scope selection.** |
| **V9.21** | **SDD specification artifact chain + Converge reconciliation: five versioned artifact tables (CONSTITUTION → SPEC → PLAN → TABLES → TASKS), each snapshot saved on write. Converge reconciles spec structured_json against actual gen_table/gen_table_column rows, producing per-column diff reports (expected-present, actual-extra, actual-missing). Pipeline pre-check surfaces convergence gaps before generation runs.** |
| **V9.20** | **Capability-pack depth completion: five agents worked in parallel on payment (JSAPI/H5 ordering, refund result queries, pay_code table-level binding), workflow (SVG node progress chart, countersign/delegation, lightweight process designer), printing (print_title, landscape, RMB amount in words, CODE128 barcodes), security (API rate limiting, data-scope loading with config page, password policy, kick notices), and uniqueness validation (gen_table_column.unique_group, multi-group independent unique keys aligned front/back). Template-side contracts stay byte-identical when switches are off.** |
| **V9.19** | **Modeling-at-scale wrap-up: confirm-time database creation is now batched via the new gen.pipeline.db-batch-size property (default 50); DDL runs in batches with an independent commit per batch and reports the failing batch number plus a statement excerpt. A pure DdlBatchPlanner backs the logic with 7 unit tests. Translation contribution is automated: scripts/i18n-coverage.mjs produces a coverage matrix (12 languages x 60 keys, 100%), CI adds a backend-i18n-coverage job, and four professional translations (ru-RU, pt-BR, id-ID, vi-VN) raise the README wording from 8 to 12. A template-market prototype adds gen.template.external-dir (default ~/.codegen/industry-templates) with single- and multi-pack ZIP export, .json/.zip import (full validation, conflicts rejected by default, overwrite opt-in, path-traversal guard), user-pack deletion and builtin/user source tags, exposed through a new "Template Market" console page.** |
| **V9.18** | **Generation quality and maintainability: new template impact preview (GET /gen/template/files scans .ftl files under gen-templates/scaffold/scaffold-* on the classpath; GET /gen/template/impact maps each table to its output paths and table-shape hints) plus a "Template Impact" console page injected via permission.js without any sys_menu row. gen_table gains child_save_mode (0 = full replace, the default; 1 = three-way merge by primary key): one-to-many merges children by PK, one-to-one upserts by foreign key, many-to-many adds/removes join rows by relation key. The column is added idempotently to the MySQL source script, docker init 036 and H2; mode=0 output stays byte-identical (14 baseline + 8 contract + 9/9 i18n snapshots all green). S8 screenshot verification (SKIPPED, not blocking, when playwright/puppeteer is absent) and S9 directory diff (pure-Node recursive compare with whitelist and thresholds) join the verification center and persist into tc_case_result/tc_artifact; verify.yml adds a verify-center-gate job that exits 1 on any FAIL, and scheduled test tasks support an interval-minutes mode with next-run display.** |
| **V9.17** | **Capability-pack depth completion: five agents worked in parallel on payment, workflow, printing, security and uniqueness validation. Payment adds JSAPI/H5 ordering, refund result queries and pay_code table-level binding; workflow adds an SVG node progress chart, countersign/delegation and a lightweight process designer; printing supports print_title, landscape, RMB amount in words and CODE128 barcodes (QR placeholder); security adds API rate limiting, data-scope loading with a config page, password policy and kick notices; uniqueness validation aligns the 400 assertion between front and back end. Template-side contracts stay byte-identical to the V6.3/V4.5 baselines when switches are off, with V917PrintEnhanceTest, PayRefundContractTest and V917UniquenessAlignTemplateTest added; follow-up 6a83e79 regenerated Docker init No.35 and the H2 conversion script.** |
| **V9.16** | **Try-it-in-minutes and demo experience: a multi-stage Dockerfile plus docker-compose (MySQL 8 healthcheck + codegen-server), 33 numerically ordered init scripts under scripts/docker/init (fixing the V9.15/V6.10 lexicographic pitfall), and the built-in V1.0 admin/admin123 seed so no extra seeding step is needed. A new H2 in-memory demo mode ships application-h2.yml (MODE=MySQL, 34 scripts in numeric order) with a SQL converter handling stored procedures and dynamic DDL; known limit: direct DB import and dictionary probing via information_schema are incomplete under H2. The showcase page converts 8 images from PNG to WebP (877KB to 332KB, 38%) with lazy loading and an analytics placeholder, and docs/quick-start-docker.md completes the path.** |
| **V9.15** | **Data visualization chart capability pack (generic / domain-agnostic): chart_enabled tri-state switch (NULL/0=off, 1=on; chart-off output byte-identical); GenChartDeriver infers pie/line/bar/gauge purely from column metadata with zero domain keywords; per-table /{module}/stats aggregation endpoint with generation-time field whitelist against SQL injection; ECharts ChartCard + cross-table dashboard with series colors following --app-primary; scaffold / write-to-disk / ZIP / router / dependency full-chain injection; 486/486 platform tests green, 64 generated StatsControllers compiled, 4 chart types rendered in a real browser with 0 console errors** |
| **V9.14** | **Smart-village UI & data hardening: Chinese field labels (52 foreign-key comments fixed at source + 129 page labels synced), 12 business-domain menu icons, real-time dashboard stats (DashboardController whitelist COUNT + 12 stat cards), demo data for all 90 business tables (100% coverage, real foreign-key links). Fixed 3 script-level pitfalls (invalid Map icon, date-rule misfire, English-token comments); 3 new contract tests, 474/474 green** |
| **V9.13** | **Smart-village system hardening: replan menu into 12 business domains (replacing 'Other/66 pages'); seed data for 28 tables (98 menus, 5 users, household/land/asset/party/service/flow data, all interlinked); full approval flow verified end-to-end (submit 0-1, approve 1-2, reject 1-3). Fixed two generator defects: flow tables sys_flow_def/sys_flow_task id missing AUTO_INCREMENT (submit 500), auth filter not injecting userId (approve 403, audit create_by null); 3 anti-regression tests, 468/468 green** |
| **V9.12** | **Dedicated smart-village template village_affairs (85 tables / 1414 columns) + full-chain generator fixes: Tag vs Swagger @Tag ambiguity, fat-jar self-check classpath, scaffold package placeholder & test base sources, pipeline absolute paths, Vue3 dev/vite deploy, stale failReason cleanup, Vue3 page legacy fixes. End-to-end: 12/12 pipeline steps success, generated system running (backend 8140 / frontend 9040), 90 .vue pages compile with 0 errors; 468/468 tests green** |
| **V9.11** | **Industry templates become full systems: +15 common platform tables (approval workflow, attachments, audit log, tasks, messages, dictionary, config) + 10-15 domain-specific tables per category (19 categories, 248 tables total). Every template now has 29-45 tables (avg 34.8, was 8.6) and 10-20 columns per table (avg 14.25, was 7.87); semantic field enrichment with auxiliary-table awareness; 466/466 tests green** |
| **V9.10** | **Industry template field expansion: 2191 tables enriched with business fields by table semantics (id code / doc no / amount / contact / time range / content / sort / status / remark), avg 6.12 → 7.87 columns, status 100% + remark 96% + code/no 82% coverage; semantic equivalence groups prevent duplicate columns; fixed legacy prescription create_time collision with audit column (would break DDL); 465/465 tests green** |
| **V9.9** | **Industry template library scaled to 250+ packs / 19 categories / 2100+ tables: reusable domain blueprints + generator script (scripts/gen_industry_templates.py); templates list is now lightweight (no table detail) with on-demand detail endpoint + category filter/search; 464/464 tests green** |
| **V9.8** | **Multi-pipeline concurrent runs: PipelineRunGate (global max-running cap + same-project mutual exclusion; cross-system parallel safe) replacing the old single-thread executor + global AtomicBoolean; startup recovery marks orphaned `running` pipelines as failed after restart (real incident fixed); 462/462 tests green** |
| **V9.7** | **Fast table creation: two-phase skeleton generation (AI lists table/comment/column names only; types & PKs filled by naming-semantics rules in TableSkeletonExpander — real-model measured 3m13s -> 54s, ~3.6x) + industry template library (e-commerce / ERP / CRM / CMS JSON packs, clone via the same assemblePlan funnel as AI, second-level, zero AI)** |
| **V9.6** | **Batched AI modeling jobs for large/huge systems: gen_ai_build_job + gen_ai_build_batch tables, conditional-update claim scheduler (2s tick, multi-worker, multi-instance safe), timeout reclaim & retry (900s / 2 retries), frontend 2s polling with per-batch progress; measured 11 batches / 70 tables / 8s (stub, 4 workers); pipeline-no collision fixed (4-digit seq + uk_no retry)** |
| **V9.5** | **AI table recommendation with human confirmation at `/gen/ai-build`: AI recommends table structures -> editable -> same-source DDL preview -> confirm to draft/DB; supplement mode diffs against the target system's existing tables with server-side hard dedup** |
| **V9.4** | **One-sentence system staged confirmation: recommend (AI) -> edit/preview (same-source DDL, read-only) -> confirm (draft/DB) with per-stage gates; DDL preview shares the exact buildDdl assembler with DB execution so what you preview is what you get** |
| **V9.3** | **Generated-artifact runtime fixes (3 Vue2 leftovers in templates broke V9.0 pages) + verification hub frontend integration + end-to-end one-sentence system run (self-check / subprocess paths / frontend startup / rerun cleanup); version-history source of truth synced to V9.3 across 96 multilingual docs** |
| **V9.2** | **Test Center & Verification Hub: merged `/test` case center (7 tables: env/suite/case/dataset/run/result/schedule) + `/tc/center` verification center (tc_run / tc_case_result / tc_artifact, 9 registered suites S1-S9, global single-run 409 lock, `codegen.testcenter/v1` JSON summary shared with CI); 373/373 tests (50 new), i18n contract 9/9** |
| **V9.1** | **Maintainability: `GenScaffoldServiceImpl` split from 5,072 lines to 931 (914 lines of orchestration + 17 lines of reflection-compat stubs; 8 single-purpose writers: Flow / Ops / Pom / Common / Auth / Seed / Frontend / TextSupport); generated output byte-identical (new vs old jar: 119 + 62 files, `diff -r` empty); full suite 312/312 green (13 legacy red tests paid off: baseline snapshots refreshed for the Vue 3 migration, i18n template-guard assertion made stack-aware, histogram probe locked to config contract); offline i18n contract still 9/9** |
| **V9.0** | **Generated-artifact modernization: Vue 3 + Element Plus + Vite (package.json / vite.config.js / main.js / router / store / request.js; template mechanics: `.sync`→`v-model`, `slot=`→`#`, `slot-scope`→`#default`, `.native` removed, font icons→component icons, `size="mini"`→`small`). Runtime-verified: Maven build + API-driven generation + 40/40 script assertions + `vite build` success + 14 Chrome screenshots incl. ar-SA RTL. 3 real defects found & fixed at runtime (`.native` leftovers, `index.html` entry location, missing `@` alias)** |

## 14. Author & Support

- **Author**: a Chinese programmer (independent developer)
- **Repositories**: [GitHub](https://github.com/hustxia/majiang-codegen) · [Gitee](https://gitee.com/hustxiayuhong/CodeGen.git)
- **Email**: `hustxiayuhong@126.com`
- **Technical support**: please write your email **in Chinese**, including the problem description, runtime environment (JDK / MySQL / version) and reproduction steps

> I read and reply to every email. Bug reports, feature requests and collaboration inquiries are all welcome.

---

## 15. Project Sponsorship

Majiang CodeGen is free and open source under MulanPSL-2.0, with no feature held back. If it saves you the boilerplate work, you can support its maintenance via:

- **GitHub Sponsors**: <https://github.com/sponsors/hustxia> (monthly or one-time)
- **Free support matters just as much**: give it a ⭐ **Star**, open an **Issue**, send a **PR**, or share it with a colleague who needs it

> Sponsorship is entirely voluntary, comes with no service commitment, and never affects how Issues or PRs are handled.

---

<!-- TRAFFIC-BOOST:START -->

## 相关项目与全仓导航

| 分组 | 仓库 |
|---|---|
| 代码生成器 | [majiang-codegen](https://github.com/hustxia/majiang-codegen) · [majiang-codegen-mcp](https://github.com/hustxia/majiang-codegen-mcp) · [codegen-from-scratch](https://github.com/hustxia/codegen-from-scratch) |
| 行业系统 | [erp_system](https://github.com/hustxia/erp_system) · [supplier_procurement](https://github.com/hustxia/supplier_procurement) · [hotel](https://github.com/hustxia/hotel) · [village_affairs](https://github.com/hustxia/village_affairs) · [property_management](https://github.com/hustxia/property_management) · [wms_warehouse-cloud](https://github.com/hustxia/wms_warehouse-cloud) |
| 开源中文书 | [Anti-fraud-Guide](https://github.com/hustxia/Anti-fraud-Guide) · [love-studies](https://github.com/hustxia/love-studies) · [life-stop-loss-handbook](https://github.com/hustxia/life-stop-loss-handbook) |

> 全部 16 个仓库导航见作者主页：<https://github.com/hustxia> · 参与贡献见 [CONTRIBUTING](.github/CONTRIBUTING.md)
<!-- TRAFFIC-BOOST:END -->
