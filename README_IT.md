# Majiang · Generatore di codice (CodeGen) — Introduzione al progetto

**Live demo:** [hustxia.github.io/majiang-codegen](https://hustxia.github.io/majiang-codegen/) · **Source:** [github.com/hustxia/majiang-codegen](https://github.com/hustxia/majiang-codegen)

[![verify](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml) [![License: Apache-2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)


<details>
<summary>All languages / 全部语言（48）</summary>

> Languages: [简体中文](README_ZH.md) · [繁體中文](README_ZH_TW.md) · [English](README.md) · [日本語](README_JA.md) · [한국어](README_KO.md) · [Türkçe](README_TR.md) · [Русский](README_RU.md) · [Tiếng Việt](README_VI.md) · [ไทย](README_TH.md) · [Deutsch](README_DE.md) · [Español](README_ES.md) · [Français](README_FR.md) · [Українська](README_UK.md) · [Polski](README_PL.md) · [Português (Brasil)](README_PT_BR.md) · [Português](README_PT.md) · [العربية](README_AR.md) · [فارسی](README_FA.md) · [Bahasa Indonesia](README_ID.md) · **Italiano** · [Ελληνικά](README_EL.md) · [മലയാളം](README_ML.md) · [Roman Urdu](README_UR_ROMA.md) · [اردو](README_UR.md) · [Română](README_RO.md) · [Български](README_BG.md) · [हिन्दी](README_HI.md) · [বাংলা](README_BN.md) · [Nederlands](README_NL.md) · [Svenska](README_SV.md) · [Dansk](README_DA.md) · [Suomi](README_FI.md) · [Norsk](README_NO.md) · [Čeština](README_CS.md) · [Magyar](README_HU.md) · [Hrvatski](README_HR.md) · [Slovenčina](README_SK.md) · [Slovenščina](README_SL.md) · [Eesti](README_ET.md) · [עברית](README_HE.md) · [தமிழ்](README_TA.md) · [తెలుగు](README_TE.md) · [မြန်မာ](README_MY.md) · [ខ្មែរ](README_KM.md) · [Filipino](README_TL.md) · [Kiswahili](README_SW.md) · [Հայերեն](README_HY.md) · [ქართული](README_KA.md)

</details>


---

> Un generatore di codice multi-progetto per **Spring Boot + Vue**: partendo dalla struttura delle tabelle del database, produce codice di business front-end e back-end **compilabile, eseguibile e pronto per menu e permessi**, e gestisce l'intero ciclo di consegna: scrittura su disco, backup, registrazione a libro mastro e rollback.

GitHub: https://github.com/hustxia/majiang-codegen

## 1. Cos'è questo progetto

CodeGen è una "fabbrica di codice" guidata dalle tabelle. Porta le tue tabelle di business (tramite importazione dal database o incollando DDL), configura i campi e gli interruttori di generazione, poi clicca "Genera" — produce il back-end Entity/Mapper/Service/Controller/DTO/VO, il front-end `api.js` e le pagine Vue, i menu e le rotte, persino le pagine di stampa A4 e gli scheletri di integration test, e li scrive in sicurezza nel tuo progetto target.

Non si limita a "sputare codice" — è una **pipeline di consegna con controlli di qualità e capacità di rollback**:

```
Table intake (DB import / DDL)
   → Field & switch configuration (with AI recommendations)
      → One-click generation: self-check → backup → write to disk → compile/validate → register menu → rebuild routes
         → Ledger bookkeeping → rollback-capable
```

---

## 2. Chi sono gli utenti e come lo usano

| Utente | Esigenza tipica | Il percorso offerto dalla piattaforma |
| --- | --- | --- |
| Sviluppatore back-end | Ha un gruppo di tabelle (o DDL) e vuole avviare rapidamente il CRUD | Pagina config tabella: importa → configura campi → Generazione con un clic |
| Sviluppatore full-stack / indipendente | Vuole partire da zero per un sistema completo (con login, permessi, dizionari) | Pagina Pipeline: costruisci un sistema con una frase |
| Responsabile di team | Vuole unificare lo stile di codice, le convenzioni e la struttura delle directory | Gestione sistema: un sistema = una configurazione di output, applicata in batch |
| Manutentore della piattaforma | Vuole modificare i template senza modificare il codice | Gestione template: modifica online, effetto immediato al salvataggio, con rollback delle versioni |

## 3. Quali problemi risolve

| Punto critico | Cosa fa CodeGen |
| --- | --- |
| L'inferno del CRUD ripetitivo — una pila di boilerplate per ogni tabella | Interruttori per tabella producono un front-end e back-end completi con un clic, inclusi CRUD, paginazione, validazione, import/export |
| Disallineamenti tra campi e API di front-end e back-end che causano continue correzioni di integrazione | Gli stessi metadati della tabella guidano sia le API back-end che le pagine front-end — nessuno scarto semantico |
| Convenzioni di team difficili da unificare; lo stile di ciascuno è diverso | I template sono la convenzione: 22 template FreeMarker gestiti centralmente, modificabili online con rollback delle versioni |
| I generatori "sovrascrivono e fanno perdere" la logica scritta a mano | Meccanismo di merge a blocchi-marcatore: il codice scritto a mano è preservato, vengono sostituite solo le regioni generate |
| Il codice generato non è affidabile finché non si compila | Self-check di compilazione in memoria (vero `javac`), controlli strutturali dei contratti, anteprima diff su disco — nulla viene scritto su disco se non compila |
| Realizzare uno nuovo sistema da zero richiede molto tempo | Pipeline "costruisci un sistema con una frase": crea DB → scaffold → genera → pacchetto → registra menu, completamente automatizzato |

---

## 4. Panoramica delle capacità

- **Acquisizione tabelle**: parsing DDL, importazione diretta dal database, procedura guidata di acquisizione batch, configurazione automatica delle colonne (controlli / validazione / dizionari / relazioni).
- **Forme delle tabelle**: tabella singola, tabella ad albero (API ad albero + griglia ad albero), master-detail (salvataggio nella stessa transazione + tab dettagli), tabelle di giunzione many-to-many.
- **Artefatti generati**: Entity / Mapper / Service / Controller / DTO / VO + `api.js` + pagine Vue + pagine di stampa A4 + scheletri di integration test.
- **Miglioramenti di business**: dropdown a relazione, traduzione dizionari, mascheramento dati, controlli di unicità, linkage dei form, permessi per ambito dati, import/export Excel, workflow di approvazione, pacchetti capacità pagamento / file / mobile.
- **Controlli di qualità**: self-check di compilazione in memoria (vero `javac`), controlli strutturali dei contratti, controlli di coerenza dei permessi, anteprima diff su disco, validazione reale degli artefatti front-end.
- **Atterraggio sicuro**: scrittura su disco + backup batch `.gen-backup`, merge a blocchi-marcatore per preservare il codice scritto a mano, libro mastro `gen_output` a quattro stati (creato / fuso / saltato / fallito), rollback storico.
- **Isolamento multi-sistema**: ogni progetto target è una "configurazione di sistema" (percorsi front/back, nomi dei pacchetti, prefisso gateway, classpath delle dipendenze, default degli interruttori di generazione) — più progetti serviti in parallelo.
- **Miglioramenti AI**: costruisci un sistema con una frase (modellazione AI), miglioramento seed-data tramite AI, configurazione consigliata per tabella tramite AI (anteprima diff + applicazione confermata).

---

## 5. Scenari tipici

| Scenario | Descrizione |
| --- | --- |
| Tabella ad albero | Dati gerarchici come le categorie di prodotto — API ad albero, griglia ad albero e dropdown di selezione padre prodotti automaticamente |
| CRUD a tabella singola | Clienti, prodotti, ecc. — dropdown a chiave esterna + traduzione dizionari + import/export pronti all'uso |
| Master-detail | Ordini di vendita + voci ordine — salvataggio nella stessa transazione, drawer dei dettagli con doppio tab (info master / dettagli) |
| Sola lettura / statistiche | Flussi di inventario, ecc. — interruttori di scrittura disattivati, solo query ed export |
| Documenti di stampa | Spunta l'interruttore "print" per produrre una pagina di stampa A4 e una rotta, con intestazione + tabella dettagli |
| Costruzione sistema con una frase | Descrivi il dominio di business — l'AI crea DB e tabelle + scaffold + generazione completa + registrazione menu in un'unica soluzione |

> Tutti gli scenari hanno demo eseguibili (progetto `demo_admin`) con screenshot — vedi `docs/典型场景操作指南-演示后台demo.md` (cinese).

---

## 6. Flusso di lavoro principale

```
┌─────────────┐   ┌───────────────────┐   ┌──────────────────────────────────────────────────┐
│ Table intake │ → │ Field/switch conf. │ → │ One-click generate (self-check→backup→write→     │ → │ Ledger · Rollback │
│              │   │                    │   │ compile→menu→route)                              │   │                   │
└─────────────┘   └───────────────────┘   └──────────────────────────────────────────────────┘
  DB import/DDL     controls/validation     Lands on disk only after all quality gates pass;      Batch-level traceability
                    /dictionaries           hand-written code is preserved
```

- **Anteprima diff**: gli artefatti generati vengono confrontati file per file con lo stato attuale su disco; confermi prima che venga scritto qualcosa, evitando sovrascritture accidentali.
- **Libro mastro di generazione**: ogni file registra la sua azione, il conteggio dei byte, l'MD5 e la posizione del backup; un'intera batch può essere ripristinata.

---

## 7. Costruisci un sistema con una frase (Pipeline)

Una capacità di alto livello volta a "realizzare un back-end da zero". Dopo che descrivi il dominio di business, la pipeline avanza automaticamente attraverso 5 fasi:

| Fase | Significato |
| --- | --- |
| `CHECK` | Valida la configurazione del progetto target e il classpath delle dipendenze |
| `WRITE` | Crea database e tabelle, scrive scaffold e artefatti generati |
| `COMPILE` | Backend `mvn package` / build front-end, self-check di compilazione in memoria |
| `MENU` | Produce e registra i permessi dei menu (due uscite: SQL artefatto / scrittura diretta interna) |
| `ROUTE` | Ricostruisce i frammenti di rotta del front-end |

Un fallimento in qualsiasi fase interrompe immediatamente con un errore leggibile per una facile individuazione.

---

## 8. Architettura di sistema

Front-end e back-end separati, due repository che collaborano:

| Repository | Ruolo | Stack |
| --- | --- | --- |
| `codegen-server` | Backend: motore di generazione, template, validazione, libro mastro, pipeline | Java 21 · Spring Boot 3.2.5 · MyBatis-Plus 3.5.5 · FreeMarker · JWT · MySQL 8 · springdoc-openapi |
| `codegen-web` | Frontend: console (config tabella / template / libro mastro / gestione sistema) | Vue 2.7 · Element UI (platform console only; generated projects use Vue 3 + Element Plus + Vite) · axios · Vue Router (modalità history) |

Livelli del back-end:

```
controller/    API layer (Gen* generation chain / Sys* system management / pipeline)
service/impl/  Core implementations (generation chain, template engine, merge, validation, pipeline execution)
util/          Template engine, model assembly, marker-block merge, self-check compilation
config/        Output config, self-check config, template seeder
common/        Result / BaseEntity / exceptions / audit
resources/gen-templates/   22 FreeMarker templates (backend / frontend / shared / test groups)
```

**Capacità di base che il progetto target deve fornire** (il generatore produce solo codice di business; una base mancante fallisce silenziosamente):

1. Plugin di paginazione MyBatis-Plus (`PaginationInnerInterceptor`)
2. Classi di base come `Result` / `BaseEntity` / `PageQuery` (il prefisso del pacchetto deve corrispondere a `root-package`)
3. Frontend `utils/request.js` con `toPageData` (converte `Page{records,total}` in `{list,total}`)
4. Dipendenze `springdoc-openapi-starter-webmvc-ui` (il codice generato usa `@Operation`) e `poi-ooxml` (Excel)

---

## 9. Stack tecnologico in sintesi

| Dimensione | Scelta |
| --- | --- |
| Linguaggio / framework back-end | Java 21 / Spring Boot 3.2.5 |
| Persistenza | MyBatis-Plus 3.5.5 |
| Motore di template | FreeMarker (22 template seed, modifica online + rollback versioni) |
| Sicurezza | Autenticazione JWT |
| Database | MySQL 8 |
| Frontend (generated projects) | Vue 3 + Element Plus + Vite |
| Frontend (platform console) | Vue 2.7 + Element UI |
| AI locale | qwen2.5-coder:7b (modellazione / config consigliata / miglioramento seed-data) |
| Documentazione API | springdoc-openapi (Swagger UI) |

---

## 10. Avvio rapido

### 1. Crea il database (13 tabelle di piattaforma + account predefinito admin/admin123)

```bash
mysql -uroot -p -e "CREATE DATABASE gen_platform DEFAULT CHARSET utf8mb4;"
mysql -uroot -p gen_platform < docs/sql/V1.0__init.sql
```

### 2. Configura il progetto target

Copia il template di configurazione e adattalo ai tuoi percorsi locali:

```bash
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
```

`application-local.yml` è escluso da `.gitignore` e non verrà committato. Impostazioni chiave:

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

Esporta la directory delle dipendenze per il self-check così:

```bash
cd your-target/demo-server
mvn dependency:copy-dependencies -DoutputDirectory=../demo-lib
```

### 3. Avvia il back-end

```bash
mvn package -DskipTests
java -jar target/codegen-server.jar
```

Il servizio usa di default la porta **8120**; documentazione API su `/swagger-ui/index.html`.

### 4. Avvia il front-end

```bash
cd ../codegen-web
npm install
npm run serve
```

Il front-end usa di default la porta **9530**, con proxy di `/dev-api` alla porta 8120 del back-end. Account predefinito `admin / admin123`.

### 5. Voci di configurazione chiave

| Impostazione | Descrizione |
| --- | --- |
| `gen.output.*` | Percorsi di scrittura artefatti, nomi dei pacchetti, mappatura dei moduli |
| `gen.selfcheck.classpath` | Classpath delle dipendenze per il self-check di compilazione in memoria, supporta `dir/*` |
| `gen.menu.outlet` | `artifact` produce solo SQL menu e frammenti di rotta; `internal` scrive anche il `sys_menu` della piattaforma stessa |

---

## 11. Mappa della documentazione

| Documento | Contenuto |
| --- | --- |
| `docs/代码生成器-操作手册.md` (cinese) | Distribuzione, avvio in 5 minuti, config tabella, acquisizione batch, gestione template, libro mastro, catalogo API, pipeline completa (con screenshot) |
| `docs/典型场景操作指南-演示后台demo.md` (cinese) | 6 tabelle che coprono 5 scenari tipici, con demo eseguibile e screenshot di esecuzione reale |
| `docs/项目介绍.md` | Documento di introduzione al progetto, stessa fonte di questo file |
| `docs/代码生成器-Vx.x-规划.md` | Piani di versione e inventari di funzionalità da V3.1 → V7.3 |
| `codegen-web/README.md` | Riferimento di avvio rapido per la console front-end |

---

## 12. Cronologia versioni

| Versione | Tema / documento di piano | Commit di rilascio |
| --- | --- | --- |
| V1.2 / V1.3 | Generazione / batch / rollback con un clic; anteprima diff e sincronizzazione strutturale | — (solo nei commenti di `src/api/gen.js`) |
| V2.0 | Rotte dinamiche (albero menu consegnato dal back-end) | — |
| V3.0 / V3.1 | Libro mastro multi-sistema; loop multi-sistema + primi test automatizzati | V3.1 (174 righe) |
| V4.2 | Risultati di generazione tracciabili e con rollback (scrittura libro mastro) | V4.2 (292 righe) |
| V4.3 | Regressione template e guardrail di qualità | V4.3 (200 righe) |
| V4.4 | Un-master-molti-detail, completezza scrittura a cascata, lane template | V4.4 (154 righe) |
| V4.5 | Documenti di stampa A4 (zero dipendenze di terze parti) | V4.5 (127 righe) |
| V5.0 | Costruzione sistema con una frase: pipeline + modellazione AI + base scaffold | — |
| V5.1 | Auto-completamento colonne di audit DDL | V5.1 (100 righe) |
| V5.2 | Passo di inizializzazione seed-data della pipeline | V5.2 (107 righe), 84ec8dd |
| V5.5 | Chiusura generazione progetto multi-modulo | af73dd3 |
| V6.0 | Infrastruttura a microservizi (Nacos / Gateway / Feign, terza modalità "micro") | V6.0 (111 righe), 1deecbd |
| V6.1 | Motore duale workflow Activiti | V6.1 (100 righe), 02b671e |
| V6.2 | Superficie di consegna artefatti (CLI / artefatti di distribuzione / sicurezza config) | V6.2 (114 righe), 02b671e |
| V6.3 | Pacchetto capacità pagamento (WeChat / Alipay + Mock) | V6.3 (104 righe), 1c4ee6a, 22eede5 |
| V6.4 | Baseline permessi e sicurezza (persistenza token / BCrypt / permessi API / protezione login) | V6.4 (107 righe), 007a202 |
| V6.5 | Mobile uni-app (H5 + Mini Program WeChat) | V6.5 (105 righe), 779ac41 |
| V6.6 | Pacchetto capacità file | 98f3c09 |
| V6.7 | Accettazione factory test artefatti (test_enabled tri-state + skeleton H2) | V6.7 (134 righe), 4e7d318 |
| V6.8 | Manutenibilità artefatti (dryRun / skip protetto / parametrizzazione brand) | V6.8 (141 righe), be6f858 |
| V6.9 | Centro documentazione piattaforma (base back-end, front-end completato nella stessa batch) | — |
| V6.10 | Osservabilità piattaforma: Actuator + finestra metriche in memoria + pagina monitor incorporata | — |
| V7.0 | Raccomandazioni pagine e menu AI (anteprima / applica) | V7.0 (94 righe), 45f2670 |
| V7.1 | Miglioramento seed-data AI (l'AI possiede la semantica, le regole possiedono la struttura) | V7.1 (42 righe), 5ca6e72 |
| V7.2 | Deliverable SQL scritti in `db/` dopo pipeline riuscita | eebff88 |
| **V7.3** | **Affidabilità di consegna: test artefatti compilati self-check / uscita unificata consegna SQL / raccomandazioni AI per tabella** | **V7.3 (138 righe)** |
| **V7.4** | Consegna ripetibile: distribuibile da un database vuoto, ogni commit garantito eseguibile | c306e29 |
| **V7.5** | Configurazione lingua del progetto: elenco di 206 lingue / lingua predefinita / lingue abilitate, iniezione di lang e dir nei generati | 7a9afa0 + abac56d |
| **V8.0** | i18n a pagina intera: framework di 206 lingue (8 tradotte professionalmente), i18n a doppia via con contratto zero-diff in OFF | 9e5dd57 → 7d57aea |
| **V8.1** | Rafforzamento qualità: harness di contratto offline (9 modalità, zero-diff OFF) + test unitari i18n-core + gate CI + suddivisione onesta del README (framework 206 / tradotte 8) + check-locale-keys.mjs | 93a12d5 + e49330b |
| **V9.0** | Artefatti generati modernizzati a Vue 3 + Element Plus + Vite; verificati a runtime (40/40 asserzioni, vite build riuscita, 14 screenshot incl. ar-SA RTL); 3 difetti runtime corretti | 93a12d5 + e49330b  |
| **V9.1** | **Refactoring per manutenibilità · `GenScaffoldServiceImpl` 5,072 → 931 lines / 8 Writers; generated output byte-identical (new vs old jar: 119 + 62 files, `diff -r` empty); 312/312 tests; offline i18n contract 9/9** | 654b8e0 → b0d081e  |
| **V9.2** | **Centro di test e centro di verifica · Test Center (7 tables: env/suite/case/dataset/run/result/schedule) + Verification Center (tc_run/tc_case_result/tc_artifact, 9 suites S1-S9, single-run 409 lock, `codegen.testcenter/v1`); 373/373 tests; 206/206 locales; output byte-identical** | V9.2 release, **Versione attuale** |
| **V9.3** | **Generated-artifact runtime fixes (3 Vue2 leftovers in templates broke V9.0 pages) + verification hub frontend integration + end-to-end one-sentence system run (self-check / subprocess paths / frontend startup / rerun cleanup); version-history source of truth synced to V9.3 across 96 multilingual docs** | 52f3bab / 8dabbd1 / 85e279c |
| **V9.4** | **One-sentence system staged confirmation: recommend (AI) -> edit/preview (same-source DDL, read-only) -> confirm (draft/DB) with per-stage gates; DDL preview shares the exact buildDdl assembler with DB execution so what you preview is what you get** | b3f0587 (incl. leftover intake) |
| **V9.5** | **AI table recommendation with human confirmation at `/gen/ai-build`: AI recommends table structures -> editable -> same-source DDL preview -> confirm to draft/DB; supplement mode diffs against the target system's existing tables with server-side hard dedup** | 570f6fc + 3104317 |
| **V9.6** | **Batched AI modeling jobs for large/huge systems: gen_ai_build_job + gen_ai_build_batch tables, conditional-update claim scheduler (2s tick, multi-worker, multi-instance safe), timeout reclaim & retry (900s / 2 retries), frontend 2s polling with per-batch progress; measured 11 batches / 70 tables / 8s (stub, 4 workers); pipeline-no collision fixed (4-digit seq + uk_no retry)** | 5a2bcac + ecbe2ba |
| **V9.7** | **Fast table creation: two-phase skeleton generation (AI lists table/comment/column names only; types & PKs filled by naming-semantics rules in TableSkeletonExpander — real-model measured 3m13s -> 54s, ~3.6x) + industry template library (e-commerce / ERP / CRM / CMS JSON packs, clone via the same assemblePlan funnel as AI, second-level, zero AI)** | d38ba7c + fd2440c |
| **V9.8** | **Multi-pipeline concurrent runs: PipelineRunGate (global max-running cap + same-project mutual exclusion; cross-system parallel safe) replacing the old single-thread executor + global AtomicBoolean; startup recovery marks orphaned `running` pipelines as failed after restart (real incident fixed); 462/462 tests green** | 157f5ca + 07e8607, **current** |
| **V9.9** | **Industry template library scaled to 250+ packs / 19 categories / 2100+ tables: reusable domain blueprints + generator script (scripts/gen_industry_templates.py); templates list is now lightweight (no table detail) with on-demand detail endpoint + category filter/search; 464/464 tests green** | pending, **current** |
| **V9.10** | **Industry template field expansion: 2191 tables enriched with business fields by table semantics (id code / doc no / amount / contact / time range / content / sort / status / remark), avg 6.12 → 7.87 columns, status 100% + remark 96% + code/no 82% coverage; semantic equivalence groups prevent duplicate columns; fixed legacy prescription create_time collision with audit column (would break DDL); 465/465 tests green** | pending, **current** |
| **V9.11** | **Industry templates become full systems: +15 common platform tables (approval workflow, attachments, audit log, tasks, messages, dictionary, config) + 10-15 domain-specific tables per category (19 categories, 248 tables total). Every template now has 29-45 tables (avg 34.8, was 8.6) and 10-20 columns per table (avg 14.25, was 7.87); semantic field enrichment with auxiliary-table awareness; 466/466 tests green** | pending, **current** |
| **V9.12** | **Dedicated smart-village template: village_affairs (85 tables / 1414 columns) covering household registration, land rights, three-asset management, party governance, three-affairs disclosure, convenience services, human settlement and sentiment analytics; dedicated generator script with Chinese column-comment dictionary, idempotent and audit-safe; generic deepening scripts skip dedicated templates; 467/467 tests green** | pending, **current** |
| **V9.13** | **Smart-village system hardening: replan menu into 12 business domains (replacing 'Other/66 pages'); seed data for 28 tables (98 menus, 5 users, household/land/asset/party/service/flow data, all interlinked); full approval flow verified end-to-end (submit 0-1, approve 1-2, reject 1-3). Fixed two generator defects: flow tables sys_flow_def/sys_flow_task id missing AUTO_INCREMENT (submit 500), auth filter not injecting userId (approve 403, audit create_by null); 3 anti-regression tests, 468/468 green** | 049027a, **current** |
| **V9.14** | **Smart-village UI & data hardening: Chinese field labels (52 foreign-key comments fixed at source + 129 page labels synced), 12 business-domain menu icons, real-time dashboard stats (DashboardController whitelist COUNT + 12 stat cards), demo data for all 90 business tables (100% coverage, real foreign-key links). Fixed 3 script-level pitfalls (invalid Map icon, date-rule misfire, English-token comments); 3 new contract tests, 474/474 green** | 039ae7e, **current** |
| **V9.15** | **Data visualization chart capability pack (generic / domain-agnostic): chart_enabled tri-state switch (NULL/0=off, 1=on; chart-off output byte-identical); GenChartDeriver infers pie/line/bar/gauge purely from column metadata with zero domain keywords; per-table /{module}/stats aggregation endpoint with generation-time field whitelist against SQL injection; ECharts ChartCard + cross-table dashboard with series colors following --app-primary; scaffold / write-to-disk / ZIP / router / dependency full-chain injection; 486/486 platform tests green, 64 generated StatsControllers compiled, 4 chart types rendered in a real browser with 0 console errors** | 69d5a06 (web 5097231), **current** |
| **V9.16** | **Try-it-in-minutes and demo experience: a multi-stage Dockerfile plus docker-compose (MySQL 8 healthcheck + codegen-server), 33 numerically ordered init scripts under scripts/docker/init (fixing the V9.15/V6.10 lexicographic pitfall), and the built-in V1.0 admin/admin123 seed so no extra seeding step is needed. A new H2 in-memory demo mode ships application-h2.yml (MODE=MySQL, 34 scripts in numeric order) with a SQL converter handling stored procedures and dynamic DDL; known limit: direct DB import and dictionary probing via information_schema are incomplete under H2. The showcase page converts 8 images from PNG to WebP (877KB to 332KB, 38%) with lazy loading and an analytics placeholder, and docs/quick-start-docker.md completes the path.** | d1ca428 |
| **V9.17** | **Capability-pack depth completion: five agents worked in parallel on payment, workflow, printing, security and uniqueness validation. Payment adds JSAPI/H5 ordering, refund result queries and pay_code table-level binding; workflow adds an SVG node progress chart, countersign/delegation and a lightweight process designer; printing supports print_title, landscape, RMB amount in words and CODE128 barcodes (QR placeholder); security adds API rate limiting, data-scope loading with a config page, password policy and kick notices; uniqueness validation aligns the 400 assertion between front and back end. Template-side contracts stay byte-identical to the V6.3/V4.5 baselines when switches are off, with V917PrintEnhanceTest, PayRefundContractTest and V917UniquenessAlignTemplateTest added; follow-up 6a83e79 regenerated Docker init No.35 and the H2 conversion script.** | 88da5ad, 6a83e79 |
| **V9.18** | **Qualità della generazione e manutenibilità: anteprima dell'impatto dei template e child_save_mode (0 = sostituzione totale, 1 = fusione a tre vie; mode 0 identico byte per byte), con screenshot S8 e diff S9 nel centro di verifica e nel gate CI.** | a5f5b10 |
| **V9.19** | **Modellazione su larga scala: DDL a lotti in confirm (50 predefinito, 7 test unitari), copertura i18n di 12 lingue × 60 chiavi al 100% (quattro nuove traduzioni) e prototipo di mercato template con directory esterna e import/export ZIP/JSON.** | 0863a1f |
| **V9.20** | **Capability-pack depth completion: five agents worked in parallel on payment (JSAPI/H5 ordering, refund result queries, pay_code table-level binding), workflow (SVG node progress chart, countersign/delegation, lightweight process designer), printing (print_title, landscape, RMB amount in words, CODE128 barcodes), security (API rate limiting, data-scope loading with config page, password policy, kick notices), and uniqueness validation (gen_table_column.unique_group, multi-group independent unique keys aligned front/back). Template-side contracts stay byte-identical when switches are off.** | — |
| **V9.21** | **SDD specification artifact chain + Converge reconciliation: five versioned artifact tables (CONSTITUTION → SPEC → PLAN → TABLES → TASKS), each snapshot saved on write. Converge reconciles spec structured_json against actual gen_table/gen_table_column rows, producing per-column diff reports (expected-present, actual-extra, actual-missing). Pipeline pre-check surfaces convergence gaps before generation runs.** | — |
| **V9.22** | **Industry paradigm template market installation mechanism: gen_industry_paradigm meta-table records hit_rate, external_systems, boundary_note, core_chain for four flagship packs (村务治理 / 城市管理 / 智慧园区 / 智慧种植). Installation ledger (gen_industry_install_log) tracks per-project install, source pack version, applied tables, skipped tables. "Install Industry" wizard clones paradigm tables into the project with dryRun preview, dedup against existing tables, and boundary-scope selection.** | — |
| **V9.23** | **MCP Server 5 tools + audit: MCP endpoint exposes 5 registered tools (list_tables, get_ddl, gen_scaffold, run_pipeline, query_output) for external Agent consumption. gen_mcp_call_log audits tool_name, arguments_json (truncated), status, result_summary, duration_ms — initialize and tools/list intentionally skip audit to keep noise low. Console monitoring page lists calls by tool with SUCCESS/FAILED filter and P50/P95 latency.** | — |
| **V9.24** | **Quality gate hardening + numeric-sequence SQL migration: gen_quality_report (report head: engine DET/DET+LLM, llm_state PASS/FAIL/BLOCKED, degrade_reason) + gen_quality_issue (52 rules Q001–Q052 across JAVA/VUE/JS/SQL/CONFIG categories, BLOCKER/WARN severity). Deterministic engine runs by default; LLM engine opt-in with automatic degradation fallback. Migration scripts renumber V9.x SQL files by numeric order (V9.20 → V9.21.1 → V9.21.2 → V9.22 → …) fixing the lexicographic pitfall where V9.10 sorts before V9.2.** | — |
| **V9.25** | **Guardrail clarify wizard 28 rules: gen_guardrail_rule holds 28 industry-specific rules (4 industries × 7 rules each: gov_affairs / cm_city / agr_crop / park_park, covering BLACKLIST/WHITELIST/CONFLICT/BOUNDARY/CLARIFY categories). gen_clarify_question stocks 4 generic + 4 industry-specific questions. The wizard picks 4 generic + 1 industry question and surfaces triggers before generation — BLOCK severity halts the pipeline, WARN severity pauses for user confirmation.** | — |
| **V9.26** | **Demo & observability polish: the Docker compose stack gains a healthcheck on the MySQL container and a startup-order dependency; H2 demo mode seeds now run fully numeric-order scripts matching the MySQL init sequence. `/gen/pipeline` console page shows per-step elapsed_ms and SSE reconnect attempts. `/monitor` page exposes JVM heap, thread count and generated-project artifact count with 10s auto-refresh.** | — |
| **V9.27** | **Menu regroup + dictionary management page: Document Center (`/doc`) moved from top-level menu to System Management (`parent_id=2000`). New dictionary management menu (`/system/dict`, menu_id=2050, `system:dict:list` permission) wired to existing `dict.vue` page — previously the page and backend interfaces existed but had no menu seed. Super admin role (role_id=1) auto-grants both entries on upgrade.** | — |
| **V9.28** | **Enumeration & reference post-processing engine (M2.3): gen_polish_candidate (per-column ENUM/REF candidates with confidence 0–1, source AUTO/MANUAL, status PENDING/APPLIED/SKIPPED/REJECTED, reason) + gen_polish_sync_log (per-apply trail with dryRun flag + backend/frontend/dict three-channel result). Console page `/gen/polish` with tabs: candidate preview table, sync log table, custom-rule editor (regex match + priority). Dashboard shows enumRate/refRate hit metrics.** | — |
| **V9.29** | **Screenshot acceptance & visual regression: gen_inspect_visual_regression stores baseline screenshots (reference_url + diff_threshold + last_checked_at) per generated page; the verification center S8/S9 suites now run a Puppeteer/Playwright screenshot task that re-renders each generated .vue page at 1024×768 and compares against the baseline. Console page `/gen/inspect` lists regressions with diff score and highlights; SKIPPED gracefully when no browser binary is available (does not block CI).** | — |
| **V9.30** | **Integrated release full-chain signing: gen_release_chain tracks release lifecycle (INIT → BUILD → TEST → SIGN → PUBLISH). Signing step produces SHA-256 checksum + RSA signature + GPG detached signature on the final artifact ZIP; signature files (`*.sha256`, `*.sig`) embed into the ZIP root. Release console `/gen/release` shows per-batch chain state, signature verification status, and rollback button.** | — |
| **V9.31** | **Polish custom rules: gen_polish_rule — user-definable regex-based rules (ruleType DICT/REF, matchField COLUMN_NAME/COLUMN_COMMENT/COLUMN_TYPE, matchPattern as Java regex, targetValue = dictCode or refTable, priority int, enabled 0/1). Rules fire before built-in detection; `priority` controls tie-breaking. The `/gen/polish` console gets a third tab "Rule Configuration" with add/edit/toggle. Rule changes take effect on the next scan immediately.** | — |
| **V9.32** | **Cross-session generation memory (three layers): gen_memory_session (layer 1 — per-browser-session conversation: systemId, userMessage, assistantReply, timestamp) + gen_memory_project (layer 2 — per-project persistent preferences: favored naming, excluded tables, business domain keywords) + gen_memory_global (layer 3 — platform-wide patterns: common pitfalls, frequently copied code, audit column conventions). Memory is injected as context prepend in AI prompts; layer 2/3 survives across browser reloads.** | — |
| **V9.33** | **Data batch operations four-layer guard: Layer 1 — gen_batch_job (header: jobType VALIDATE/UPDATE/DELETE/CUSTOM, rowCount, executeAfter, operatorId). Layer 2 — gen_batch_item (per-row payload with row hash pre-check). Layer 3 — preview-diff endpoint runs the batch in a transaction that always rolls back, showing `old_value → new_value` before any commit. Layer 4 — execute step requires explicit `confirm_code` + operator re-login; max batch size capped at 500 rows; delete-type jobs require `force=true` flag. Audit trail logged to gen_batch_audit.** | — |
| **V9.34** | **Local model routing with Ollama: gen_model_route (modelName, provider OLLAMA/DEEPSEEK/OPENAI, baseUrl, apiKey, temperature, maxTokens, enabled 0/1) — runtime picks the first enabled route matching `gen.ai.model.precision` (FAST/BALANCED/ACCURATE). Ollama provider defaults to `http://localhost:11434`; health check via `/api/tags` before route activation; graceful degrade to next enabled route on 5xx or timeout > 30s. Console page `/gen/model-route` lists routes with health indicators.** | — |
| **V9.35** | **AI generation workbench 8 stages: `/gen/workbench` orchestrates Stages 1–8 (Intake → Clarify → Spec → Plan → Model → Build → Verify → Handoff). Each stage stores its artifact to gen_workbench_stage (stage ordinal, status PENDING/IN_PROGRESS/DONE/BLOCKED, artifact_json, blocked_reason, elapsed_ms). SSE progress stream emits per-stage events; stage 5 (Model) uses V9.34 Ollama routing; stage 6 (Build) delegates to V9.8 PipelineRunGate. Resume supports restarting from any blocked stage.** | — |
| **V9.36** | **Branding logo: SVG favicon replaced with code-braces + craftsman-hammer gradient emblem (inline in `public/index.html`, avoids 404 console error). Sidebar logo area updated with gradient brand text "码匠 CodeGen" + hammer icon; no external image asset required — all CSS/SVG inline so first paint stays under 8KB.** | — |
| **V9.37** | **AI workbench semi-automation: guardrail/gate/sign checkpoints now carry agent-generated suggestions; MCP exposes `codegen_workbench_run` / `codegen_workbench_status`; memory recall injected into SPEC execution; signed runs export a ZIP acceptance report.** | — |
| V9.38 | Docs and demo truth: version history expanded to 67 entries; document center and verification center load heavy viewers lazily to keep the demo first-paint fast. | — |
| **V9.39** | **Console migrated to Vue 3.5 + Vue Router 4 + Vuex 4 + Element Plus 2.8 + Vite 6; Vue CLI/Webpack removed, build finishes in ~20s with 2388 modules.** | — |

---

> **Osservabilità piattaforma V6.10**: integra Actuator + Micrometer, campionamento ogni 5 secondi in un buffer circolare in memoria (finestra di 30 minuti), più una nuova pagina incorporata "System Monitor" — API di aggregazione back-end `/monitor/*` + pannelli ECharts front-end. Solo gli endpoint `health/info/metrics` sono in whitelist; `/actuator/health` è senza token mentre `metrics` ecc. richiedono auth; `env/beans/heapdump/threaddump/loggers` non vengono mai esposti. La finestra di campionamento è solo per-processo, persa al riavvio e non condivisa tra le istanze. Vedi `docs/可观测性说明.md` (cinese) per i dettagli.

## 13. Stato del progetto

- La linea di versione pianificata corrente ha raggiunto **V9.8** (le capacità continuano a iterare: modellazione AI, miglioramento seed-data, sistema di pacchetti capacità, ecc.).
- Un progetto demo compagno `demo_admin` (back-end 8140 / front-end 9040) copre scenari albero / CRUD / master-detail / sola lettura / stampa ed è eseguibile in autonomia per la verifica.
- Entrambi i repository sono ospitati su Gitee: `https://gitee.com/hustxiayuhong/CodeGen.git`

---

## 14. Autore e supporto

- **Autore**: un programmatore cinese (sviluppatore indipendente)
- **Email**: `hustxiayuhong@126.com`
- **Supporto tecnico**: scrivi la tua email **in cinese**, includendo la descrizione del problema, l'ambiente di esecuzione (JDK / MySQL / versione) e i passi per riprodurlo

> Leggo e rispondo a ogni email. Segnalazioni di bug, richieste di funzionalità e proposte di collaborazione sono tutte benvenute.

---

## 15. Confronto con strumenti simili

CodeGen is neither a mere code snippet generator nor a full-stack low-code platform — it sits in a specific niche. Here is how it positions itself relative to the more commonly known tools in the Spring Boot / Java ecosystem.

### vs. Snippet Generators (JPA Buddy · MapStruct · Spring Initializr)

Tools like **JPA Buddy**, **MapStruct**, and **Spring Initializr** are great for scaffolding and small ergonomic wins, but they only produce **fragments**: an entity here, a mapper there, some DTO conversion helpers, or an empty starter project. You still need to wire up the CRUD pages, menus, routes, and permission codes by hand — and when the table changes, you re-do it.

CodeGen, by contrast, produces a **zero-edit, runnable vertical slice**: full backend (Entity → Mapper → Service → Controller → DTO/VO) + full frontend (`api.js` + Vue pages + A4 print page) + menu + route registration. Bring your DDL, click once, and the feature is live.

### vs. Scaffold Frameworks (JeecgBoot · RuoYi · dlow)

**JeecgBoot**, **RuoYi**, and similar frameworks ship a complete admin scaffold first, then bolt a code generator on top. You are required to **fork their scaffold**, carry its conventions, its authentication layer, its menu schema, its file layout, and — critically — its upgrade story. The generator **inherits the parent framework's biases** (e.g., dynamic datasource conventions, Shiro/Spring Security choices, front-end tech-lock).

CodeGen takes the opposite stance: **it never touches your project's infrastructure**. It assumes your project already has `Result`, `BaseEntity`, `PageQuery`, `PaginationInnerInterceptor`, and a `utils/request.js` that returns `{list, total}`. It only **drops business code into your existing layout**, alongside whatever auth stack, UI, and conventions you already chose. No fork. No convention hijack. Clean, surgical.

### vs. Built-in Generators (Yunzhai · JeecgBoot built-in · RuoYi built-in)

Many scaffolds now include a code generator inside them. The generated code works — but quality gates are usually weak: no real compilation check, no structured contract test, no template versioning, no rollback, and no change ledger. When a template change produces broken output, you won't find out until runtime.

CodeGen's **quality-gate chain** is its differentiator:

| Step | What it actually does |
| --- | --- |
| Preview & diff | Generates to memory, renders per-file diffs against disk, you confirm before anything is written |
| Write with backup | Every touched file is copied to `.gen-backup/<batchNo>/` before being overwritten |
| Marked-zone merge | Hand-written code inside `// gen:begin-end` blocks is preserved; only generated zones are replaced |
| In-memory self-check | A real `javac` compile of all generated back-end artifacts (not a regex lint) — nothing lands on disk unless it compiles |
| Independent class-path compile | Generated integration tests are compiled against your target project's classpath — missing dependencies fail at write time, not runtime |
| Four-state ledger | `gen_output` records every file as **created / merged / skipped / failed**, with byte count, MD5, and backup path |
| Rollback by batch | Any batch can be rolled back in one click, restoring exactly the state before that generation ran |

These seven links — preview → backup → merge → javac self-check → class-path compile → ledger → rollback — are **not present in the built-in generators of any popular scaffold framework** the author is aware of.
