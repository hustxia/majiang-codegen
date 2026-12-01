# Majiang · CodeGenerator (CodeGen) — Projectintroductie

**Live demo:** [hustxia.github.io/majiang-codegen](https://hustxia.github.io/majiang-codegen/) · **Source:** [github.com/hustxia/majiang-codegen](https://github.com/hustxia/majiang-codegen)

[![verify](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml) [![License: Apache-2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)


<details>
<summary>All languages / 全部语言（48）</summary>

> Talen: [简体中文](README_ZH.md) · [繁體中文](README_ZH_TW.md) · [English](README.md) · [日本語](README_JA.md) · [한국어](README_KO.md) · [Türkçe](README_TR.md) · [Русский](README_RU.md) · [Tiếng Việt](README_VI.md) · [ไทย](README_TH.md) · [Deutsch](README_DE.md) · [Español](README_ES.md) · [Français](README_FR.md) · [Українська](README_UK.md) · [Polski](README_PL.md) · [Português (Brasil)](README_PT_BR.md) · [Português](README_PT.md) · [العربية](README_AR.md) · [فارسی](README_FA.md) · [Bahasa Indonesia](README_ID.md) · [Italiano](README_IT.md) · [Ελληνικά](README_EL.md) · [മലയാളം](README_ML.md) · [Roman Urdu](README_UR_ROMA.md) · [اردو](README_UR.md) · [Română](README_RO.md) · [Български](README_BG.md) · [हिन्दी](README_HI.md) · [বাংলা](README_BN.md) · **Nederlands** · [Svenska](README_SV.md) · [Dansk](README_DA.md) · [Suomi](README_FI.md) · [Norsk](README_NO.md) · [Čeština](README_CS.md) · [Magyar](README_HU.md) · [Hrvatski](README_HR.md) · [Slovenčina](README_SK.md) · [Slovenščina](README_SL.md) · [Eesti](README_ET.md) · [עברית](README_HE.md) · [தமிழ்](README_TA.md) · [తెలుగు](README_TE.md) · [မြန်မာ](README_MY.md) · [ខ្មែរ](README_KM.md) · [Filipino](README_TL.md) · [Kiswahili](README_SW.md) · [Հայերեն](README_HY.md) · [ქართული](README_KA.md)

</details>


---

> Een multi-project codegenerator voor **Spring Boot + Vue**: vertrekkend vanuit database-tabelstructuren produceert het **compileerbare, uitvoerbare** businesscode voor front-end en back-end met menu's en rechtenbeheer, en verzorgt de volledige leveringscyclus van schrijven naar schijf, backup, grootboek (ledger) en rollback.

GitHub: https://github.com/hustxia/majiang-codegen

## 1. Wat is dit

CodeGen is een "tabelgestuurde" codefabriek. Breng je bedrijfstabellen binnen (via database-import of door een DDL te plakken), configureer velden en generatieschakelaars en klik op "Genereer" — dan produceert het de back-end Entity/Mapper/Service/Controller/DTO/VO, de front-end `api.js` en Vue-pagina's, menu's en routes, zelfs A4-afdrukpagina's en integratietest-skeletten, en schrijft alles veilig weg naar je doelproject.

Het "spuugt" niet alleen code uit, maar is een **leveringspijplijn met kwaliteitspoorten en rollback-mogelijkheid**:

```
Tabellenopname (DB-import / DDL)
   → Veld- en schakelaarconfiguratie (met AI-aanbevelingen)
      → Eénklik-generatie: zelftest → backup → naar schijf schrijven → compileren/valideren → menu registreren → routes herbouwen
         → Grootboekboeking → rollback-mogelijk
```

---

## 2. Wie zijn de gebruikers en hoe gebruiken zij het

| Gebruiker | Typisch verzoek | Pad dat het platform biedt |
| --- | --- | --- |
| Backend-ontwikkelaar | Heeft een set tabellen (of DDL) en wil snel CRUD opzetten | Tabellconfiguratiepagina: importeren → velden configureren → met één klik genereren |
| Full-stack / zelfstandig ontwikkelaar | Wil een compleet systeem vanaf nul opbouwen (incl. login, rechten, woordenboek) | Pijplijnpagina: bouw een systeem met één zin |
| Teamleider | Wil codeerstijl, coderingsnormen en directorystructuur uniformeren | Systeembeheer: één systeem = één uitvoerconfiguratie, in batch van kracht |
| Platformbeheerder | Wil sjablonen wijzigen zonder code aan te passen | Templatebeheer: online bewerken, na opslaan direct van kracht, met versierollback |

## 3. Welke problemen het oplost

| Pijnpunt | Wat CodeGen doet |
| --- | --- |
| Herhalende CRUD-hel — een hoop boilerplate voor elke tabel | Tabelgebonden schakelaars produceren met één klik een complete front- en back-end, inclusief CRUD, paginering, validatie, import/export |
| Front/back veld- en API-mismatches die eindeloze integratiefixes veroorzaken | Dezelfde tabelmetadata stuurt zowel back-end API's als front-end pagina's aan — nul semantische afwijking |
| Teamconventies moeilijk te uniformeren; iedereen schrijft in zijn eigen stijl | Templates zijn de conventie: 22 FreeMarker-templates centraal beheerd, online bewerkbaar met versierollback |
| Generatoren "overschrijven en verliezen" handgeschreven logica | Marker-block merge-mechanisme: handgeschreven code blijft behouden, alleen gegenereerde regio's worden vervangen |
| Gegenereerde code onbetrouwbaar tot compileertijd | In-memory compileer-zelftest (echte `javac`), structurele contractcontroles, diff-voorbeeld op schijf — niets komt op schijf terecht tenzij het compileert |
| Een nieuw systeem vanaf zero opzetten is tijdrovend | Pijplijn "een systeem met één zin bouwen": DB aanmaken → scaffold → genereren → verpakken → menu's registreren, volledig geautomatiseerd |

---

## 4. Capaciteitenoverzicht

- **Tabellenopname**: DDL-parsing, directe database-import, batch-opname-wizard, automatisch afgeleide kolomconfiguratie (controls / validatie / woordenboeken / relaties).
- **Tabellenvormen**: enkele tabel, boomtabel (tree API + boomgrid), master-detail (opslag in dezelfde transactie + detail-tabs), many-to-many koppeltabellen.
- **Gegenereerde artefacten**: Entity / Mapper / Service / Controller / DTO / VO + `api.js` + Vue-pagina's + A4-afdrukpagina's + integratietest-skeletten.
- **Bedrijfsverbeteringen**: relatie-dropdowns, woordenboekvertaling, datamaskering, uniciteitscontroles, formulierkoppeling, gegevensrechten, Excel import/export, goedkeuringsworkflow, betaling / bestand / mobiele capaciteitspakketten.
- **Kwaliteitspoorten**: in-memory compileer-zelftest (echte `javac`), structurele contractcontroles, rechtenconsistentiecontroles, diff-voorbeeld op schijf, echte validatie van front-end artefacten.
- **Veilige landing**: schrijven naar schijf + `.gen-backup` batchbackups, marker-block merge om handgeschreven code te behouden, `gen_output` vierstatengrootboek (gemaakt / samengevoegd / overgeslagen / mislukt), historische rollback.
- **Multi-systeemisolatie**: elk doelproject is een "systeemconfiguratie" (front/back paden, pakketnamen, gateway-prefix, dependency classpath, generatieschakelaar-standaardwaarden) — meerdere projecten parallel bediend.
- **AI-verbeteringen**: een systeem met één zin bouwen (AI-modellering), seed-data AI-verbetering, tabelgebonden AI-aanbevolen configuratie (diff-voorbeeld + aangevinkte toepassing).

---

## 5. Typische scenario's

| Scenario | Beschrijving |
| --- | --- |
| Boomtabel | Hiërarchische gegevens zoals productcategorieën — produceert automatisch tree API, boomgrid en bovenliggende selectie-dropdown |
| Enkele-tabel CRUD | Klanten, producten, enz. — FK-dropdowns + woordenboekvertaling + import/export out of the box |
| Master-detail | Verkooporders + orderregels — opslag in dezelfde transactie, detaillade met dubbele tabs (masterinfo / details) |
| Alleen-lezen / statistieken | Voorraadstromen, enz. — schrijfschakelaars uit, alleen query en export |
| Afdrukdocumenten | Vink de "afdruk" schakelaar aan om een A4-afdrukpagina en route te produceren, met kop + detailtabel |
| Eén-zin systeembouw | Beschrijf het bedrijfsdomein — AI maakt DB & tabellen + scaffold + volledige generatie + menuregistratie in één keer |

> Alle scenario's hebben uitvoerbare demo's (`demo_admin` project) met screenshots — zie `docs/典型场景操作指南-演示后台demo.md` (Chinees).

---

## 6. Kernworkflow

```
┌─────────────┐   ┌───────────────────┐   ┌──────────────────────────────────────────────────┐
│ Tabellenopname │ → │ Veld/schakelaarconf. │ → │ Eénklik genereer (zelftest→backup→schrijf→     │ → │ Grootboek · Rollback │
│              │   │                    │   │ compileer→menu→route)                              │   │                   │
└─────────────┘   └───────────────────┘   └──────────────────────────────────────────────────┘
  DB import/DDL     controls/validatie     Komt alleen op schijf na alle kwaliteitspoorten;
                    /woordenboeken         handgeschreven code blijft behouden
```

- **Diff-voorbeeld**: gegenereerde artefacten worden bestand-voor-bestand gediffed tegen de huidige schijfstatus; je bevestigt voordat iets wordt geschreven, om accidentele overschrijving te vermijden.
- **Generatiegrootboek**: elk bestand registreert zijn actie, byteaantal, MD5 en backuplocatie; een volledige batch kan worden teruggedraaid.

---

## 7. Een systeem met één zin bouwen (Pijplijn)

Een capaciteit gericht op "een backend vanaf zero opzetten". Nadat je het bedrijfsdomein beschrijft, vordert de pijplijn automatisch door 5 fasen:

| Fase | Betekenis |
| --- | --- |
| `CHECK` | Valideert doelprojectconfiguratie en dependency classpath |
| `WRITE` | Maakt database & tabellen, schrijft scaffold en gegenereerde artefacten |
| `COMPILE` | Backend `mvn package` / front-end build, in-memory compileer-zelftest |
| `MENU` | Produceert en registreert menurechten (dubbele uitlaat: artefact SQL / interne directe schrijf) |
| `ROUTE` | Herboudt front-end routefragmenten |

Elke fasefalen breekt onmiddellijk af met een leesbare fout voor eenvoudige lokalisering.

---

## 8. Systeemarchitectuur

Front-end en back-end gescheiden, twee repositories werken samen:

| Repository | Rol | Stack |
| --- | --- | --- |
| `codegen-server` | Backend: generatie-engine, templates, validatie, grootboek, pijplijn | Java 21 · Spring Boot 3.2.5 · MyBatis-Plus 3.5.5 · FreeMarker · JWT · MySQL 8 · springdoc-openapi |
| `codegen-web` | Frontend: console (tabelconfig / templates / grootboek / systeembeheer) | Vue 2.7 · Element UI (platform console only; generated projects use Vue 3 + Element Plus + Vite) · axios · Vue Router (history mode) |

Backend-lagen:

```
controller/    API-laag (Gen* generatieketen / Sys* systeembeheer / pijplijn)
service/impl/  Kernimplementaties (generatieketen, template-engine, merge, validatie, pijplijnexecutie)
util/          Template-engine, modelassemblage, marker-block merge, zelftest-compilatie
config/        Uitvoerconfig, zelftestconfig, template-zaaier
common/        Result / BaseEntity / uitzonderingen / audit
resources/gen-templates/   22 FreeMarker-templates (backend / frontend / shared / test groepen)
```

**Basciscapaciteiten die het doelproject moet leveren** (de generator produceert alleen bedrijfscode; een ontbrekende basis faalt stilzwijgend):

1. MyBatis-Plus paginering-plugin (`PaginationInnerInterceptor`)
2. Basisklassen zoals `Result` / `BaseEntity` / `PageQuery` (pakketprefix moet overeenkomen met `root-package`)
3. Frontend `utils/request.js` met `toPageData` (converteert `Page{records,total}` naar `{list,total}`)
4. Afhankelijkheden `springdoc-openapi-starter-webmvc-ui` (gegenereerde code gebruikt `@Operation`) en `poi-ooxml` (Excel)

---

## 9. Technisch overzicht

| Dimensie | Keuze |
| --- | --- |
| Backend-taal / framework | Java 21 / Spring Boot 3.2.5 |
| Persistentie | MyBatis-Plus 3.5.5 |
| Template-engine | FreeMarker (22 zaaitemplates, online bewerking + versierollback) |
| Beveiliging | JWT-authenticatie |
| Database | MySQL 8 |
| Frontend (generated projects) | Vue 3 + Element Plus + Vite |
| Frontend (platform console) | Vue 2.7 + Element UI |
| Lokale AI | qwen2.5-coder:7b (modellering / aanbevolen configuratie / seed-data verbetering) |
| API-docs | springdoc-openapi (Swagger UI) |

---

## 10. Snelle start

### 1. Maak de database aan (13 platformtabellen + standaardaccount admin/admin123)

```bash
mysql -uroot -p -e "CREATE DATABASE gen_platform DEFAULT CHARSET utf8mb4;"
mysql -uroot -p gen_platform < docs/sql/V1.0__init.sql
```

### 2. Configureer het doelproject

Kopieer de config-template en pas aan naar je lokale paden:

```bash
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
```

`application-local.yml` is uitgesloten door `.gitignore` en zal niet worden gecommit. Belangrijke instellingen:

```yaml
gen:
  output:
    backend-root: /pad/naar/je-doelproject      # schrijfbasis voor artefacten
    frontend-root: /pad/naar/je-doelproject
    frontend-path: demo-web                          # front-end subdirectory voor monorepo's
    backend-path: demo-server/src/main/java/com/demo
    package-name: com.demo
    root-package: com.demo                           # prefix voor basisklasse-imports in artefacten
  selfcheck:
    classpath: /pad/naar/je-doelproject/demo-lib/*
```

Exporteer de zelftest dependency-directory zo:

```bash
cd your-target/demo-server
mvn dependency:copy-dependencies -DoutputDirectory=../demo-lib
```

### 3. Start de backend

```bash
mvn package -DskipTests
java -jar target/codegen-server.jar
```

De dienst draait standaard op poort **8120**; API-docs op `/swagger-ui/index.html`.

### 4. Start de frontend

```bash
cd ../codegen-web
npm install
npm run serve
```

De frontend draait standaard op poort **9530**, proxyt `/dev-api` naar backend poort 8120. Standaardaccount `admin / admin123`.

### 5. Belangrijke configuratie-items

| Instelling | Beschrijving |
| --- | --- |
| `gen.output.*` | Artefact-schrijfpaden, pakketnamen, moduletoewijzing |
| `gen.selfcheck.classpath` | Dependency classpath voor in-memory compileer-zelftest, ondersteunt `dir/*` |
| `gen.menu.outlet` | `artifact` produceert alleen menu SQL & routefragmenten; `internal` schrijft ook de eigen `sys_menu` van het platform |

---

## 11. Documentatiekaart

| Document | Inhoud |
| --- | --- |
| `docs/代码生成器-操作手册.md` (Chinees) | Inzet, 5-minuten start, tabelconfig, batch-opname, templatebeheer, grootboek, API-catalogus, volledige pijplijn (met screenshots) |
| `docs/典型场景操作指南-演示后台demo.md` (Chinees) | 6 tabellen die 5 typische scenario's dekken, met uitvoerbare demo en echte screenshots |
| `docs/项目介绍.md` | Projectintroductiedocument, dezelfde bron als dit bestand |
| `docs/代码生成器-Vx.x-规划.md` | Versieplannen en functie-inventarissen van V3.1 → V7.3 |
| `codegen-web/README.md` | Frontend console snelle start verwijzing |

---

## 12. Versiegeschiedenis

| Versie | Thema / plandocument | Landingscommit |
| --- | --- | --- |
| V1.2 / V1.3 | Eénklik-generatie / batch / rollback; diff-voorbeeld & structuursynchronisatie | — (alleen in `src/api/gen.js` opmerkingen) |
| V2.0 | Dynamische routes (backend-afgeleverde menuboom) | — |
| V3.0 / V3.1 | Multi-systeem grootboek; multi-systeem lus + eerste geautomatiseerde tests | V3.1 (174 regels) |
| V4.2 | Traceerbare, terugdraaibare generatieresultaten (schijfgrootboek) | V4.2 (292 regels) |
| V4.3 | Template-regressie & kwaliteitsguardrails | V4.3 (200 regels) |
| V4.4 | Een-meester-veel-detail, cascade-schrijf volledigheid, template-rijen | V4.4 (154 regels) |
| V4.5 | A4-afdrukdocumenten (nul externe afhankelijkheden) | V4.5 (127 regels) |
| V5.0 | Eén-zin systeembouw: pijplijn + AI-modellering + scaffoldbasis | — |
| V5.1 | DDL-auditkolommen automatische aanvulling | V5.1 (100 regels) |
| V5.2 | Pijplijn seed-data initialisatiestap | V5.2 (107 regels), 84ec8dd |
| V5.5 | Multi-module project generatie afsluiting | af73dd3 |
| V6.0 | Microservice-infrastructuur (Nacos / Gateway / Feign, derde modus "micro") | V6.0 (111 regels), 1deecbd |
| V6.1 | Activiti workflow dubbele motor | V6.1 (100 regels), 02b671e |
| V6.2 | Artefactleveringsvlak (CLI / deploy-artefacten / configuratiebeveiliging) | V6.2 (114 regels), 02b671e |
| V6.3 | Betaling capaciteitspakket (WeChat / Alipay + Mock) | V6.3 (104 regels), 1c4ee6a, 22eede5 |
| V6.4 | Rechten & beveiligingsbasis (tokenpersistentie / BCrypt / API-rechten / loginbescherming) | V6.4 (107 regels), 007a202 |
| V6.5 | Mobiel uni-app (H5 + WeChat Mini Program) | V6.5 (105 regels), 779ac41 |
| V6.6 | Bestand capaciteitspakket | 98f3c09 |
| V6.7 | Artefacttest fabrieksacceptatie (test_enabled tri-state + H2-skeleton) | V6.7 (134 regels), 4e7d318 |
| V6.8 | Artefactonderhoudbaarheid (dryRun / beschermde skip / merkparameterisatie) | V6.8 (141 regels), be6f858 |
| V6.9 | Platformdocumentatiecentrum (backendbasis, frontend afgerond in dezelfde batch) | — |
| V6.10 | Platformobserveerbaarheid: Actuator + in-memory metrisch venster + ingebed monitorpagina | — |
| V7.0 | AI pagina & menu-aanbevelingen (preview / apply) | V7.0 (94 regels), 45f2670 |
| V7.1 | Seed-data AI-verbetering (AI bezit semantiek, regels bezitten structuur) | V7.1 (42 regels), 5ca6e72 |
| V7.2 | SQL-leverbare objecten geschreven naar `db/` na succesvolle pijplijn | eebff88 |
| **V7.3** | **Leveringbetrouwbaarheid: zelftest gecompileerde artefacttests / uniforme SQL-leveringsuitlaat / tabelgebonden AI-aanbevelingen** | **V7.3 (138 regels)** |
| **V7.4** | Herhaalbare levering: deployeerbaar vanuit een lege database, elke commit gegarandeerd uitvoerbaar | c306e29 |
| **V7.5** | Projecttaalconfiguratie: lijst van 206 talen / standaardtaal / ingeschakelde talen, injectie van lang & dir in gegenereerde code | 7a9afa0 + abac56d |
| **V8.0** | Volledige pagina-i18n: framework van 206 talen (8 professioneel vertaald), tweespoors i18n met OFF zero-diff contract | 9e5dd57 → 7d57aea |
| **V8.1** | Kwaliteitsverharding: offline contract-harness (9 modi, OFF zero-diff) + i18n-core unittests + CI-poort + eerlijke README-splitsing (framework 206 / vertaald 8) + check-locale-keys.mjs | 93a12d5 + e49330b |
| **V9.0** | Gegenereerde artefacten gemoderniseerd naar Vue 3 + Element Plus + Vite; runtime geverifieerd (40/40 asserts, geslaagde vite build, 14 screenshots incl. ar-SA RTL); 3 runtimefouten gevonden & opgelost | 93a12d5 + e49330b  |
| **V9.1** | **Onderhoudbaarheidsrefactoring · `GenScaffoldServiceImpl` 5,072 → 931 lines / 8 Writers; generated output byte-identical (new vs old jar: 119 + 62 files, `diff -r` empty); 312/312 tests; offline i18n contract 9/9** | 654b8e0 → b0d081e  |
| **V9.2** | **Testcentrum & verificatiehub · Test Center (7 tables: env/suite/case/dataset/run/result/schedule) + Verification Center (tc_run/tc_case_result/tc_artifact, 9 suites S1-S9, single-run 409 lock, `codegen.testcenter/v1`); 373/373 tests; 206/206 locales; output byte-identical** | V9.2 release, **huidige versie** |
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
| **V9.18** | **Generatiekwaliteit en onderhoudbaarheid: impactpreview voor templates en child_save_mode (0 = volledige vervanging, 1 = driewegsamenvoeging; mode 0 byte-identiek), met S8-screenshots en S9-mapdiff in het verificatiecentrum en de CI-gate.** | a5f5b10 |
| **V9.19** | **Modelleren op schaal: gebatchte DDL bij confirm (standaard 50, 7 unit tests), i18n-dekking van 12 talen × 60 sleutels op 100% (vier nieuwe vertalingen) en een templatemarkt-prototype met externe map en ZIP/JSON-import en -export.** | 0863a1f |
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

> **V6.10 Platformobserveerbaarheid**: integreert Actuator + Micrometer, bemonstert elke 5 seconden naar een in-memory ringbuffer (30-minuten venster), plus een nieuwe ingebedde "Systeemmonitor" pagina — backend `/monitor/*` aggregatie API's + frontend ECharts panelen. Alleen `health/info/metrics` endpoints zijn whitelisted; `/actuator/health` is token-vrij terwijl `metrics` enz. auth vereisen; `env/beans/heapdump/threaddump/loggers` worden nooit blootgesteld. Het bemonsteringsvenster is alleen per proces, verloren bij herstart, en niet gedeeld over instanties. Zie `docs/可观测性说明.md` (Chinees) voor details.

## 13. Projectstatus

- De huidige geplande versielijn heeft **V9.8** bereikt (capaciteiten blijven itereren: AI-modellering, seed-data verbetering, capaciteitspakket-systeem, enz.).
- Een begeleidend demo-project `demo_admin` (backend 8140 / frontend 9040) dekt boom / CRUD / master-detail / alleen-lezen / afdruk scenario's en draait standalone voor verificatie.
- Beide repositories worden gehost op Gitee: `https://gitee.com/hustxiayuhong/CodeGen.git`

---

## 14. Auteur & Ondersteuning

- **Auteur**: een Chinese programmeur (onafhankelijke ontwikkelaar)
- **E-mail**: `hustxiayuhong@126.com`
- **Technische ondersteuning**: schrijf je e-mail **in het Chinees**, inclusief probleemomschrijving, runtime-omgeving (JDK / MySQL / versie) en reproduciestappen

> Ik lees en beantwoord elke e-mail. Bugrapporten, functieverzoeken en samenwerkingsvragen zijn alle welkom.

---

## 15. Vergelijking met vergelijkbare tools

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
