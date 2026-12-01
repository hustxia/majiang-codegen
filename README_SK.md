# Majiang · Generátor kódu (CodeGen) — Predstavenie projektu

**Live demo:** [hustxia.github.io/majiang-codegen](https://hustxia.github.io/majiang-codegen/) · **Source:** [github.com/hustxia/majiang-codegen](https://github.com/hustxia/majiang-codegen)

[![verify](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml) [![License: Apache-2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)


<details>
<summary>All languages / 全部语言（48）</summary>

> Jazyky: [简体中文](README_ZH.md) · [繁體中文](README_ZH_TW.md) · [English](README.md) · [日本語](README_JA.md) · [한국어](README_KO.md) · [Türkçe](README_TR.md) · [Русский](README_RU.md) · [Tiếng Việt](README_VI.md) · [ไทย](README_TH.md) · [Deutsch](README_DE.md) · [Español](README_ES.md) · [Français](README_FR.md) · [Українська](README_UK.md) · [Polski](README_PL.md) · [Português (Brasil)](README_PT_BR.md) · [Português](README_PT.md) · [العربية](README_AR.md) · [فارسی](README_FA.md) · [Bahasa Indonesia](README_ID.md) · [Italiano](README_IT.md) · [Ελληνικά](README_EL.md) · [മലയാളം](README_ML.md) · [Roman Urdu](README_UR_ROMA.md) · [اردو](README_UR.md) · [Română](README_RO.md) · [Български](README_BG.md) · [हिन्दी](README_HI.md) · [বাংলা](README_BN.md) · [Nederlands](README_NL.md) · [Svenska](README_SV.md) · [Dansk](README_DA.md) · [Suomi](README_FI.md) · [Norsk](README_NO.md) · [Čeština](README_CS.md) · [Magyar](README_HU.md) · [Hrvatski](README_HR.md) · **Slovenčina** · [Slovenščina](README_SL.md) · [Eesti](README_ET.md) · [עברית](README_HE.md) · [தமிழ்](README_TA.md) · [తెలుగు](README_TE.md) · [မြန်မာ](README_MY.md) · [ខ្មែរ](README_KM.md) · [Filipino](README_TL.md) · [Kiswahili](README_SW.md) · [Հայերեն](README_HY.md) · [ქართული](README_KA.md)

</details>


---

> Viacprojektový generátor kódu pre **Spring Boot + Vue**: vychádzajúc zo štruktúr databázových tabuliek produkuje **kompilovateľný, spustiteľný** business kód pre front-end a back-end s menu a oprávneniami a zaoberá sa celým doručovacím cyklom zápisom na disk, zálohováním, účtovníctvom (ledger) a vrátením.

GitHub: https://github.com/hustxia/majiang-codegen

## 1. Čo to je

CodeGen je "tabulkami riadená" kódová továreň. Priveďte svoje obchodné tabulky (importom z databázy alebo vložením DDL), nakonfigurujte polia a prepínače generovania a kliknite na "Generovať" — potom vygeneruje backendové Entity/Mapper/Service/Controller/DTO/VO, frontendové `api.js` a Vue stránky, menu a routy, dokonca aj A4 tlačové stránky a skelet integračných testov a bezpečne ich zapíše do vášho cieľového projektu.

Nie je to len "vypúšťanie kódu" — ale je to **doručovací pipeline s kontrolami kvality a schopnosťou vrátenia**:

```
Prijem tabuliek (DB import / DDL)
   → Konfigurácia polí a prepínačov (s AI odporúčaniami)
      → Generovanie jedným kliknutím: autokontrola → záloha → zápis na disk → kompilácia/validácia → registrácia menu → prebudovanie rout
         → Účtovníctvo → vratné
```

---

## 2. Kto sú používatelia a ako ich používajú

| Používateľ | Typická potreba | Cesta, ktorú platforma ponúka |
| --- | --- | --- |
| Back-end vývojár | Má skupinu tabuliek (alebo DDL) a chce rýchlo rozbehnúť CRUD | Stránka konfigurácie tabuliek: import → konfigurácia polí → generovanie jedným kliknutím |
| Full-stack / nezávislý vývojár | Chce od nuly postaviť kompletný systém (vrátane prihlásenia, oprávnení, slovníka) | Stránka Pipeline: postavte systém jednou vetou |
| Vedúci tímu | Chce zjednotiť kódový štýl, konvencie kódu a adresárovú štruktúru | Správa systému: jeden systém = jedna výstupná konfigurácia, platí dávkovo |
| Správca platformy | Chce meniť šablóny bez zmeny kódu | Správa šablón: online úprava, uloženie okamžite platí, podporuje vrátenie verzií |



## 3. Aké problémy rieši

| Bolestivý bod | Čo robí CodeGen |
| --- | --- |
| Opakované CRUD peklo — kopa boilerplate pre každú tabulku | Prepínače na úrovni tabulky produkujú kompletný front-end a back-end jedným kliknutím, vrátane CRUD, stránkovania, validácie, importu/exportu |
| Nezhody polí a API medzi front-endom a back-endom spôsobujú nekonečné integračné opravy | Rovnaká metadata tabuliek riadi backendové API aj frontendové stránky — nulová sémantická odchýlka |
| Tímové konvencie ťažko zjednotiteľné; každý píše svojím štýlom | Šablóny sú konvenciou: 22 FreeMarker šablón centrálne spravovaných, editovateľných online s vrátením verzií |
| Generátory "prepíšu a stratia" ručne písanú logiku | Mechanizmus spájania blokov markerov: ručne písaný kód sa zachová, len generované oblasti sa nahradia |
| Generovaný kód nedôveryhodný až do doby kompilácie | Autokontrola kompiláciou v pamäti (skutočný `javac`), kontroly štrukturálnych zmlúv, náhľad diffov na disk — nič sa neuloží na disk, pokiaľ to nekompiluje |
| Zostavovanie nového systému od nuly je časovo náročné | Pipeline "zostav systém jednou vetou": vytvor DB → kostra → generuj → zabal → registruj menu, plne automatizované |

---

## 4. Prehľad kapacít

- **Prijem tabuliek**: parsovanie DDL, priamy import z databázy, dávkový sprievodca prijmom, automaticky odvodená konfigurácia stĺpcov (ovládacie prvky / validácia / slovníky / relácie).
- **Tvary tabuliek**: jednoduchá tabulka, stromová tabulka (tree API + stromový grid), master-detail (uloženie v tej istej transakcii + záložky detailov), spojovacie tabulky many-to-many.
- **Generované artefakty**: Entity / Mapper / Service / Controller / DTO / VO + `api.js` + Vue stránky + A4 tlačové stránky + skelet integračných testov.
- **Obchodné vylepšenia**: rozbaľovacie ponuky relácií, preklad cez slovník, maskovanie údajov, kontroly jedinečnosti, prepojenie formulárov, dátové oprávnenia, Excel import/export, schvaľovací workflow, balíčky schopností platieb / súborov / mobilných zariadení.
- **Kontrola kvality**: autokontrola kompiláciou v pamäti (skutočný `javac`), kontroly štrukturálnych zmlúv, kontroly konzistentnosti oprávnení, náhľad diffov na disk, skutočná validácia frontendových artefaktov.
- **Bezpečné umiestnenie**: zápis na disk + dávkové zálohy `.gen-backup`, spájanie blokov markerov pre zachovanie ručne písaného kódu, štvorkové účtovníctvo `gen_output` (vytvorené / spojené / preskočené / zlyhalo), historické vrátenie.
- **Izolácia viacerých systémov**: každý cieľový projekt je "konfigurácia systému" (cesty front/back, názvy balíčkov, gateway predpona, classpath závislostí, predvolené hodnoty prepínačov generovania) — viacero projektov obsluhovaných paralelne.
- **AI vylepšenia**: zostav systém jednou vetou (AI modelovanie), AI vylepšenie seed dát, tabulkami riadená AI odporúčaná konfigurácia (náhľad diffov + zaškrtnuté použitie).

---

## 5. Typické scénáre

| Scenár | Popis |
| --- | --- |
| Stromová tabulka | Hierarchické údaje ako kategórie produktov — automaticky produkuje tree API, stromový grid a rozbaľovaciu ponuku nadradenej voľby |
| Jednoduchá tabulka CRUD | Zákazníci, produkty atď. — FK rozbaľovacie ponuky + preklad cez slovník + import/export pripravené okamžite |
| Master-detail | Predajné objednávky + riadky objednávok — uloženie v tej istej transakcii, zásuvka detailov s dvoma záložkami (hlavné info / detaily) |
| Len na čítanie / štatistiky | Toky zásob atď. — prepínače zápisu vypnuté, len dotaz a export |
| Tlačové dokumenty | Zaškrtnite prepínač "tlač" pre produkciu A4 tlačovej stránky a routy s hlavičkou + tabuľkou detailov |
| Zostavovanie systému jednou vetou | Popíšte obchodnú doménu — AI vytvorí DB a tabulky + kostru + kompletné generovanie + registráciu menu naraz |

> Všetky scénáre majú spustiteľné demo (`demo_admin` projekt) s screenshotmi — pozri `docs/典型场景操作指南-演示后台demo.md` (čínština).

---

## 6. Základný pracovný tok

```
┌─────────────┐   ┌───────────────────┐   ┌──────────────────────────────────────────────────┐
│ Prijem tabuliek │ → │ Konf. polí/prepínačov │ → │ Generovanie jedným klikom (autokontrola→záloha→zápis→│ → │ Účtovníctvo · Vrátenie │
│               │   │                       │   │ kompilácia→menu→routy)                         │   │                       │
└─────────────┘   └───────────────────┘   └──────────────────────────────────────────────────┘
  DB import/DDL     ovládacie prvky/validácia   Na disk sa uloží len po všetkých kontrolách kvality;
                    /slovníky                    ručne písaný kód sa zachová
```

- **Náhľad diffov**: generované artefakty sú diffované súbor po súbore oproti aktuálnemu stavu na disku; potvrdíte, než sa niečo zapíše, aby ste predišli náhodnému prepísaniu.
- **Účtovníctvo generovania**: každý súbor zaznamenáva svoju akciu, počet bajtov, MD5 a umiestnenie zálohy; celá dávka môže byť vrátená.

---

## 7. Zostav systém jednou vetou (Pipeline)

Vysokoúrovňová kapacita zameraná na "zostavenie backendu od nuly". Potom čo popíšete obchodnú doménu, pipeline automaticky postupuje 5 fázami:

| Fáza | Význam |
| --- | --- |
| `CHECK` | Overuje konfiguráciu cieľového projektu a classpath závislostí |
| `WRITE` | Vytvára databázu a tabulky, píše kostru a generované artefakty |
| `COMPILE` | Backend `mvn package` / frontend build, autokontrola kompiláciou v pamäti |
| `MENU` | Produkuje a registruje oprávnenia menu (dva výstupy: artefakt SQL / interný priamy zápis) |
| `ROUTE` | Prebudováva fragmenty frontendových rout |

Akékoľvek zlyhanie fázy okamžite preruší s čitateľnou chybou pre jednoduchú lokalizáciu.

---

## 8. Architektúra systému

Front-end a back-end oddelené, dva repozitáre spolupracujú:

| Repozitár | Úloha | Stack |
| --- | --- | --- |
| `codegen-server` | Backend: generačný engine, šablóny, validácia, účtovníctvo, pipeline | Java 21 · Spring Boot 3.2.5 · MyBatis-Plus 3.5.5 · FreeMarker · JWT · MySQL 8 · springdoc-openapi |
| `codegen-web` | Frontend: konzola (konf. tabuliek / šablóny / účtovníctvo / správa systému) | Vue 2.7 · Element UI (platform console only; generated projects use Vue 3 + Element Plus + Vite) · axios · Vue Router (history mode) |

Backendové vrstvy:

```
controller/    API vrstva (Gen* generačný reťazec / Sys* správa systému / pipeline)
service/impl/  Implementácie jadra (generačný reťazec, šablónový engine, spájanie, validácia, vykonávanie pipeline)
util/          Šablónový engine, zostavovanie modelov, spájanie blokov markerov, autokontrola kompilácie
config/        Konfigurácia výstupu, konfigurácia autokontroly, osivo šablón
common/        Result / BaseEntity / výnimky / audit
resources/gen-templates/   22 FreeMarker šablón (backend / frontend / shared / test skupiny)
```

**Základné kapacity, ktoré cieľový projekt musí poskytovať** (generátor produkuje len business kód; chýbajúci základ tichým spôsobom zlyhá):

1. MyBatis-Plus stránkovací plugin (`PaginationInnerInterceptor`)
2. Základné triedy ako `Result` / `BaseEntity` / `PageQuery` (predpona balíčka musí zodpovedať `root-package`)
3. Frontend `utils/request.js` s `toPageData` (prevádza `Page{records,total}` na `{list,total}`)
4. Závislosti `springdoc-openapi-starter-webmvc-ui` (generovaný kód používa `@Operation`) a `poi-ooxml` (Excel)

---

## 9. Prehľad technologického stacku

| Dimenzia | Voľba |
| --- | --- |
| Backend jazyk / rámec | Java 21 / Spring Boot 3.2.5 |
| Perzistencia | MyBatis-Plus 3.5.5 |
| Šablónový engine | FreeMarker (22 osivových šablón, online úprava + vrátenie verzií) |
| Zabezpečenie | Overenie JWT |
| Databáza | MySQL 8 |
| Frontend (generated projects) | Vue 3 + Element Plus + Vite |
| Frontend (platform console) | Vue 2.7 + Element UI |
| Lokálny AI | qwen2.5-coder:7b (modelovanie / odporúčaná konfigurácia / vylepšenie seed dát) |
| API dokumentácia | springdoc-openapi (Swagger UI) |

---

## 10. Rýchly štart

### 1. Vytvorte databázu (13 platformných tabuliek + predvolený účet admin/admin123)

```bash
mysql -uroot -p -e "CREATE DATABASE gen_platform DEFAULT CHARSET utf8mb4;"
mysql -uroot -p gen_platform < docs/sql/V1.0__init.sql
```

### 2. Nakonfigurujte cieľový projekt

Skopírujte šablónu konfigurácie a upravte ju podľa vašich miestnych ciest:

```bash
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
```

`application-local.yml` je vylúčený z `.gitignore` a nebude commitovaný. Hlavné nastavenia:

```yaml
gen:
  output:
    backend-root: /cesta/k/vášmu-cieľovému-projektu      # základ zápisu artefaktov
    frontend-root: /cesta/k/vášmu-cieľovému-projektu
    frontend-path: demo-web                          # frontend podadresár pre monorepo
    backend-path: demo-server/src/main/java/com/demo
    package-name: com.demo
    root-package: com.demo                           # predpona pre import základných tried v artefaktoch
  selfcheck:
    classpath: /cesta/k/vášmu-cieľovému-projektu/demo-lib/*
```

Exportujte adresár závislostí pre autokontrolu takto:

```bash
cd your-target/demo-server
mvn dependency:copy-dependencies -DoutputDirectory=../demo-lib
```

### 3. Spustite backend

```bash
mvn package -DskipTests
java -jar target/codegen-server.jar
```

Služba beží na predvolenom porte **8120**; API dokumentácia na `/swagger-ui/index.html`.

### 4. Spustite frontend

```bash
cd ../codegen-web
npm install
npm run serve
```

Frontend beží na predvolenom porte **9530**, proxy `/dev-api` na backend port 8120. Predvolený účet `admin / admin123`.

### 5. Dôležité konfiguračné položky

| Nastavenie | Popis |
| --- | --- |
| `gen.output.*` | Cesty zápisu artefaktov, názvy balíčkov, mapovanie modulov |
| `gen.selfcheck.classpath` | Classpath závislostí pre autokontrolu kompiláciou v pamäti, podporuje `dir/*` |
| `gen.menu.outlet` | `artifact` produkuje iba menu SQL a fragmenty rout; `internal` tiež zapisuje do vlastnej `sys_menu` platformy |

---

## 11. Mapa dokumentácie

| Dokument | Obsah |
| --- | --- |
| `docs/代码生成器-操作手册.md` (čínština) | Nasadenie, 5-minútový štart, konfigurácia tabuliek, dávkový prijem, správa šablón, účtovníctvo, API katalóg, celý pipeline (s screenshotmi) |
| `docs/典型场景操作指南-演示后台demo.md` (čínština) | 6 tabuliek pokrývajúcich 5 typických scénárov, so spustiteľným demom a skutočnými screenshotmi |
| `docs/项目介绍.md` | Dokument s predstavením projektu, rovnaký zdroj ako tento súbor |
| `docs/代码生成器-Vx.x-规划.md` | Verzné plány a inventáre funkcií od V3.1 → V7.3 |
| `codegen-web/README.md` | Rýchla referenčná príručka pre frontend konzolu |

---

## 12. História verzií

| Verzia | Téma / plánový dokument | Commit nasadenia |
| --- | --- | --- |
| V1.2 / V1.3 | Generovanie jedným kliknutím / dávkové / vrátenie; náhľad diffov & synchronizácia štruktúry | — (iba v komentároch `src/api/gen.js`) |
| V2.0 | Dynamické routy (backend dodaný strom menu) | — |
| V3.0 / V3.1 | Účtovníctvo viacerých systémov; slučka viacerých systémov + prvé automatizované testy | V3.1 (174 riadkov) |
| V4.2 | Sledovateľné, vratné výsledky generovania (diskové účtovníctvo) | V4.2 (292 riadkov) |
| V4.3 | Regresia šablón & kvalitné zábrany | V4.3 (200 riadkov) |
| V4.4 | Jeden-majster-veľa-detailov, úplnosť kaskádového zápisu, pruhy šablón | V4.4 (154 riadkov) |
| V4.5 | A4 tlačové dokumenty (nulové závislosti tretích strán) | V4.5 (127 riadkov) |
| V5.0 | Zostavovanie systému jednou vetou: pipeline + AI modelovanie + základ kostry | — |
| V5.1 | Automatické doplnenie stĺpcov auditu DDL | V5.1 (100 riadkov) |
| V5.2 | Krok inicializácie seed dát v pipeline | V5.2 (107 riadkov), 84ec8dd |
| V5.5 | Dokončenie generovania multimodulového projektu | af73dd3 |
| V6.0 | Mikroservisná infraštruktúra (Nacos / Gateway / Feign, tretí stav "micro") | V6.0 (111 riadkov), 1deecbd |
| V6.1 | Dvojitý engine workflow Activiti | V6.1 (100 riadkov), 02b671e |
| V6.2 | Plocha doručenia artefaktov (CLI / deploy artefakty / zabezpečenie konfigurácie) | V6.2 (114 riadkov), 02b671e |
| V6.3 | Balíček schopností platieb (WeChat / Alipay + Mock) | V6.3 (104 riadkov), 1c4ee6a, 22eede5 |
| V6.4 | Základ oprávnení a zabezpečenia (perzistencia tokenov / BCrypt / API oprávnenia / ochrana prihlásenia) | V6.4 (107 riadkov), 007a202 |
| V6.5 | Mobilné uni-app (H5 + WeChat Mini Program) | V6.5 (105 riadkov), 779ac41 |
| V6.6 | Balíček schopností súborov | 98f3c09 |
| V6.7 | Prijatie testov artefaktov vo výrobe (test_enabled trojstavý + kostra H2) | V6.7 (134 riadkov), 4e7d318 |
| V6.8 | Udržovateľnosť artefaktov (dryRun / chránené preskočenie / parametrizácia značky) | V6.8 (141 riadkov), be6f858 |
| V6.9 | Platformné centrum dokumentácie (backend základ, frontend dokončený v tej istej dávke) | — |
| V6.10 | Platformná pozorovateľnosť: Actuator + metrické okno v pamäti + vstavaná stránka monitoru | — |
| V7.0 | AI odporúčania strán a menu (preview / apply) | V7.0 (94 riadkov), 45f2670 |
| V7.1 | AI vylepšenie seed dát (AI vlastní sémantiku, pravidlá vlastní štruktúru) | V7.1 (42 riadkov), 5ca6e72 |
| V7.2 | SQL doručené objekty zapísané do `db/` po úspešnom pipeline | eebff88 |
| **V7.3** | **Dôveryhodnosť doručenia: autokontrola kompilované testy artefaktov / jednotný SQL výstup doručenia / tabulkami riadená AI odporúčania** | **V7.3 (138 riadkov)** |
| **V7.4** | Opakovateľné doručenie: nasaditeľné z prázdnej databázy, každý commit zaručene spustiteľný | c306e29 |
| **V7.5** | Jazyková konfigurácia projektu: zoznam 206 jazykov / predvolený jazyk / povolené jazyky, vkladanie lang a dir do generovaného kódu | 7a9afa0 + abac56d |
| **V8.0** | i18n celej stránky: rámec 206 jazykov (8 profesionálne preložených), dvojstopňová i18n s kontraktom nulového rozdielu pri OFF | 9e5dd57 → 7d57aea |
| **V8.1** | Posilnenie kvality: offline kontraktný harness (9 režimov, nulový rozdiel OFF) + unit testy i18n-core + CI brána + úprimné rozdelenie README (rámec 206 / preložené 8) + check-locale-keys.mjs | 93a12d5 + e49330b |
| **V9.0** | Generované artefakty modernizované na Vue 3 + Element Plus + Vite; overené za behu (40/40 assertion, úspešný vite build, 14 snímok vrátane ar-SA RTL); opravené 3 behové defekty | 93a12d5 + e49330b  |
| **V9.1** | **Refaktoring pre udržateľnosť · `GenScaffoldServiceImpl` 5,072 → 931 lines / 8 Writers; generated output byte-identical (new vs old jar: 119 + 62 files, `diff -r` empty); 312/312 tests; offline i18n contract 9/9** | 654b8e0 → b0d081e  |
| **V9.2** | **Testovacie centrum & overovacie centrum · Test Center (7 tables: env/suite/case/dataset/run/result/schedule) + Verification Center (tc_run/tc_case_result/tc_artifact, 9 suites S1-S9, single-run 409 lock, `codegen.testcenter/v1`); 373/373 tests; 206/206 locales; output byte-identical** | V9.2 release, **aktuálna verzia** |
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
| **V9.18** | **Kvalita generovania a udržiavateľnosť: náhľad dopadu šablón a child_save_mode (0 = úplné nahradenie, 1 = trojcestné zlúčenie; mode 0 bajtovo identický), so snímkami S8 a diffom S9 v centre overovania a CI bránou.** | a5f5b10 |
| **V9.19** | **Modelovanie vo veľkom: dávkový DDL pri confirm (predvolené 50, 7 jednotkových testov), pokrytie i18n 12 jazykov × 60 kľúčov na 100 % (štyri nové preklady) a prototyp trhoviska šablón s externým adresárom a importom/exportom ZIP/JSON.** | 0863a1f |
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

> **V6.10 Platformná pozorovateľnosť**: integruje Actuator + Micrometer, vzorkuje každých 5 sekúnd do kruhového bufferu v pamäti (30-minútové okno), plus nová vstavaná stránka "Systémový monitor" — backend `/monitor/*` agregácie API + frontend ECharts panely. Iba `health/info/metrics` endpointy sú whitelisted; `/actuator/health` je bez tokenu, zatiaľ čo `metrics` atď. vyžadujú auth; `env/beans/heapdump/threaddump/loggers` nie sú nikdy vystavené. Vzorkovacie okno je iba per-proces, stráca sa pri reštarte a nie je zdieľané medzi inštanciami. Pozri `docs/可观测性说明.md` (čínština) pre podrobnosti.

## 13. Stav projektu

- Aktuálna plánovaná verzná línia dosiahla **V9.8** (kapacity sa neustále iterujú: AI modelovanie, vylepšenie seed dát, systém balíčkov schopností atď.).
- Doprovodný demo projekt `demo_admin` (backend 8140 / frontend 9040) pokrýva scenáre strom / CRUD / master-detail / len na čítanie / tlač a beží samostatne pre overenie.
- Oba repozitáre sú hostované na Gitee: `https://gitee.com/hustxiayuhong/CodeGen.git`

---

## 14. Autor & podpora

- **Autor**: čínsky programátor (nezávislý vývojár)
- **E-mail**: `hustxiayuhong@126.com`
- **Technická podpora**: prosím napíšte svoj e-mail **v čínštine**, vrátane popisu problému, runtime prostredia (JDK / MySQL / verzia) a krokov reprodukcie

> Každý e-mail čítam a odpovedám na neho. Chyby, požiadavky na funkcie a otázky na spoluprácu sú všetky vítané.

---

## 15. Porovnanie s podobnými nástrojmi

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
