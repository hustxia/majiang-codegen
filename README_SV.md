# Majiang · Kodgenerator (CodeGen) — Projektintroduktion

**Live demo:** [hustxia.github.io/majiang-codegen](https://hustxia.github.io/majiang-codegen/) · **Source:** [github.com/hustxia/majiang-codegen](https://github.com/hustxia/majiang-codegen)

[![verify](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml) [![License: Apache-2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)


<details>
<summary>All languages / 全部语言（48）</summary>

> Språk: [简体中文](README_ZH.md) · [繁體中文](README_ZH_TW.md) · [English](README.md) · [日本語](README_JA.md) · [한국어](README_KO.md) · [Türkçe](README_TR.md) · [Русский](README_RU.md) · [Tiếng Việt](README_VI.md) · [ไทย](README_TH.md) · [Deutsch](README_DE.md) · [Español](README_ES.md) · [Français](README_FR.md) · [Українська](README_UK.md) · [Polski](README_PL.md) · [Português (Brasil)](README_PT_BR.md) · [Português](README_PT.md) · [العربية](README_AR.md) · [فارسی](README_FA.md) · [Bahasa Indonesia](README_ID.md) · [Italiano](README_IT.md) · [Ελληνικά](README_EL.md) · [മലയാളം](README_ML.md) · [Roman Urdu](README_UR_ROMA.md) · [اردو](README_UR.md) · [Română](README_RO.md) · [Български](README_BG.md) · [हिन्दी](README_HI.md) · [বাংলা](README_BN.md) · [Nederlands](README_NL.md) · **Svenska** · [Dansk](README_DA.md) · [Suomi](README_FI.md) · [Norsk](README_NO.md) · [Čeština](README_CS.md) · [Magyar](README_HU.md) · [Hrvatski](README_HR.md) · [Slovenčina](README_SK.md) · [Slovenščina](README_SL.md) · [Eesti](README_ET.md) · [עברית](README_HE.md) · [தமிழ்](README_TA.md) · [తెలుగు](README_TE.md) · [မြန်မာ](README_MY.md) · [ខ្មែរ](README_KM.md) · [Filipino](README_TL.md) · [Kiswahili](README_SW.md) · [Հայերեն](README_HY.md) · [ქართული](README_KA.md)

</details>


---

> En projektövergripande kodgenerator för **Spring Boot + Vue**: med utgångspunkt i databastabellstrukturer producerar den **kompilerbar, körbar** affärskod för front- och back-end med menyer och behörigheter, och hanterar den fullständiga leveranscykeln: skrivning till disk, backup, reskontra (ledger) och återställning.

GitHub: https://github.com/hustxia/majiang-codegen

## 1. Vad är detta

CodeGen är en "tabellstyrd" kodfabrik. Ta med dina affärstabeller (via databasimport eller genom att klistra in en DDL), konfigurera fält och generationsomkopplare och klicka på "Generera" — då producerar den backend Entity/Mapper/Service/Controller/DTO/VO, frontendens `api.js` och Vue-sidor, menyer och rutter, till och med A4-utskriftssidor och integrationstestskelett, och skriver allt säkert till ditt målprojekt.

Det är inte bara "kod som spottas ut" — det är en **leveranspipeline med kvalitetsportar och återställningsförmåga**:

```
Tabellinmatning (DB-import / DDL)
   → Fält- och omkopplarkonfiguration (med AI-rekommendationer)
      → Engångsklickgenerering: självkontroll → backup → skriv till disk → kompilera/validera → registrera meny → bygg om rutter
         → Reskontrabokning → återställningsbar
```

---

## 2. Vilka är användarna och hur använder de det

| Användare | Typiskt behov | Vägen plattformen erbjuder |
| --- | --- | --- |
| Back-end-utvecklare | Har en uppsättning tabeller (eller DDL) och vill snabbt sätta upp CRUD | Tabellkonfigurationssida: importera → konfigurera fält → generera med ett klick |
| Full-stack / fristående utvecklare | Vill bygga ett komplett system från grunden (inkl. inloggning, behörigheter, ordbok) | Pipelinsida: bygg ett system med en mening |
| Teamledare | Vill enhetliga kodstil, kodstandarder och katalogstruktur | Systemhantering: ett system = en utdatakonfiguration, gäller i batch |
| Plattformsadministratör | Vill ändra mallar utan att ändra kod | Mallhantering: redigera online, träder i kraft direkt vid sparning, med versionsåterställning |

## 3. Vilka problem den löser

| Smärtpunkt | Vad CodeGen gör |
| --- | --- |
| Upprepad CRUD-helvete — en hög med boilerplate för varje tabell | Tabellberoende omkopplare producerar komplett front- och back-end med ett klick, inklusive CRUD, paginering, validering, import/export |
| Fält- och API-mellanrum mellan front och back som orsakar oändliga integrationsfixar | Samma tabellmetadata driver både backend-API:er och frontend-sidor — noll semantisk avvikelse |
| Teamkonventioner svåra att enas om; alla skriver i sin egen stil | Mallar är konventionen: 22 FreeMarker-mallar centralt hanterade, redigerbara online med versionsåterställning |
| Generatorer "skriver över och förlorar" handskriven logik | Marker-block sammanslagningsmekanism: handskriven kod bevaras, endast genererade regioner ersätts |
| Genererad kod otillförlitlig förrän kompilering | Självkontroll med kompilering i minnet (äkta `javac`), strukturella kontraktskontroller, diff-förhandsvisning på disk — inget hamnar på disk om det inte kompilerar |
| Att bygga ett nytt system från grunden är tidskrävande | Pipeline "bygg ett system med en mening": skapa DB → ställning → generera → paketera → registrera menyer, helt automatiserat |

---

## 4. Kapacitetsöversikt

- **Tabellinmatning**: DDL-parsning, direkt databasimport, satsvis inmatningsguide, automatiskt härledd kolumnkonfiguration (kontroller / validering / ordböcker / relationer).
- **Tabellformer**: enkel tabell, träd-tabell (tree API + trädrutnät), master-detail (lagras i samma transaktion + detaljflikar), många-till-många kopplingstabeller.
- **Genererade artefakter**: Entity / Mapper / Service / Controller / DTO / VO + `api.js` + Vue-sidor + A4-utskriftssidor + integrationstestskelett.
- **Affärsförbättringar**: relationsrullgardiner, ordboksöversättning, datamaskering, unikhetskontroller, formulärkoppling, databehörighet, Excel import/export, godkännandeflöde, betalnings- / fil- / mobilitetskapacitetspaket.
- **Kvalitetsportar**: självkontroll med kompilering i minnet (äkta `javac`), strukturella kontraktskontroller, behörighetskonsistenskontroller, diff-förhandsvisning på disk, verklig validering av frontend-artefakter.
- **Säker landning**: skrivning till disk + `.gen-backup` satsvisa backuper, marker-block sammanslagning för att bevara handskriven kod, `gen_output` fyrtillståndsreskontra (skapad / sammanslagen / överhoppad / misslyckad), historisk återställning.
- **Flera system isolerade**: varje målprojekt är en "systemkonfiguration" (front/back sökvägar, paketnamn, gateway-prefix, beroende-classpath, generationsomkopplarstandardvärden) — flera projekt hanteras parallellt.
- **AI-förbättringar**: bygg ett system med en mening (AI-modellering), frödata AI-förbättring, tabellberoende AI-rekommenderad konfiguration (diff-förhandsvisning + markerad tillämpning).

---

## 5. Typiska scenarier

| Scenario | Beskrivning |
| --- | --- |
| Träd-tabell | Hierarkisk data som produktkategorier — producerar automatiskt tree API, trädrutnät och överordnad vald rullgardin |
| Enkel tabell CRUD | Kunder, produkter, etc. — FK-rullgardiner + ordboksöversättning + import/export direkt ur lådan |
| Master-detail | Försäljningsorder + orderrader — lagras i samma transaktion, detaljlåda med dubbla flikar (masterinfo / detaljer) |
| Skrivskyddad / statistik | Lagerflöden, etc. — skrivomkopplare av, endast fråga och export |
| Utskriftsdokument | Kryssa i "utskrift"-omkopplaren för att producera en A4-utskriftssida och rutt, med rubrik + detaljtabell |
| En-meningars systembyggnad | Beskriv affärsdomen — AI skapar DB & tabeller + ställning + fullständig generering + menyregistrering i ett svep |

> Alla scenarier har körbara demo:r (`demo_admin`-projekt) med skärmdumpar — se `docs/典型场景操作指南-演示后台demo.md` (kinesiska).

---

## 6. Grundläggande arbetsflöde

```
┌─────────────┐   ┌───────────────────┐   ┌──────────────────────────────────────────────────┐
│ Tabellinmatning │ → │ Fält/omkopplarkonf. │ → │ Engångsklick generera (självkontroll→backup→skriv→     │ → │ Reskontra · Återställning │
│              │   │                    │   │ kompilera→meny→rutt)                              │   │                   │
└─────────────┘   └───────────────────┘   └──────────────────────────────────────────────────┘
  DB import/DDL     kontroller/validering     Hamnar på disk först efter alla kvalitetsportar;
                    /ordböcker                handskriven kod bevaras
```

- **Diff-förhandsvisning**: genererade artefakter diffas fil för fil mot nuvarande diskstatus; du bekräftar innan något skrivs, för att undvika oavsiktliga överskrivningar.
- **Generationsreskontra**: varje fil registrerar sin åtgärd, byteantal, MD5 och backuplokalisering; en hel sats kan återställas.

---

## 7. Bygg ett system med en mening (Pipeline)

En högnivåkapacitet inriktad på "att bygga en backend från grunden". Efter att du beskrivit affärsdomen avancerar pipelinen automatiskt genom 5 faser:

| Fas | Betydelse |
| --- | --- |
| `CHECK` | Validerar målprojektkonfiguration och beroende-classpath |
| `WRITE` | Skapar databas & tabeller, skriver ställning och genererade artefakter |
| `COMPILE` | Backend `mvn package` / frontend byggnad, självkontroll med kompilering i minnet |
| `MENU` | Producerar och registrerar menybehörigheter (dubbla uttag: artefakt SQL / intern direkt skrivning) |
| `ROUTE` | Bygger om frontend-ruttfragment |

Varje fasfel avbryter omedelbart med ett läsbart fel för enkel lokalisering.

---

## 8. Systemarkitektur

Front- och back-end separerade, två repositorier som arbetar tillsammans:

| Repositorium | Roll | Teknikstack |
| --- | --- | --- |
| `codegen-server` | Backend: generationsmotor, mallar, validering, reskontra, pipeline | Java 21 · Spring Boot 3.2.5 · MyBatis-Plus 3.5.5 · FreeMarker · JWT · MySQL 8 · springdoc-openapi |
| `codegen-web` | Frontend: konsol (tabellkonfig / mallar / reskontra / systemhantering) | Vue 2.7 · Element UI (platform console only; generated projects use Vue 3 + Element Plus + Vite) · axios · Vue Router (history mode) |

Backend-lager:

```
controller/    API-lager (Gen* generationskedja / Sys* systemhantering / pipeline)
service/impl/  Kärnimplementeringar (generationskedja, mallmotor, sammanslagning, validering, pipelineutförande)
util/          Mallmotor, modellmontering, marker-block sammanslagning, självkontrollkompilering
config/        Utdatakonfig, självkontrollkonfig, mallsåmaskin
common/        Result / BaseEntity / undantag / revision
resources/gen-templates/   22 FreeMarker-mallar (backend / frontend / shared / test grupper)
```

**Grundläggande kapaciteter som målprojektet måste tillhandahålla** (generatorn producerar endast affärskod; saknad grund fallerar tyst):

1. MyBatis-Plus pagineringsplugin (`PaginationInnerInterceptor`)
2. Grundklasser som `Result` / `BaseEntity` / `PageQuery` (paketprefix måste matcha `root-package`)
3. Frontend `utils/request.js` med `toPageData` (konverterar `Page{records,total}` till `{list,total}`)
4. Beroenden `springdoc-openapi-starter-webmvc-ui` (genererad kod använder `@Operation`) och `poi-ooxml` (Excel)

---

## 9. Teknikstack i översikt

| Dimension | Val |
| --- | --- |
| Backend-språk / ramverk | Java 21 / Spring Boot 3.2.5 |
| Beständighet | MyBatis-Plus 3.5.5 |
| Mallmotor | FreeMarker (22 frömallar, online-redigering + versionsåterställning) |
| Säkerhet | JWT-autentisering |
| Databas | MySQL 8 |
| Frontend (generated projects) | Vue 3 + Element Plus + Vite |
| Frontend (platform console) | Vue 2.7 + Element UI |
| Lokal AI | qwen2.5-coder:7b (modellering / rekommenderad konfig / frödataförbättring) |
| API-dokumentation | springdoc-openapi (Swagger UI) |

---

## 10. Snabbstart

### 1. Skapa databasen (13 plattformstabeller + standardkonto admin/admin123)

```bash
mysql -uroot -p -e "CREATE DATABASE gen_platform DEFAULT CHARSET utf8mb4;"
mysql -uroot -p gen_platform < docs/sql/V1.0__init.sql
```

### 2. Konfigurera målprojektet

Kopiera config-mallen och justera efter dina lokala sökvägar:

```bash
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
```

`application-local.yml` är exkluderad av `.gitignore` och kommer inte att committas. Huvudinställningar:

```yaml
gen:
  output:
    backend-root: /sökväg/till/ditt-målprojekt      # skrivbas för artefakter
    frontend-root: /sökväg/till/ditt-målprojekt
    frontend-path: demo-web                          # frontend-undermapp för monorepor
    backend-path: demo-server/src/main/java/com/demo
    package-name: com.demo
    root-package: com.demo                           # prefix för grundklassimporter i artefakter
  selfcheck:
    classpath: /sökväg/till/ditt-målprojekt/demo-lib/*
```

Exportera självkontrollberoende-mappen så här:

```bash
cd your-target/demo-server
mvn dependency:copy-dependencies -DoutputDirectory=../demo-lib
```

### 3. Starta backend

```bash
mvn package -DskipTests
java -jar target/codegen-server.jar
```

Tjänsten körs som standard på port **8120**; API-dokumentation på `/swagger-ui/index.html`.

### 4. Starta frontend

```bash
cd ../codegen-web
npm install
npm run serve
```

Frontenden körs som standard på port **9530**, proxyrar `/dev-api` till backend-port 8120. Standardkonto `admin / admin123`.

### 5. Viktiga konfigurationsobjekt

| Inställning | Beskrivning |
| --- | --- |
| `gen.output.*` | Artefakt-sökvägar, paketnamn, mappning av moduler |
| `gen.selfcheck.classpath` | Beroende-classpath för självkontroll med kompilering i minnet, stöder `dir/*` |
| `gen.menu.outlet` | `artifact` producerar endast meny SQL & ruttfragment; `internal` skriver även plattformens egen `sys_menu` |

---

## 11. Dokumentationskarta

| Dokument | Innehåll |
| --- | --- |
| `docs/代码生成器-操作手册.md` (kinesiska) | Distribution, 5-minutersstart, tabellkonfig, satsvis inmatning, mallhantering, reskontra, API-katalog, fullständig pipeline (med skärmdumpar) |
| `docs/典型场景操作指南-演示后台demo.md` (kinesiska) | 6 tabeller som täcker 5 typiska scenarier, med körbar demo och verkliga skärmdumpar |
| `docs/项目介绍.md` | Projektintroduktionsdokument, samma källa som denna fil |
| `docs/代码生成器-Vx.x-规划.md` | Versionsplaner och funktionsinventarier från V3.1 → V7.3 |
| `codegen-web/README.md` | Frontend-konsol snabbstartreferens |

---

## 12. Versionshistorik

| Version | Tema / plandokument | Landningscommit |
| --- | --- | --- |
| V1.2 / V1.3 | Engångsklickgenerering / satsvis / återställning; diff-förhandsvisning & struktur同步 | — (endast i `src/api/gen.js` kommentarer) |
| V2.0 | Dynamiska rutter (backend-levererad menyträd) | — |
| V3.0 / V3.1 | Flera systems reskontra; flera system loop + första automatiserade tester | V3.1 (174 rader) |
| V4.2 | Spårbara, återställningsbara genereringsresultat (skivreskontra) | V4.2 (292 rader) |
| V4.3 | Mallregression & kvalitetsguider | V4.3 (200 rader) |
| V4.4 | En-och-många, kaskadskriv fullständighet, mallfiler | V4.4 (154 rader) |
| V4.5 | A4-utskriftsdokument (noll tredjepartsberoenden) | V4.5 (127 rader) |
| V5.0 | En-meningars systembyggnad: pipeline + AI-modellering + ställningsgrund | — |
| V5.1 | DDL revisionskolumn automatisk komplettering | V5.1 (100 rader) |
| V5.2 | Pipeline frödatainitialiseringssteg | V5.2 (107 rader), 84ec8dd |
| V5.5 | Fler-modulsprojekt generering avslutning | af73dd3 |
| V6.0 | Mikrotjänsteinfrastruktur (Nacos / Gateway / Feign, tredje läget "micro") | V6.0 (111 rader), 1deecbd |
| V6.1 | Activiti arbetsflöde dubbelmotor | V6.1 (100 rader), 02b671e |
| V6.2 | Artefaktleveransyta (CLI / deploy-artefakter / konfigurationssäkerhet) | V6.2 (114 rader), 02b671e |
| V6.3 | Betalningskapacitetspaket (WeChat / Alipay + Mock) | V6.3 (104 rader), 1c4ee6a, 22eede5 |
| V6.4 | Behörigheter & säkerhetsgrund (tokenpersistens / BCrypt / API-behörigheter / inloggningsskydd) | V6.4 (107 rader), 007a202 |
| V6.5 | Mobil uni-app (H5 + WeChat Mini Program) | V6.5 (105 rader), 779ac41 |
| V6.6 | Filkapacitetspaket | 98f3c09 |
| V6.7 | Artefakttest fabriksgodkännande (test_enabled treläge + H2-skelett) | V6.7 (134 rader), 4e7d318 |
| V6.8 | Artefaktunderhållbarhet (dryRun / skyddad skip / varumärkesparameterisering) | V6.8 (141 rader), be6f858 |
| V6.9 | Plattformsdokumentationscentrum (backendgrund, frontend avslutad i samma sats) | — |
| V6.10 | Plattformsobserverbarhet: Actuator + in-memory metriskt fönster + inbäddad monitorsida | — |
| V7.0 | AI sid- & menyrekommendationer (preview / apply) | V7.0 (94 rader), 45f2670 |
| V7.1 | Frödata AI-förbättring (AI äger semantik, regler äger struktur) | V7.1 (42 rader), 5ca6e72 |
| V7.2 | SQL-leverbara objekt skrivna till `db/` efter lyckad pipeline | eebff88 |
| **V7.3** | **Leveranspålitlighet: självkontroll kompilerade artefakttester / enhetlig SQL-leveransuttag / tabellberoende AI-rekommendationer** | **V7.3 (138 rader)** |
| **V7.4** | Återställningsbar leverans: deployerbar från en tom databas, varje commit garanterad körbar | c306e29 |
| **V7.5** | Projektspråkskonfiguration: lista över 206 språk / standardspråk / aktiverade språk, injicering av lang och dir i genererad kod | 7a9afa0 + abac56d |
| **V8.0** | Helsides-i18n: ramverk med 206 språk (8 professionellt översatta), tvåspårig i18n med OFF zero-diff-kontrakt | 9e5dd57 → 7d57aea |
| **V8.1** | Kvalitetshärdning: offline kontrakts-harness (9 lägen, OFF zero-diff) + i18n-core enhetstester + CI-grind + ärlig README-fördelning (ramverk 206 / översatta 8) + check-locale-keys.mjs | 93a12d5 + e49330b |
| **V9.0** | Genererade artefakter moderniserade till Vue 3 + Element Plus + Vite; verifierade i drift (40/40 asserteringar, lyckad vite build, 14 skärmbilder inkl. ar-SA RTL); 3 runtime-fel åtgärdade | 93a12d5 + e49330b  |
| **V9.1** | **Underhållsrefaktorering · `GenScaffoldServiceImpl` 5,072 → 931 lines / 8 Writers; generated output byte-identical (new vs old jar: 119 + 62 files, `diff -r` empty); 312/312 tests; offline i18n contract 9/9** | 654b8e0 → b0d081e  |
| **V9.2** | **Testcenter & verifieringshubb · Test Center (7 tables: env/suite/case/dataset/run/result/schedule) + Verification Center (tc_run/tc_case_result/tc_artifact, 9 suites S1-S9, single-run 409 lock, `codegen.testcenter/v1`); 373/373 tests; 206/206 locales; output byte-identical** | V9.2 release, **aktuell version** |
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
| **V9.18** | **Genereringskvalitet och underhållbarhet: mallpåverkansförhandsvisning och child_save_mode (0 = full ersättning, 1 = trevägssammanslagning; mode 0 byte-identisk), med S8-skärmbilder och S9-katalogdiff i verifieringscentret och CI-gaten.** | a5f5b10 |
| **V9.19** | **Modellering i skala: batchad DDL vid confirm (standard 50, 7 enhetstester), i18n-täckning 12 språk × 60 nycklar till 100 % (fyra nya översättningar) och en mallmarknadsprototyp med extern katalog samt ZIP/JSON-import och -export.** | 0863a1f |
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

> **V6.10 Plattformsobserverbarhet**: integrerar Actuator + Micrometer, provtar var 5:e sekund till en in-memory ringbuffert (30-minutersfönster), plus en ny inbäddad "Systemmonitor"-sida — backend `/monitor/*` aggregerings-API:er + frontend ECharts paneler. Endast `health/info/metrics` endpoints är vitlistade; `/actuator/health` är tokenfri medan `metrics` etc. kräver auth; `env/beans/heapdump/threaddump/loggers` exponeras aldrig. Provtagningsfönstret är endast per process, förloras vid omstart, och delas inte mellan instanser. Se `docs/可观测性说明.md` (kinesiska) för detaljer.

## 13. Projektstatus

- Den nuvarande planerade versionslinjen har nått **V9.8** (kapaciteter fortsätter iterera: AI-modellering, frödataförbättring, kapacitetspaketsystem, etc.).
- Ett medföljande demo-projekt `demo_admin` (backend 8140 / frontend 9040) täcker träd / CRUD / master-detail / skrivskyddad / utskriftsscenarier och kör fristående för verifiering.
- Båda repositorierna hostas på Gitee: `https://gitee.com/hustxiayuhong/CodeGen.git`

---

## 14. Författare & Support

- **Författare**: en kinesisk programmerare (oberoende utvecklare)
- **E-post**: `hustxiayuhong@126.com`
- **Teknisk support**: skriv din e-post **på kinesiska**, inklusive problembeskrivning, körmiljö (JDK / MySQL / version) och reproduktionssteg

> Jag läser och svarar på varje e-post. Felrapporter, funktionsförfrågningar och samarbetsförfrågningar är alla välkomna.

---

## 15. Jämförelse med liknande verktyg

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
