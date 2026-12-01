# Majiang · Code-Generator (CodeGen) — Projektvorstellung

**Live demo:** [hustxia.github.io/majiang-codegen](https://hustxia.github.io/majiang-codegen/) · **Source:** [github.com/hustxia/majiang-codegen](https://github.com/hustxia/majiang-codegen)

[![verify](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml) [![License: Apache-2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)


<details>
<summary>All languages / 全部语言（48）</summary>

> Languages: [简体中文](README_ZH.md) · [繁體中文](README_ZH_TW.md) · [English](README.md) · [日本語](README_JA.md) · [한국어](README_KO.md) · [Türkçe](README_TR.md) · [Русский](README_RU.md) · [Tiếng Việt](README_VI.md) · [ไทย](README_TH.md) · **Deutsch** · [Español](README_ES.md) · [Français](README_FR.md) · [Українська](README_UK.md) · [Polski](README_PL.md) · [Português (Brasil)](README_PT_BR.md) · [Português](README_PT.md) · [العربية](README_AR.md) · [فارسی](README_FA.md) · [Bahasa Indonesia](README_ID.md) · [Italiano](README_IT.md) · [Ελληνικά](README_EL.md) · [മലയാളം](README_ML.md) · [Roman Urdu](README_UR_ROMA.md) · [اردو](README_UR.md) · [Română](README_RO.md) · [Български](README_BG.md) · [हिन्दी](README_HI.md) · [বাংলা](README_BN.md) · [Nederlands](README_NL.md) · [Svenska](README_SV.md) · [Dansk](README_DA.md) · [Suomi](README_FI.md) · [Norsk](README_NO.md) · [Čeština](README_CS.md) · [Magyar](README_HU.md) · [Hrvatski](README_HR.md) · [Slovenčina](README_SK.md) · [Slovenščina](README_SL.md) · [Eesti](README_ET.md) · [עברית](README_HE.md) · [தமிழ்](README_TA.md) · [తెలుగు](README_TE.md) · [မြန်မာ](README_MY.md) · [ខ្មែរ](README_KM.md) · [Filipino](README_TL.md) · [Kiswahili](README_SW.md) · [Հայերեն](README_HY.md) · [ქართული](README_KA.md)

</details>


> Sprachen: [中文](README_ZH.md) · [English](README.md) · [日本語](README_JA.md) · [Português](README_PT.md) · [Español](README_ES.md) · [한국어](README_KO.md) · [Français](README_FR.md) · **Deutsch**

---

> Ein Multi-Projekt-Code-Generator für **Spring Boot + Vue**: Ausgehend von Datenbank-Tabellenstrukturen erzeugt er **kompilierbaren, lauffähigen** Frontend- und Backend-Businesscode mit Menü- und Rechteverwaltung, und übernimmt den kompletten Lieferzyklus aus Schreiben auf die Festplatte, Backup, Führung des Protokolls (Ledger) und Rollback.

GitHub: https://github.com/hustxia/majiang-codegen

## 1. Was ist das

CodeGen ist eine „tabellengetriebene“ Code-Fabrik. Sie bringen Ihre Geschäftstabellen herein (per Datenbank-Import oder durch Einfügen eines DDL-Skripts), konfigurieren Felder und Generierungsschalter und klicken auf „Generieren“ — daraufhin erzeugt er das Backend (Entity/Mapper/Service/Controller/DTO/VO), das Frontend (`api.js` und Vue-Seiten), Menüs und Routen, sogar A4-Druckseiten und Integration-Test-Skelette, und schreibt alles sicher in Ihr Zielprojekt.

Er „spuckt“ nicht nur Code aus, sondern ist eine **Liefer-Pipeline mit Qualitäts-Gates und Rollback-Fähigkeit**:

```
Tabellenaufnahme (DB-Import / DDL)
   → Feld- & Schalterkonfiguration (mit KI-Empfehlungen)
      → Ein-Klick-Generierung: Selbstprüfung → Backup → Auf die Platte schreiben → Kompilieren/Validieren → Menü registrieren → Routen neu aufbauen
         → Protokollbuchung → Rollback-fähig
```

---

## 2. Wer sind die Nutzer und wie sie es nutzen

| Nutzer | Typisches Anliegen | Der Weg über die Plattform |
| --- | --- | --- |
| Backend-Entwickler | Hat eine Reihe von Tabellen (oder DDL) und möchte schnell CRUD aufsetzen | Tabellenkonfiguration: Importieren → Felder konfigurieren → Ein-Klick-Generierung |
| Full-Stack-/Solo-Entwickler | Möchte ein komplettes System von null aufbauen (mit Login, Berechtigungen, Wörterbüchern) | Pipeline-Seite: System mit einem Satz bauen |
| Teamleiter | Möchte Code-Stil, Code-Konventionen und Verzeichnisstruktur vereinheitlichen | Systemverwaltung: Ein System = eine Ausgabekonfiguration, batchweise wirksam |
| Plattform-Betreuer | Möchte Templates ändern, ohne Code zu ändern | Template-Verwaltung: Online-Bearbeitung, sofort wirksam nach dem Speichern, mit Versions-Rollback |

## 3. Welche Probleme er löst

| Problem | Was CodeGen dagegen tut |
| --- | --- |
| Wiederholende CRUD-Hölle — ein Haufen Boilerplate für jede Tabelle | Tabellenbezogene Schalter erzeugen mit einem Klick ein komplettes Front- und Backend, inkl. CRUD, Paginierung, Validierung, Import/Export |
| Feld- und API-Diskrepanzen zwischen Front- und Backend führen zu endlosen Integrationsnacharbeiten | Dieselben Tabellenmetadaten treiben sowohl Backend-APIs als auch Frontend-Seiten an — null semantische Abweichung |
| Team-Konventionen schwer vereinheitlichbar; jeder schreibt in seinem eigenen Stil | Templates sind die Konvention: 22 FreeMarker-Templates zentral verwaltet, online editierbar mit Versions-Rollback |
| Generatoren „überschreiben und verlieren“ handgeschriebene Logik | Marker-Block-Merge-Mechanismus: handgeschriebener Code bleibt erhalten, nur generierte Bereiche werden ersetzt |
| Generierter Code ist bis zur Kompilierung nicht vertrauenswürdig | In-Memory-Kompilierungs-Selbstprüfung (echtes `javac`), strukturelle Vertragsprüfungen, Diff-Vorschau auf der Festplatte — nichts landet auf der Platte, solange es nicht kompiliert |
| Das Aufsetzen eines neuen Systems von null ist zeitraubend | Pipeline „Ein System mit einem Satz bauen“: DB anlegen → Scaffold → generieren → packen → Menüs registrieren, vollautomatisch |

---

## 4. Fähigkeiten im Überblick

- **Tabellenaufnahme**: DDL-Parsing, direkter Datenbank-Import, Batch-Aufnahme-Assistent, automatisch abgeleitete Spaltenkonfiguration (Steuerelemente / Validierung / Wörterbücher / Relationen).
- **Tabellenformen**: Einzeltabelle, Baumtabelle (Tree-API + Tree-Grid), Master-Detail (Speicherung in derselben Transaktion + Detail-Tabs), Many-to-Many-Junction-Tabellen.
- **Generierte Artefakte**: Entity / Mapper / Service / Controller / DTO / VO + `api.js` + Vue-Seiten + A4-Druckseiten + Integration-Test-Skelette.
- **Business-Erweiterungen**: Relations-Dropdowns, Wörterbuch-Übersetzung, Datenmaskierung, Eindeutigkeitsprüfungen, Formular-Verknüpfung, Datenbereichs-Rechte, Excel-Import/Export, Genehmigungs-Workflow, Zahlungs- / Datei- / Mobile-Fähigkeitspakete.
- **Qualitäts-Gates**: In-Memory-Kompilierungs-Selbstprüfung (echtes `javac`), strukturelle Vertragsprüfungen, Rechte-Konsistenzprüfungen, Diff-Vorschau auf der Festplatte, echte Validierung der Frontend-Artefakte.
- **Sichere Landung**: Schreiben auf die Platte + `.gen-backup`-Batch-Backups, Marker-Block-Merge zur Erhaltung handgeschriebenen Codes, `gen_output`-Vier-Zustände-Protokoll (erstellt / zusammengeführt / übersprungen / fehlgeschlagen), historisches Rollback.
- **Multi-System-Isolation**: Jedes Zielprojekt ist eine „Systemkonfiguration“ (Front-/Backend-Pfade, Paketnamen, Gateway-Präfix, Abhängigkeits-Classpath, Standardwerte der Generierungsschalter) — mehrere Projekte werden parallel bedient.
- **KI-Erweiterungen**: Ein System mit einem Satz bauen (KI-Modellierung), Seed-Daten-KI-Verbesserung, tabellenbezogene KI-Empfehlungskonfiguration (Diff-Vorschau + ausgewählte Übernahme).

---

## 5. Typische Szenarien

| Szenario | Beschreibung |
| --- | --- |
| Baumtabelle | Hierarchische Daten wie Produktkategorien — automatisch erzeugte Tree-API, Tree-Grid und Auswahl-Dropdown für übergeordnete Elemente |
| Einzeltabellen-CRUD | Kunden, Produkte usw. — FK-Dropdowns + Wörterbuch-Übersetzung + Import/Export ab Werk |
| Master-Detail | Verkaufsaufträge + Auftragspositionen — Speicherung in derselben Transaktion, Detail-Drawer mit doppelten Tabs (Master-Infos / Details) |
| Nur-Lesen / Statistik | Bestandsbewegungen usw. — Schreibschalter aus, nur Abfrage und Export |
| Druckdokumente | Den „Drucken“-Schalter aktivieren, um eine A4-Druckseite und Route zu erzeugen, mit Kopfzeile + Detailtabelle |
| System mit einem Satz bauen | Das Business-Domäne beschreiben — KI legt DB & Tabellen an + Scaffold + vollständige Generierung + Menüregistrierung in einem Durchgang |

> Alle Szenarien haben lauffähige Demos (`demo_admin`-Projekt) mit Screenshots — siehe `docs/典型场景操作指南-演示后台demo.md` (Chinesisch).

---

## 6. Kern-Workflow

```
┌─────────────────┐   ┌───────────────────────┐   ┌──────────────────────────────────────────────────┐
│ Tabellenaufnahme │ → │ Feld-/Schalter-Konfig. │ → │ Ein-Klick-Generierung (Selbstprüfung→Backup→     │ → │ Protokoll · Rollback │
│                  │   │                        │   │ Schreiben→Kompilieren→Menü→Route)                │   │                      │
└─────────────────┘   └───────────────────────┘   └──────────────────────────────────────────────────┘
  DB-Import/DDL         Steuerelemente/Validierung  Landet nur nach bestandenen Qualitäts-Gates auf der    Batch-weite Nachverfolgbarkeit
                        /Wörterbücher               Platte; handgeschriebener Code bleibt erhalten
```

- **Diff-Vorschau**: generierte Artefakte werden Datei für Datei gegen den aktuellen Festplattenzustand diffed; Sie bestätigen, bevor etwas geschrieben wird — versehentliche Überschreibungen werden vermieden.
- **Generierungsprotokoll**: jede Datei protokolliert ihre Aktion, Byte-Anzahl, MD5 und Backup-Position; ein ganzer Batch kann zurückgerollt werden.

---

## 7. Ein System mit einem Satz bauen (Pipeline)

Eine High-Level-Fähigkeit, die auf „Aufsetzen eines Backends von Grund auf“ abzielt. Nachdem Sie die Business-Domäne beschrieben haben, schreitet die Pipeline automatisch durch 5 Phasen voran:

| Phase | Bedeutung |
| --- | --- |
| `CHECK` | Konfiguration des Zielprojekts und Abhängigkeits-Classpath validieren |
| `WRITE` | Datenbank & Tabellen anlegen, Scaffold und generierte Artefakte schreiben |
| `COMPILE` | Backend `mvn package` / Frontend-Build, In-Memory-Kompilierungs-Selbstprüfung |
| `MENU` | Menü-Rechte erzeugen und registrieren (zwei Ausgänge: Artefakt-SQL / internes Direchtschreiben) |
| `ROUTE` | Frontend-Routenfragmente neu aufbauen |

Jeder Phasenfehler bricht sofort mit einer lesbaren Fehlermeldung ab, um die Fehlersuche zu erleichtern.

---

## 8. Systemarchitektur

Getrenntes Front- und Backend, zwei Repositories, die zusammenarbeiten:

| Repository | Rolle | Stack |
| --- | --- | --- |
| `codegen-server` | Backend: Generierungs-Engine, Templates, Validierung, Protokoll, Pipeline | Java 21 · Spring Boot 3.2.5 · MyBatis-Plus 3.5.5 · FreeMarker · JWT · MySQL 8 · springdoc-openapi |
| `codegen-web` | Frontend: Konsole (Tabellenkonfiguration / Templates / Protokoll / Systemverwaltung) | Vue 2.7 · Element UI (platform console only; generated projects use Vue 3 + Element Plus + Vite) · axios · Vue Router (History-Mode) |

Backend-Schichtung:

```
controller/    API-Schicht (Gen*-Generierungskette / Sys*-Systemverwaltung / Pipeline)
service/impl/  Kernimplementierungen (Generierungskette, Template-Engine, Merge, Validierung, Pipeline-Ausführung)
util/          Template-Engine, Modell-Assembly, Marker-Block-Merge, Selbstprüfungs-Kompilierung
config/        Ausgabekonfiguration, Selbstprüfungs-Konfiguration, Template-Seeder
common/        Result / BaseEntity / Exceptions / Audit
resources/gen-templates/   22 FreeMarker-Templates (Gruppen: backend / frontend / shared / test)
```

**Basis-Fähigkeiten, die das Zielprojekt selbst mitbringen muss** (der Generator erzeugt nur Business-Code; eine fehlende Basis versagt stillschweigend):

1. MyBatis-Plus-Paginierungs-Plugin (`PaginationInnerInterceptor`)
2. Basis-Klassen wie `Result` / `BaseEntity` / `PageQuery` (Paketpräfix muss mit `root-package` übereinstimmen)
3. Frontend-`utils/request.js` mit `toPageData` (wandelt `Page{records,total}` in `{list,total}` um)
4. Abhängigkeiten `springdoc-openapi-starter-webmvc-ui` (generierter Code nutzt `@Operation`) und `poi-ooxml` (Excel)

---

## 9. Tech-Stack auf einen Blick

| Dimension | Wahl |
| --- | --- |
| Backend-Sprache / Framework | Java 21 / Spring Boot 3.2.5 |
| Persistenz | MyBatis-Plus 3.5.5 |
| Template-Engine | FreeMarker (22 Seed-Templates, Online-Bearbeitung + Versions-Rollback) |
| Sicherheit | JWT-Authentifizierung |
| Datenbank | MySQL 8 |
| Frontend (generated projects) | Vue 3 + Element Plus + Vite |
| Frontend (platform console) | Vue 2.7 + Element UI |
| Lokale KI | qwen2.5-coder:7b (Modellierung / Empfehlungskonfiguration / Seed-Daten-Verbesserung) |
| API-Dokumentation | springdoc-openapi (Swagger UI) |

---

## 10. Schnellstart

### 1. Datenbank anlegen (13 Plattform-Tabellen + Standardkonto admin/admin123)

```bash
mysql -uroot -p -e "CREATE DATABASE gen_platform DEFAULT CHARSET utf8mb4;"
mysql -uroot -p gen_platform < docs/sql/V1.0__init.sql
```

### 2. Zielprojekt konfigurieren

Konfigurationsvorlage kopieren und an die lokalen Pfade anpassen:

```bash
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
```

`application-local.yml` ist in `.gitignore` ausgeschlossen und wird nicht committet. Zentrale Einstellungen:

```yaml
gen:
  output:
    backend-root: /path/to/your-target-project      # Basispfad für das Schreiben der Artefakte
    frontend-root: /path/to/your-target-project
    frontend-path: demo-web                          # Frontend-Unterverzeichnis bei Monorepos
    backend-path: demo-server/src/main/java/com/demo
    package-name: com.demo
    root-package: com.demo                           # Präfix für Basis-Klassen-Imports in Artefakten
  selfcheck:
    classpath: /path/to/your-target-project/demo-lib/*
```

Das Selbstprüfungs-Abhängigkeitsverzeichnis wird so exportiert:

```bash
cd your-target/demo-server
mvn dependency:copy-dependencies -DoutputDirectory=../demo-lib
```

### 3. Backend starten

```bash
mvn package -DskipTests
java -jar target/codegen-server.jar
```

Der Dienst läuft standardmäßig auf Port **8120**; API-Dokumentation unter `/swagger-ui/index.html`.

### 4. Frontend starten

```bash
cd ../codegen-web
npm install
npm run serve
```

Das Frontend läuft standardmäßig auf Port **9530** und proxyt `/dev-api` an den Backend-Port 8120. Standardkonto `admin / admin123`.

### 5. Zentrale Konfigurationselemente

| Einstellung | Beschreibung |
| --- | --- |
| `gen.output.*` | Schreibpfade der Artefakte, Paketnamen, Modul-Mapping |
| `gen.selfcheck.classpath` | Abhängigkeits-Classpath für die In-Memory-Kompilierungs-Selbstprüfung, unterstützt `dir/*` |
| `gen.menu.outlet` | `artifact` erzeugt nur Menü-SQL und Routenfragmente; `internal` schreibt zusätzlich in die eigene `sys_menu`-Tabelle der Plattform |

---

## 11. Dokumentations-Navigation

| Dokument | Inhalt |
| --- | --- |
| `docs/代码生成器-操作手册.md` (Chinesisch) | Deployment, 5-Minuten-Einstieg, Tabellenkonfiguration, Batch-Aufnahme, Template-Verwaltung, Protokoll, API-Katalog, komplette Pipeline (mit Screenshots) |
| `docs/典型场景操作指南-演示后台demo.md` (Chinesisch) | 6 Tabellen, die 5 typische Szenarien abdecken, mit lauffähiger Demo und Real-Run-Screenshots |
| `docs/项目介绍.md` (Chinesisch) | Projektvorstellungsdokument, gleiche Quelle wie diese Datei |
| `docs/代码生成器-Vx.x-规划.md` (Chinesisch) | Versionspläne und Feature-Inventare von V3.1 → V7.3 |
| `codegen-web/README.md` | Schnellstart-Referenz für die Frontend-Konsole |

---

## 12. Versionshistorie

| Version | Thema / Planungsdokument | Umsetzungs-Commit |
| --- | --- | --- |
| V1.2 / V1.3 | Ein-Klick-Generierung / Batch / Rollback; Diff-Vorschau & Struktur-Sync | — (nur in Kommentaren von `src/api/gen.js`) |
| V2.0 | Dynamische Routen (Backend-gelieferter Menübaum) | — |
| V3.0 / V3.1 | Multi-System-Protokoll; Multi-System-Loop + erste automatisierte Tests | V3.1 (174 Zeilen) |
| V4.2 | Nachverfolgbare, rückrollbare Generierungsergebnisse (Schreib-Protokoll) | V4.2 (292 Zeilen) |
| V4.3 | Template-Regression & Qualitäts-Schutzzäune | V4.3 (200 Zeilen) |
| V4.4 | Ein-Master-viele-Detail, Kaskadenschreib-Vervollständigung, Template-Spuren | V4.4 (154 Zeilen) |
| V4.5 | A4-Druckdokumente (null Drittanbieter-Abhängigkeiten) | V4.5 (127 Zeilen) |
| V5.0 | System mit einem Satz bauen: Pipeline + KI-Modellierung + Scaffold-Basis | — |
| V5.1 | Auto-Vervollständigung der DDL-Audit-Spalten | V5.1 (100 Zeilen) |
| V5.2 | Pipeline-Schritt zur Seed-Daten-Initialisierung | V5.2 (107 Zeilen), 84ec8dd |
| V5.5 | Abschluss der Multi-Modul-Projekt-Generierung | af73dd3 |
| V6.0 | Microservice-Infrastruktur (Nacos / Gateway / Feign, dritter Modus „micro“) | V6.0 (111 Zeilen), 1deecbd |
| V6.1 | Activiti-Workflow-Dual-Engine | V6.1 (100 Zeilen), 02b671e |
| V6.2 | Artefakt-Lieferfläche (CLI / Deployment-Artefakte / Konfigurationssicherheit) | V6.2 (114 Zeilen), 02b671e |
| V6.3 | Zahlungs-Fähigkeitspaket (WeChat / Alipay + Mock) | V6.3 (104 Zeilen), 1c4ee6a, 22eede5 |
| V6.4 | Rechte- & Sicherheits-Baseline (Token-Persistenz / BCrypt / API-Rechte / Login-Schutz) | V6.4 (107 Zeilen), 007a202 |
| V6.5 | Mobile uni-app (H5 + WeChat Mini Program) | V6.5 (105 Zeilen), 779ac41 |
| V6.6 | Datei-Fähigkeitspaket | 98f3c09 |
| V6.7 | Artefakt-Test-Abnahme (test_enabled-Dreizustand + H2-Skelett) | V6.7 (134 Zeilen), 4e7d318 |
| V6.8 | Artefakt-Wartbarkeit (dryRun / geschütztes Überspringen / Branding-Parametrisierung) | V6.8 (141 Zeilen), be6f858 |
| V6.9 | Plattform-Dokumentationszentrum (Backend-Basis, Frontend-Abschluss im selben Batch) | — |
| V6.10 | Plattform-Observability: Actuator + In-Memory-Metrik-Fenster + eingebettete Monitoring-Seite | — |
| V7.0 | KI-Seiten- & Menü-Empfehlungen (preview / apply) | V7.0 (94 Zeilen), 45f2670 |
| V7.1 | Seed-Daten-KI-Verbesserung (KI besitzt Semantik, Regeln besitzen Struktur) | V7.1 (42 Zeilen), 5ca6e72 |
| V7.2 | SQL-Lieferobjekte werden nach erfolgreicher Pipeline nach `db/` geschrieben | eebff88 |
| **V7.3** | **Liefer-Vertrauenswürdigkeit: Selbstprüfungs-kompilierte Artefakt-Tests / einheitlicher SQL-Lieferausgang / tabellenbezogene KI-Empfehlungen** | **V7.3 (138 Zeilen)** |
| **V7.4** | Wiederholbare Lieferung: aus leerer Datenbank deploybar, jeder Commit garantiert lauffähig | c306e29 |
| **V7.5** | Projekt-Sprachkonfiguration: 206-Sprachenliste / Standardsprache / aktivierte Sprachen, Injektion von lang & dir in die generierten Artefakte | 7a9afa0 + abac56d |
| **V8.0** | Vollseiten-i18n: 206-Sprachen-Framework (8 professionell übersetzt), Zwei-Track-i18n mit OFF Zero-Diff-Vertrag | 9e5dd57 → 7d57aea |
| **V8.1** | Qualitätshärtung: Offline-Contract-Harness (9 Modi, OFF Zero-Diff) + i18n-Core-Unit-Tests + CI-Gate + ehrliche README-Aufteilung (Framework 206 / übersetzt 8) + check-locale-keys.mjs | 93a12d5 + e49330b |
| **V9.0** | Generierte Artefakte auf Vue 3 + Element Plus + Vite modernisiert; zur Laufzeit verifiziert (40/40 Assertions, erfolgreicher vite build, 14 Screenshots inkl. ar-SA RTL); 3 Laufzeitfehler gefunden & behoben | 93a12d5 + e49330b  |
| **V9.1** | **Wartbarkeits-Refactoring · `GenScaffoldServiceImpl` 5,072 → 931 lines / 8 Writers; generated output byte-identical (new vs old jar: 119 + 62 files, `diff -r` empty); 312/312 tests; offline i18n contract 9/9** | 654b8e0 → b0d081e  |
| **V9.2** | **Testzentrum & Verifizierungs-Hub · Test Center (7 tables: env/suite/case/dataset/run/result/schedule) + Verification Center (tc_run/tc_case_result/tc_artifact, 9 suites S1-S9, single-run 409 lock, `codegen.testcenter/v1`); 373/373 tests; 206/206 locales; output byte-identical** | V9.2 release, **Aktuelle Version** |
| **V9.3** | **Generated-artifact runtime fixes (3 Vue2 leftovers in templates broke V9.0 pages) + verification hub frontend integration + end-to-end one-sentence system run (self-check / subprocess paths / frontend startup / rerun cleanup); version-history source of truth synced to V9.3 across 96 multilingual docs** | 52f3bab / 8dabbd1 / 85e279c |
| **V9.4** | **One-sentence system staged confirmation: recommend (AI) -> edit/preview (same-source DDL, read-only) -> confirm (draft/DB) with per-stage gates; DDL preview shares the exact buildDdl assembler with DB execution so what you preview is what you get** | b3f0587 (incl. leftover intake) |
| **V9.5** | **AI table recommendation with human confirmation at `/gen/ai-build`: AI recommends table structures -> editable -> same-source DDL preview -> confirm to draft/DB; supplement mode diffs against the target system's existing tables with server-side hard dedup** | 570f6fc + 3104317 |
| **V9.6** | **Batched AI modeling jobs for large/huge systems: gen_ai_build_job + gen_ai_build_batch tables, conditional-update claim scheduler (2s tick, multi-worker, multi-instance safe), timeout reclaim & retry (900s / 2 retries), frontend 2s polling with per-batch progress; measured 11 batches / 70 tables / 8s (stub, 4 workers); pipeline-no collision fixed (4-digit seq + uk_no retry)** | 5a2bcac + ecbe2ba |
| **V9.7** | **Fast table creation: two-phase skeleton generation (AI lists table/comment/column names only; types & PKs filled by naming-semantics rules in TableSkeletonExpander — real-model measured 3m13s -> 54s, ~3.6x) + industry template library (e-commerce / ERP / CRM / CMS JSON packs, clone via the same assemblePlan funnel as AI, second-level, zero AI)** | d38ba7c + fd2440c |
| **V9.8** | **Multi-pipeline concurrent runs: PipelineRunGate (global max-running cap + same-project mutual exclusion; cross-system parallel safe) replacing the old single-thread executor + global AtomicBoolean; startup recovery marks orphaned `running` pipelines as failed after restart (real incident fixed); 462/462 tests green** | 157f5ca + 07e8607, **current** |
| **V9.9** | **Branchenvorlagen-Bibliothek auf 250+ Pakete / 19 Kategorien / 2100+ Tabellen erweitert: wiederverwendbare Domänen-Bausteine + Generator-Skript; Vorlagenliste jetzt schlank (ohne Tabellendetails), Details bedarfsgerecht, Kategoriefilter + Suche; 464/464 Tests grün** | pending, **current** |
| **V9.10** | **Branchenvorlagen-Felderweiterung: 2191 Tabellen um geschäftliche Felder nach Tabellensemantik ergänzt (Code/Belegnummer/Betrag/Kontakt/Zeitraum/Inhalt/Sortierung/Status/Bemerkung), Ø 6,12 → 7,87 Spalten pro Tabelle, Status 100 % / Bemerkung 96 % / Code 82 % Abdeckung; semantische Äquivalenzgruppen verhindern doppelte Spalten; Kollision von create_time mit Audit-Spalte in Rezept-Tabellen behoben; 465/465 Tests grün** | pending, **current** |
| **V9.11** | **Branchenvorlagen zu vollständigen Systemen ausgebaut: +15 allgemeine Plattformtabellen (Freigabeworkflow, Anhänge, Audit-Log, Aufgaben, Nachrichten, Wörterbuch, Konfiguration) + 10–15 domänenspezifische Tabellen je Kategorie (19 Kategorien, 248 Tabellen). Jede Vorlage jetzt 29–45 Tabellen (Ø 34.8, vorher 8.6) und 10–20 Spalten pro Tabelle (Ø 14.25, vorher 7.87); semantische Feldanreicherung unter Berücksichtigung von Hilfstabellen; 466/466 Tests grün** | pending, **current** |
| **V9.12** | **Dedicated smart-village template: village_affairs (85 tables / 1414 columns) covering household registration, land rights, three-asset management, party governance, three-affairs disclosure, convenience services, human settlement and sentiment analytics; dedicated generator script with Chinese column-comment dictionary, idempotent and audit-safe; generic deepening scripts skip dedicated templates; 467/467 tests green** | pending, **current** |
| **V9.13** | **Smart-village system hardening: replan menu into 12 business domains (replacing 'Other/66 pages'); seed data for 28 tables (98 menus, 5 users, household/land/asset/party/service/flow data, all interlinked); full approval flow verified end-to-end (submit 0-1, approve 1-2, reject 1-3). Fixed two generator defects: flow tables sys_flow_def/sys_flow_task id missing AUTO_INCREMENT (submit 500), auth filter not injecting userId (approve 403, audit create_by null); 3 anti-regression tests, 468/468 green** | 049027a, **current** |
| **V9.14** | **Smart-village UI & data hardening: Chinese field labels (52 foreign-key comments fixed at source + 129 page labels synced), 12 business-domain menu icons, real-time dashboard stats (DashboardController whitelist COUNT + 12 stat cards), demo data for all 90 business tables (100% coverage, real foreign-key links). Fixed 3 script-level pitfalls (invalid Map icon, date-rule misfire, English-token comments); 3 new contract tests, 474/474 green** | 039ae7e, **current** |
| **V9.15** | **Generisches Data-Visualization-Chart-Funktionspaket (domänenunabhängig): chart_enabled-Dreizustandsschalter (NULL/0=aus, 1=an; bei aus byte-identische Ausgabe); GenChartDeriver leitet Kreis/Linie/Balken/Gauge rein aus Spaltenmetadaten ab, keine Domänen-Schlüsselwörter; pro Tabelle /{module}/stats-Aggregationsendpunkt mit Generierungszeit-Feld-Whitelist gegen SQL-Injection; ECharts-ChartCard + tabellenübergreifendes Dashboard, Serienfarben folgen --app-primary; 486/486 Tests grün, 64 generierte StatsController kompiliert, 4 Chart-Typen im echten Browser mit 0 Konsolenfehlern gerendert** | 69d5a06 (web 5097231), **current** |
| **V9.16** | **Try-it-in-minutes and demo experience: a multi-stage Dockerfile plus docker-compose (MySQL 8 healthcheck + codegen-server), 33 numerically ordered init scripts under scripts/docker/init (fixing the V9.15/V6.10 lexicographic pitfall), and the built-in V1.0 admin/admin123 seed so no extra seeding step is needed. A new H2 in-memory demo mode ships application-h2.yml (MODE=MySQL, 34 scripts in numeric order) with a SQL converter handling stored procedures and dynamic DDL; known limit: direct DB import and dictionary probing via information_schema are incomplete under H2. The showcase page converts 8 images from PNG to WebP (877KB to 332KB, 38%) with lazy loading and an analytics placeholder, and docs/quick-start-docker.md completes the path.** | d1ca428 |
| **V9.17** | **Capability-pack depth completion: five agents worked in parallel on payment, workflow, printing, security and uniqueness validation. Payment adds JSAPI/H5 ordering, refund result queries and pay_code table-level binding; workflow adds an SVG node progress chart, countersign/delegation and a lightweight process designer; printing supports print_title, landscape, RMB amount in words and CODE128 barcodes (QR placeholder); security adds API rate limiting, data-scope loading with a config page, password policy and kick notices; uniqueness validation aligns the 400 assertion between front and back end. Template-side contracts stay byte-identical to the V6.3/V4.5 baselines when switches are off, with V917PrintEnhanceTest, PayRefundContractTest and V917UniquenessAlignTemplateTest added; follow-up 6a83e79 regenerated Docker init No.35 and the H2 conversion script.** | 88da5ad, 6a83e79 |
| **V9.18** | **Generierungsqualität und Wartbarkeit: Vorlagen-Auswirkungsvorschau und child_save_mode (0 = Vollersatz, 1 = Drei-Wege-Merge; mode 0 byte-identisch) sowie S8-Screenshots und S9-Verzeichnisdiff im Verifizierungszentrum mit CI-Gate.** | a5f5b10 |
| **V9.19** | **Modellierung im großen Maßstab: gebatchtes DDL bei confirm (Standard 50, 7 Unit-Tests), i18n-Abdeckung 12 Sprachen × 60 Schlüssel zu 100 % (vier neue Übersetzungen) und ein Template-Market-Prototyp mit externem Verzeichnis sowie ZIP/JSON-Import und -Export.** | 0863a1f |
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

> **V6.10 Plattform-Observability**: integriert Actuator + Micrometer, Sampling alle 5 Sekunden in einen In-Memory-Ringpuffer (30-Minuten-Fenster), plus eine neue eingebettete „System-Monitoring“-Seite — Backend-`/monitor/*`-Aggregations-APIs + Frontend-ECharts-Panels. Nur die Endpunkte `health/info/metrics` sind auf der Whitelist; `/actuator/health` ist tokenfrei, während `metrics` usw. Authentifizierung benötigen; `env/beans/heapdump/threaddump/loggers` werden niemals freigegeben. Das Sampling-Fenster ist rein prozessintern, geht beim Neustart verloren und wird nicht über Instanzen hinweg geteilt. Details siehe `docs/可观测性说明.md` (Chinesisch).

## 13. Projektstatus

- Die aktuelle geplante Versionslinie hat **V9.8** erreicht (Fähigkeiten werden kontinuierlich weiterentwickelt: KI-Modellierung, Seed-Daten-Verbesserung, Fähigkeitspaket-System usw.).
- Ein begleitendes Demo-Projekt `demo_admin` (Backend 8140 / Frontend 9040) deckt die Szenarien Baum / CRUD / Master-Detail / Nur-Lesen / Drucken ab und läuft eigenständig zur Verifikation.
- Beide Repositories sind auf Gitee gehostet: `https://gitee.com/hustxiayuhong/CodeGen.git`

---

## 14. Autor & Support

- **Autor**: chinesischer Programmierer (unabhängiger Entwickler)
- **E-Mail**: `hustxiayuhong@126.com`
- **Technischer Support**: Bitte schreiben Sie **auf Chinesisch** und nennen Sie Problembeschreibung, Umgebung (JDK / MySQL / Version) sowie Reproduktionsschritte

> Ich lese und beantworte jede E-Mail. Fehlerberichte, Funktionswünsche und Kooperationsanfragen sind willkommen.

---

## 15. Vergleich mit ähnlichen Werkzeugen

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
