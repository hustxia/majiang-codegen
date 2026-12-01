# Majiang · Koodigeneraattori (CodeGen) — Projektin esittely

**Live demo:** [hustxia.github.io/majiang-codegen](https://hustxia.github.io/majiang-codegen/) · **Source:** [github.com/hustxia/majiang-codegen](https://github.com/hustxia/majiang-codegen)

[![verify](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml) [![License: Apache-2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)


<details>
<summary>All languages / 全部语言（48）</summary>

> Kielet: [简体中文](README_ZH.md) · [繁體中文](README_ZH_TW.md) · [English](README.md) · [日本語](README_JA.md) · [한국어](README_KO.md) · [Türkçe](README_TR.md) · [Русский](README_RU.md) · [Tiếng Việt](README_VI.md) · [ไทย](README_TH.md) · [Deutsch](README_DE.md) · [Español](README_ES.md) · [Français](README_FR.md) · [Українська](README_UK.md) · [Polski](README_PL.md) · [Português (Brasil)](README_PT_BR.md) · [Português](README_PT.md) · [العربية](README_AR.md) · [فارسی](README_FA.md) · [Bahasa Indonesia](README_ID.md) · [Italiano](README_IT.md) · [Ελληνικά](README_EL.md) · [മലയാളം](README_ML.md) · [Roman Urdu](README_UR_ROMA.md) · [اردو](README_UR.md) · [Română](README_RO.md) · [Български](README_BG.md) · [हिन्दी](README_HI.md) · [বাংলা](README_BN.md) · [Nederlands](README_NL.md) · [Svenska](README_SV.md) · [Dansk](README_DA.md) · **Suomi** · [Norsk](README_NO.md) · [Čeština](README_CS.md) · [Magyar](README_HU.md) · [Hrvatski](README_HR.md) · [Slovenčina](README_SK.md) · [Slovenščina](README_SL.md) · [Eesti](README_ET.md) · [עברית](README_HE.md) · [தமிழ்](README_TA.md) · [తెలుగు](README_TE.md) · [မြန်မာ](README_MY.md) · [ខ្មែរ](README_KM.md) · [Filipino](README_TL.md) · [Kiswahili](README_SW.md) · [Հայերեն](README_HY.md) · [ქართული](README_KA.md)

</details>


---

> Moniprojektinen koodigeneraattori **Spring Boot + Vue**: lähtökohtana tietokantataulujen rakenteet, se tuottaa **käännettävää, ajettavaa** liiketoimintakoodia etu- ja takapäähän valikkoineen ja oikeuksin, ja vastaa koko toimitussyklistä: levylle kirjoittaminen, varmuuskopiointi, kirjanpito (ledger) ja palautus.

GitHub: https://github.com/hustxia/majiang-codegen

## 1. Mikä tämä on

CodeGen on "taulukohtainen" kooditehdas. Tuo liiketoimintataulusi (tietokannan tuonti tai DDL-liittäminen), konfiguroi kentät ja generaatiokytkimet ja napsauta "Generoi" — niin se tuottaa takapään Entity/Mapper/Service/Controller/DTO/VO:n, etupään `api.js`-tiedoston ja Vue-sivut, valikot ja reitit, jopa A4-tulostussivut ja integraatiotestiluurungot, ja kirjoittaa kaiken turvallisesti kohdeprojektiisi.

Se ei vain "sylje koodia" — se on **toimitusputki laatuporteilla ja palautuskyvyllä**:

```
Taulukontuloa (DB-tuonti / DDL)
   → Kenttä- ja kytkinkonfiguraatio (AI-suosituksilla)
      → Ykliksgenerointi: itsetarkistus → varmuuskopiointi → levylle kirjoitus → kääntäminen/validointi → rekisteröi valikko → rakenna reitit uudelleen
         → Kirjanpitomerkintä → palautettavissa
```

---

## 2. Ketkä ovat käyttäjiä ja miten he käyttävät sitä

| Käyttäjä | Tyypillinen tarve | Polku jonka alusta tarjoaa |
| --- | --- | --- |
| Back-end-kehittäjä | Sillä on joukko tauluja (tai DDL) ja se haluaa nopeasti pystyttää CRUD:n | Taulukon konfigurointisivu: tuo → määritä kentät → generoi yhdellä klikkauksella |
| Full-stack / itsenäinen kehittäjä | Haluaa rakentaa täydellisen järjestelmän tyhjästä (ml. kirjautuminen, oikeudet, sanakirja) | Putkisivu: rakenna järjestelmä yhdellä lauseella |
| Tiiminjohtaja | Haluaa yhtenäistää koodaustyylin, koodausstandardit ja hakemistorakenteen | Järjestelmähallinta: yksi järjestelmä = yksi tulostuskonfiguraatio, eräkäsittelyssä voimaan |
| Alustan ylläpitäjä | Haluaa muuttaa malleja muuttamatta koodia | Mallinhallinta: muokkaa verkossa, tallennus tulee voimaan välittömästi, versionpalautus tuettuna |

## 3. Mitä ongelmia se ratkaisee

| Kipukohta | Mitä CodeGen tekee |
| --- | --- |
| Toistuva CRUD-helvetti — kasa boilerplateä jokaiselle taululle | Taulukohtaiset kytkimet tuottavat kokonaisen etu- ja takapään yhdellä klikkauksella, mukaan lukien CRUD, sivutus, validointi, tuonti/vienti |
| Etu/takapään kenttä- ja API-häiriöt, jotka aiheuttavat loputtomia integraatiokorjauksia | Sama taulukkometadata ohjaa sekä takapään API-rajapintoja että etupään sivuja — nolla semantista poikkeamaa |
| Tiimin käytännöt vaikea yhtenäistää; jokainen kirjoittaa omalla tyylillään | Mallit ovat käytäntö: 22 FreeMarker-mallia keskitetysti hallittu, muokattavissa verkossa versionpalautuksella |
| Generaattorit "yhkäävät ja menettävät" käsinkirjoitetun logiikan | Marker-block -yhdistämismekanismi: käsinkirjoitettu kode säilytetään, vain generoidut alueet korvataan |
| Generoitu koodi epäluotettava vasta käännösaikaan asti | Muistin sisäinen käännöksen itsetarkistus (oikea `javac`), rakenteelliset sopimustarkistukset, diff-esikatselu levylle — mikään ei laskeudu levylle ellei se käänny |
| Uuden järjestelmän rakentaminen tyhjästä on aikaa vievää | Putki "rakenna järjestelmä yhdellä lauseella": luo DB → teline → generoi → pakkaa → rekisteröi valikot, täysin automatisoidusti |

---

## 4. Ominaisuudet yleiskatsaus

- **Taulukontuloa**: DDL-parsinta, suora tietokannan tuonti, erätulonti-ohjattu toiminto, automaattisesti johdettu sarakekonfiguraatio (ohjaukset / validointi / sanakirjat / suhteet).
- **Taulukkomuodot**: yksittäinen taulu, puutaulu (tree API + puuruudukko), master-detail (tallentaminen samassa tapahtumassa + yksityiskohtavälilehdet), moni-moneen yhdistystaulut.
- **Generoidut artefaktit**: Entity / Mapper / Service / Controller / DTO / VO + `api.js` + Vue-sivut + A4-tulostussivut + integraatiotestiluurungot.
- **Liiketoiminnan parannukset**: suhteiden avattavat luettelot, sanakirjatulostus, datan peittäminen, ainutlaatuisuustarkistukset, lomakkeen yhdistäminen, datan käyttöoikeudet, Excel tuonti/vienti, hyväksyntätyönkulku, maksu / tiedosto / mobiili ominaisuuspaketit.
- **Laatuportit**: muistin sisäinen käännöksen itsetarkistus (oikea `javac`), rakenteelliset sopimustarkistukset, oikeuksien johdonmukaisuustarkistukset, diff-esikatselu levylle, etupään artefaktien todellinen validointi.
- **Turvallinen laskeutuminen**: kirjoitus levylle + `.gen-backup` erävarmuuskopiot, marker-block -yhdistäminen käsinkirjoitetun koodin säilyttämiseksi, `gen_output` nelitilainen kirjanpito (luotu / yhdistetty / ohitettu / epäonnistunut), historiallinen palautus.
- **Monijärjestelmäeristys**: jokainen kohde projekti on "järjestelmäkonfiguraatio" (etu/takapään polut, paketinimet, gateway-etuliite, riippuvuusclasspath, generaatiokytkimen oletusarvot) — useita projekteja palvellaan rinnakkain.
- **AI-parannukset**: rakenna järjestelmä yhdellä lauseella (AI-mallinnus), siemen datan AI-parannus, taulukohtainen AI-suositettu konfiguraatio (diff-esikatselu + valittu soveltaminen).

---

## 5. Tyypilliset skenaariot

| Skenaario | Kuvaus |
| --- | --- |
| Puutaulu | Hierarkinen data kuten tuoteryhmät — tuottaa automaattisesti tree API:n, puuruudukon ja ylävalinnan avattavan luettelon |
| Yksittäisen taulun CRUD | Asiakkaat, tuotteet jne. — FK-avattavat luettelot + sanakirjatulostus + tuonti/vienti valmiina |
| Master-detail | Myyntitilaukset + tilausrivit — tallentaminen samassa tapahtumassa, yksityiskohtalaatikko kahdella välilehdellä (pääsivu / yksityiskohdat) |
| Vain luku / tilastot | Varastovirrat jne. — kirjoituskytkimet pois päältä, vain kysely ja vienti |
| Tulostusasiakirjat | Valitse "tulosta" kytkin tuottaaksesi A4-tulostussivun ja reitin, otsikko + yksityiskohtataulu |
| Yksi lause järjestelmän rakentamiseksi | Kuvaa liiketoiminta-alue — AI luo DB:n & taulut + telineen + täyden generoinnin + valikkorekisteröinnin yhdellä kertaa |

> Kaikissa skenaarioissa on ajettavia demoja (`demo_admin`-projekti) kuvakaappauksilla — katso `docs/典型场景操作指南-演示后台demo.md` (kiina).

---

## 6. Perustyönkulku

```
┌─────────────┐   ┌───────────────────┐   ┌──────────────────────────────────────────────────┐
│ Taulukontuloa │ → │ Kenttä/kytkinkonf. │ → │ Ykliksgeneroi (itsetarkistus→varmuuskopio→kirjoita→  │ → │ Kirjanpito · Palautus │
│              │   │                    │   │ käännä→valikko→reitti)                             │   │                      │
└─────────────┘   └───────────────────┘   └──────────────────────────────────────────────────┘
  DB-tuonti/DDL    ohjaukset/validointi     Laskeutuu levylle vasta kun kaikki laatuportit ohitettu;
                   /sanakirjat              käsinkirjoitettu koodi säilytetään
```

- **Diff-esikatselu**: generoidut artefaktit diffätään tiedosto kerrallaan verrattuna nykyiseen levytilaan; vahvistat ennen kuin mitään kirjoitetaan, välttääksesi tahattomat ylikirjoitukset.
- **Generointikirjanpito**: jokainen tiedosto tallentaa toiminnon, tavumäärän, MD5:n ja varmuuskopion sijainnin; koko erä voidaan palauttaa.

---

## 7. Rakenna järjestelmä yhdellä lauseella (Putki)

Korkean tason ominaisuus, joka kohdistuu "takapään rakentamiseen tyhjästä". Kun kuvaat liiketoiminta-alueen, putki etenee automaattisesti 5 vaiheessa:

| Vaihe | Merkitys |
| --- | --- |
| `CHECK` | Vahvistaa kohde projektin konfiguraation ja riippuvuusclasspathin |
| `WRITE` | Luo tietokannan & taulut, kirjoittaa telineen ja generoidut artefaktit |
| `COMPILE` | Takapää `mvn package` / etupään rakenne, muistin sisäinen käännöksen itsetarkistus |
| `MENU` | Tuottaa ja rekisteröi valikko-oikeudet (kaksi ulostuloa: artefakti SQL / sisäinen suora kirjoitus) |
| `ROUTE` | Rakentaa uudelleen etupään reittifragmentit |

Mikä tahansa vaiheen virhe keskeyttää välittömästi luettavan virheen avulla helppoa paikantamista varten.

---

## 8. Järjestelmäarkkitehtuuri

Etu- ja takapää eristetty, kaksi säilöä toimii yhdessä:

| Säilö | Rooli | Pino |
| --- | --- | --- |
| `codegen-server` | Takapää: generaatiomoottori, mallit, validointi, kirjanpito, putki | Java 21 · Spring Boot 3.2.5 · MyBatis-Plus 3.5.5 · FreeMarker · JWT · MySQL 8 · springdoc-openapi |
| `codegen-web` | Etupää: konsoli (taulukokonfig / mallit / kirjanpito / järjestelmähallinta) | Vue 2.7 · Element UI (platform console only; generated projects use Vue 3 + Element Plus + Vite) · axios · Vue Router (history mode) |

Takapään kerrokset:

```
controller/    API-kerros (Gen* generaatioketju / Sys* järjestelmähallinta / putki)
service/impl/  Toteutukset (generaatioketju, mallimoottori, yhdistäminen, validointi, putken suoritus)
util/          Mallimoottori, mallin kokoonpano, marker-block -yhdistäminen, itsetarkistuskääntäminen
config/        Tulostuskonfig, itsetarkistuskonfig, mallinsiemen
common/        Result / BaseEntity / poikkeukset / auditointi
resources/gen-templates/   22 FreeMarker-mallia (backend / frontend / shared / test ryhmät)
```

**Perusominaisuudet, jotka kohde projektin on tarjottava** (generaattori tuottaa vain liiketoimintakoodia; puuttuva perusta epäonnistuu hiljaisesti):

1. MyBatis-Plus sivutuslaajennus (`PaginationInnerInterceptor`)
2. Perusluokat kuten `Result` / `BaseEntity` / `PageQuery` (paketin etuliitteen on vastattava `root-package`)
3. Etupää `utils/request.js` funktiolla `toPageData` (muuntaa `Page{records,total}` muotoon `{list,total}`)
4. Riippuvuudet `springdoc-openapi-starter-webmvc-ui` (generoitu koodi käyttää `@Operation`) ja `poi-ooxml` (Excel)

---

## 9. Teknologiapino yleiskatsaus

| Ulottuvuus | Valinta |
| --- | --- |
| Takapään kieli / kehys | Java 21 / Spring Boot 3.2.5 |
| Pysyvyys | MyBatis-Plus 3.5.5 |
| Mallimoottori | FreeMarker (22 siemenmallia, verkkomuokkaus + versionpalautus) |
| Turvallisuus | JWT-todentaminen |
| Tietokanta | MySQL 8 |
| Etupää (generated projects) | Vue 3 + Element Plus + Vite |
| Etupää (platform console) | Vue 2.7 + Element UI |
| Paikallinen AI | qwen2.5-coder:7b (mallinnus / suositettu konfiguraatio / siemen datan parannus) |
| API-dokumentaatio | springdoc-openapi (Swagger UI) |

---

## 10. Nopea alku

### 1. Luo tietokanta (13 alustataulua + oletustili admin/admin123)

```bash
mysql -uroot -p -e "CREATE DATABASE gen_platform DEFAULT CHARSET utf8mb4;"
mysql -uroot -p gen_platform < docs/sql/V1.0__init.sql
```

### 2. Konfiguroi kohde projekti

Kopioi konfiguraatiomalli ja muokkaa paikallisiin polkuihin sopivaksi:

```bash
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
```

`application-local.yml` on poissuljettu `.gitignore`-tiedostossa eikä sitä commitoida. Tärkeimmät asetukset:

```yaml
gen:
  output:
    backend-root: /polku/kohteesi-projektiin      # artefaktien kirjoitusperusta
    frontend-root: /polku/kohteesi-projektiin
    frontend-path: demo-web                          # etupään alikansio monorepoissa
    backend-path: demo-server/src/main/java/com/demo
    package-name: com.demo
    root-package: com.demo                           # etuliite perusluokkien tuontiin artefakteissa
  selfcheck:
    classpath: /polku/kohteesi-projektiin/demo-lib/*
```

Vie itsetarkistus riippuvuuskansio näin:

```bash
cd your-target/demo-server
mvn dependency:copy-dependencies -DoutputDirectory=../demo-lib
```

### 3. Käynnistä takapää

```bash
mvn package -DskipTests
java -jar target/codegen-server.jar
```

Palvelin käyttää oletusarvoisesti porttia **8120**; API-dokumentaatio osoitteessa `/swagger-ui/index.html`.

### 4. Käynnistä etupää

```bash
cd ../codegen-web
npm install
npm run serve
```

Etupää käyttää oletusarvoisesti porttia **9530**, välittää `/dev-api` takapään porttiin 8120. Oletustili `admin / admin123`.

### 5. Tärkeät konfigurointikohteet

| Asetus | Kuvaus |
| --- | --- |
| `gen.output.*` | Artefaktien kirjoituspolut, paketinimet, moduulien kartoitus |
| `gen.selfcheck.classpath` | Riippuvuusclasspath muistin sisäiseen käännöksen itsetarkistukseen, tukee `dir/*` |
| `gen.menu.outlet` | `artifact` tuottaa vain valikon SQL:n & reittifragmentit; `internal` kirjoittaa myös alustan oman `sys_menu`-taulun |

---

## 11. Dokumentaatiokartta

| Asiakirja | Sisältö |
| --- | --- |
| `docs/代码生成器-操作手册.md` (kiina) | Asennus, 5 minuutin aloitus, taulukkonfig, erätulonti, mallinhallinta, kirjanpito, API-luettelo, täysi putki (kuvakaappauksilla) |
| `docs/典型场景操作指南-演示后台demo.md` (kiina) | 6 taulua jotka kattavat 5 tyypillistä skenaariota, ajettava demo ja todelliset kuvakaappaukset |
| `docs/项目介绍.md` | Projektin esittely asiakirja, sama lähde kuin tämä tiedosto |
| `docs/代码生成器-Vx.x-规划.md` | Versiosuunnitelmat ja omaisuusinventaariot V3.1 → V7.3 |
| `codegen-web/README.md` | Etupääkonsolin nopea aloitusviite |

---

## 12. Versiohistoria

| Versio | Teema / suunnitteludokumentti | Laskeutumiscommit |
| --- | --- | --- |
| V1.2 / V1.3 | Ykliksgenerointi / erä / palautus; diff-esikatselu & rakenne sync | — (vain `src/api/gen.js` kommenteissa) |
| V2.0 | Dynaamiset reitit (takapään toimittama valikkopuu) | — |
| V3.0 / V3.1 | Monijärjestelmäkirjanpito; monijärjestelmäluuppi + ensimmäiset automatisoidut testit | V3.1 (174 riviä) |
| V4.2 | Jäljitettävät, palautettavat generaatiotulokset (levykirjanpito) | V4.2 (292 riviä) |
| V4.3 | Malliregressio & laatuvarot | V4.3 (200 riviä) |
| V4.4 | Yksi-mestari-many-yksityiskohta, kaskadikirjoitus täydellisyys, mallikaistat | V4.4 (154 riviä) |
| V4.5 | A4-tulostusasiakirjat (nolla kolmannen osapuolen riippuvuutta) | V4.5 (127 riviä) |
| V5.0 | Yksi lause järjestelmän rakentamiseksi: putki + AI-mallinnus + telineperusta | — |
| V5.1 | DDL auditointisarakkeet automaattinen täydentäminen | V5.1 (100 riviä) |
| V5.2 | Putki siemendatan alustusaskel | V5.2 (107 riviä), 84ec8dd |
| V5.5 | Monimoduliprojektin generoinnin viimeistely | af73dd3 |
| V6.0 | Mikropalveluinfrastruktuuri (Nacos / Gateway / Feign, kolmas tila "micro") | V6.0 (111 riviä), 1deecbd |
| V6.1 | Activiti työnkulku kaksoismoottori | V6.1 (100 riviä), 02b671e |
| V6.2 | Artefaktien toimituspinta (CLI / deploy-artefaktit / konfiguraatioturvallisuus) | V6.2 (114 riviä), 02b671e |
| V6.3 | Maksuominaisuuspaketti (WeChat / Alipay + Mock) | V6.3 (104 riviä), 1c4ee6a, 22eede5 |
| V6.4 | Oikeudet & turvallisuusperusta (token persistenssi / BCrypt / API-oikeudet / kirjautumissuoja) | V6.4 (107 riviä), 007a202 |
| V6.5 | Mobiili uni-app (H5 + WeChat Mini Program) | V6.5 (105 riviä), 779ac41 |
| V6.6 | Tiedosto-ominaisuuspaketti | 98f3c09 |
| V6.7 | Artefaktitestin tehdasvastaanotto (test_enabled kolmipitoisuus + H2-luuranko) | V6.7 (134 riviä), 4e7d318 |
| V6.8 | Artefaktien ylläpidettävyys (dryRun / suojattu ohitus / tuotemerkin parametrisointi) | V6.8 (141 riviä), be6f858 |
| V6.9 | Alustadokumentointikeskus (takapääperusta, etupää valmis samassa erässä) | — |
| V6.10 | Alustan havaittavuus: Actuator + muistin sisäinen metrinen ikkuna + upotettu monitorsivu | — |
| V7.0 | AI sivu & valikkosuositukset (preview / apply) | V7.0 (94 riviä), 45f2670 |
| V7.1 | Siemendatan AI-parannus (AI hallitsee semantiikkaa, säännöt hallitsevat rakennetta) | V7.1 (42 riviä), 5ca6e72 |
| V7.2 | SQL-toimitusobjektit kirjoitettu kohteeseen `db/` putken onnistuneen jälkeen | eebff88 |
| **V7.3** | **Toimitusluotettavuus: itsetarkistus käännetyt artefaktitestit / yhtenäinen SQL-toimitusulostulo / taulukohtaiset AI-suositukset** | **V7.3 (138 riviä)** |
| **V7.4** | Toistettava toimitus: deployoitavissa tyhjästä tietokannasta, jokainen commit taattu ajettavaksi | c306e29 |
| **V7.5** | Projektin kieliasetukset: 206 kielen luettelo / oletuskieli / käytössä olevat kielet, lang- ja dir-kenttien lisäys generoituihin tiedostoihin | 7a9afa0 + abac56d |
| **V8.0** | Koko sivun i18n: 206 kielen kehys (8 ammattimaisesti käännetty), kaksiraiteinen i18n OFF zero-diff-sopimuksella | 9e5dd57 → 7d57aea |
| **V8.1** | Laadun vahvistus: offline-sopimustesti (9 tilaa, OFF zero-diff) + i18n-core-yksikkötestit + CI-portti + rehellinen README-jako (kehys 206 / käännetty 8) + check-locale-keys.mjs | 93a12d5 + e49330b |
| **V9.0** | Generoidut artefaktit päivitetty Vue 3 + Element Plus + Viteen; ajonaikaisesti todennettu (40/40 assertiota, onnistunut vite build, 14 kuvakaappausta incl. ar-SA RTL); 3 ajonaikaista virhettä korjattu | 93a12d5 + e49330b  |
| **V9.1** | **Ylläpidettävyyden refaktorointi · `GenScaffoldServiceImpl` 5,072 → 931 lines / 8 Writers; generated output byte-identical (new vs old jar: 119 + 62 files, `diff -r` empty); 312/312 tests; offline i18n contract 9/9** | 654b8e0 → b0d081e  |
| **V9.2** | **Testikeskus & varmennuskeskus · Test Center (7 tables: env/suite/case/dataset/run/result/schedule) + Verification Center (tc_run/tc_case_result/tc_artifact, 9 suites S1-S9, single-run 409 lock, `codegen.testcenter/v1`); 373/373 tests; 206/206 locales; output byte-identical** | V9.2 release, **nykyinen versio** |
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
| **V9.18** | **Generoinnin laatu ja ylläpidettävyys: mallien vaikutusanalyysi ja child_save_mode (0 = täysi korvaus, 1 = kolmitieyhdistäminen; mode 0 tavuittain identtinen) sekä S8-kuvat ja S9-hakemistodiff varmennuskeskuksessa ja CI-portissa.** | a5f5b10 |
| **V9.19** | **Mallinnus suuressa mittakaavassa: erätetty DDL confirmissa (oletus 50, 7 yksikkötestiä), i18n-kattavuus 12 kieltä × 60 avainta 100 %:iin (neljä uutta käännöstä) ja mallimarkkinan prototyyppi ulkoisella hakemistolla sekä ZIP/JSON-tuonnilla ja -viennillä.** | 0863a1f |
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

> **V6.10 Alustan havaittavuus**: integroi Actuator + Micrometer, näyttelee joka 5. sekunti muistin sisäiseen rengaspuskuriin (30 minuutin ikkuna), sekä uusi upotettu "Järjestelmävalvonta"-sivu — takapään `/monitor/*` aggregointi API-rajapinnat + etupään ECharts-paneelit. Vain `health/info/metrics` päätepisteet ovat sallittujen listalla; `/actuator/health` on vapaa tokeneista kun taas `metrics` jne. vaativat todennuksen; `env/beans/heapdump/threaddump/loggers` ei koskaan paljasteta. Näyteikkuna on vain prosessikohtainen, menetetään uudelleenkäynnistyksessä, eikä sitä jaeta instanssien välillä. Katso `docs/可观测性说明.md` (kiina) lisätietoja varten.

## 13. Projektin tila

- Nykyinen suunniteltu versiolinja on saavuttanut **V9.8** (ominaisuudet jatkavat iterointia: AI-mallinnus, siemendatan parannus, ominaisuuspakettijärjestelmä jne.).
- Mukana oleva demo-projekti `demo_admin` (takapää 8140 / etupää 9040) kattaa puun / CRUD:n / master-detail:n / vain luku / tulostus skenaariot ja toimii itsenäisesti verifiointia varten.
- Molemmat säilöt isännöidään Giteessä: `https://gitee.com/hustxiayuhong/CodeGen.git`

---

## 14. Tekijä & tuki

- **Tekijä**: kiinalainen ohjelmoija (itsenäinen kehittäjä)
- **Sähköposti**: `hustxiayuhong@126.com`
- **Tekninen tuki**: kirjoita sähköpostisi **kiinaksi**, mukaan lukien ongelman kuvaus, ajoympäristö (JDK / MySQL / versio) ja toistettavuusvaiheet

> Luen ja vastaan jokaiseen sähköpostiin. Vikatilanteet, ominaisuuspyynnöt ja yhteistyöehdotukset ovat kaikki tervetulleita.

---

## 15. Vertailu samankaltaisiin työkaluihin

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
