# Majiang · Генератор кода (CodeGen) — обзор проекта

**Live demo:** [hustxia.github.io/majiang-codegen](https://hustxia.github.io/majiang-codegen/) · **Source:** [github.com/hustxia/majiang-codegen](https://github.com/hustxia/majiang-codegen)

[![verify](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml) [![License: Apache-2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)


<details>
<summary>All languages / 全部语言（48）</summary>

> Languages: [简体中文](README_ZH.md) · [繁體中文](README_ZH_TW.md) · [English](README.md) · [日本語](README_JA.md) · [한국어](README_KO.md) · [Türkçe](README_TR.md) · **Русский** · [Tiếng Việt](README_VI.md) · [ไทย](README_TH.md) · [Deutsch](README_DE.md) · [Español](README_ES.md) · [Français](README_FR.md) · [Українська](README_UK.md) · [Polski](README_PL.md) · [Português (Brasil)](README_PT_BR.md) · [Português](README_PT.md) · [العربية](README_AR.md) · [فارسی](README_FA.md) · [Bahasa Indonesia](README_ID.md) · [Italiano](README_IT.md) · [Ελληνικά](README_EL.md) · [മലയാളം](README_ML.md) · [Roman Urdu](README_UR_ROMA.md) · [اردو](README_UR.md) · [Română](README_RO.md) · [Български](README_BG.md) · [हिन्दी](README_HI.md) · [বাংলা](README_BN.md) · [Nederlands](README_NL.md) · [Svenska](README_SV.md) · [Dansk](README_DA.md) · [Suomi](README_FI.md) · [Norsk](README_NO.md) · [Čeština](README_CS.md) · [Magyar](README_HU.md) · [Hrvatski](README_HR.md) · [Slovenčina](README_SK.md) · [Slovenščina](README_SL.md) · [Eesti](README_ET.md) · [עברית](README_HE.md) · [தமிழ்](README_TA.md) · [తెలుగు](README_TE.md) · [မြန်မာ](README_MY.md) · [ខ្មែរ](README_KM.md) · [Filipino](README_TL.md) · [Kiswahili](README_SW.md) · [Հայերեն](README_HY.md) · [ქართული](README_KA.md)

</details>


<details>
<summary>All languages / 全部语言（48）</summary>

> Языки: [中文](README_ZH.md) · [English](README.md) · [日本語](README_JA.md) · [Português](README_PT.md) · [Español](README_ES.md) · [한국어](README_KO.md) · [Français](README_FR.md) · [Deutsch](README_DE.md) · [हिन्दी](README_HI.md) · [العربية](README_AR.md) · [বাংলা](README_BN.md) · **Русский** · [اردو](README_UR.md)

</details>


> Мультипроектный генератор кода для **Spring Boot + Vue**: отправной точкой служит структура таблиц базы данных, а на выходе получается **компилируемый, работоспособный бизнес-код бэкенда и фронтенда с меню и правами доступа**, вместе с полным циклом поставки — запись на диск, резервное копирование, ведение реестра и откат.

---
Адрес GitHub: https://github.com/hustxia/majiang-codegen


## 1. Что это такое

CodeGen — это «кодовая фабрика, управляемая таблицами». Достаточно подключить бизнес-таблицы (импорт из БД или вставка DDL), настроить поля и флаги генерации, нажать «Сгенерировать» — и система создаст за вас бэкендные Entity/Mapper/Service/Controller/DTO/VO, фронтендные `api.js` и страницы Vue, меню и маршруты, а также страницы печати A4 и каркасы интеграционных тестов, и безопасно запишет всё это в ваш целевой проект.

Он не просто «выплёвывает код», а представляет собой **конвейер поставки с контролем качества и возможностью отката**:

```
Приём таблиц (импорт из БД / DDL)
   → Настройка полей и флагов генерации (включая AI-рекомендации)
      → Генерация в один клик: самопроверка → резервная копия → запись на диск → компиляция/проверка → регистрация меню → перестройка маршрутов
         → Ведение реестра → возможность отката
```

---

## 2. Кто пользователи и как они используют платформу
| Пользователь | Типичная потребность | Путь, предлагаемый платформой |
| --- | --- | --- |
| Бэкенд-разработчик | Есть набор таблиц (или DDL) и нужно быстро поднять CRUD | Страница конфигурации таблиц: импорт → настройка полей → генерация в один клик |
| Фулстек / независимый разработчик | Хочется с нуля поднять целую систему (с логином, правами, словарями) | Страница конвейера: создание системы одной фразой |
| Руководитель команды | Хочет унифицировать стиль кода, стандарты и структуру каталогов | Управление системой: одна система = одна конфигурация вывода, пакетное применение |
| Сопровождающий платформы | Хочет менять шаблоны, не трогая код | Управление шаблонами: онлайн-редактирование, сохранение вступает в силу сразу, поддерживается исторический откат |

## 3. Какие проблемы решает

| Проблема | Что делает CodeGen |
| --- | --- |
| Ад повторяющегося CRUD: для каждой таблицы приходится вручную писать гору шаблонного кода | Флаги на уровне таблицы одним кликом создают полный бэкенд и фронтенд, включая CRUD, пагинацию, валидацию, импорт и экспорт |
| Поля и интерфейсы фронтенда и бэкенда не совпадают, интеграция требует бесконечных правок | Одна и та же метаинформация таблицы управляет и бэкендными API, и страницами фронтенда — нулевое расхождение семантики полей |
| Командные стандарты трудно унифицировать, у каждого свой стиль | Шаблон и есть стандарт: 22 шаблона FreeMarker централизованно управляются, поддерживают онлайн-редактирование и откат версий |
| Генератор «перезаписывает и теряет» написанную вручную логику | Механизм слияния по маркерным блокам: рукописный код сохраняется, заменяются только генерируемые области |
| Сгенерированному коду нет доверия, проблемы всплывают только на компиляции | Самопроверка компиляцией в памяти (настоящий `javac`), проверка структурных контрактов, предварительный diff по диску — без успешной компиляции запись на диск не выполняется |
| Развёртывание каркаса новой системы с нуля отнимает много времени | Конвейер «система одной фразой»: создание БД → каркас → генерация → сборка → регистрация меню, всё автоматически |

---

## 4. Обзор ключевых возможностей

- **Приём таблиц**: разбор DDL, прямое подключение и импорт таблиц из БД, мастер пакетного подключения, автоматический вывод конфигурации колонок (контролы / валидация / словари / связи).
- **Формы таблиц**: одиночная таблица, древовидная таблица (tree-API + дерево-таблица), мастер-деталь (сохранение в одной транзакции + вкладки деталей), промежуточные таблицы «многие ко многим».
- **Генерируемые артефакты**: Entity / Mapper / Service / Controller / DTO / VO + `api.js` + страницы Vue + страницы печати A4 + каркасы интеграционных тестов.
- **Бизнес-расширения**: выпадающие списки связей, перевод по словарям, маскирование данных, проверка уникальности, связывание полей формы, права на данные, импорт и экспорт Excel, процесс согласования, пакеты возможностей «платежи / файлы / мобильные».
- **Контроль качества**: самопроверка компиляцией в памяти (настоящий `javac`), проверка структурных контрактов, проверка согласованности прав, предварительный diff по диску, реальная валидация фронтендных артефактов.
- **Безопасная запись**: запись на диск + пакетные резервные копии `.gen-backup`, слияние по маркерным блокам с сохранением рукописного кода, четырёхсостояточный реестр `gen_output` (создан / объединён / пропущен / ошибка), откат к истории.
- **Изоляция нескольких систем**: каждый целевой проект — это «конфигурация системы» (пути бэкенда и фронтенда, имена пакетов, префикс шлюза, classpath зависимостей, значения по умолчанию флагов генерации); можно параллельно обслуживать несколько проектов.
- **AI-расширения**: система одной фразой (AI-моделирование), AI-обогащение seed-данных, AI-рекомендации конфигурации на уровне таблицы (предпросмотр diff + применение по галочкам).

---

## 5. Типичные сценарии

| Сценарий | Описание |
| --- | --- |
| Древовидная таблица | Иерархические данные, например категории товаров: автоматически создаются tree-API, дерево-таблица и выпадающий выбор родителя |
| CRUD одной таблицы | Клиенты, товары и т. п.: выпадающий список по внешнему ключу + перевод по словарю + импорт/экспорт «из коробки» |
| Мастер-деталь | Заказ на продажу + строки заказа: сохранение в одной транзакции, в панели деталей две вкладки (данные мастера / детали) |
| Только чтение / статистика | Движения склада и т. п.: флаги изменения выключены, остаются только запросы и экспорт |
| Печатные документы | Включение флага «печать» создаёт страницу печати A4 и маршрут, поддерживается шапка + таблица деталей |
| Система одной фразой | Описание бизнес-домена: AI создаёт БД и таблицы + каркас + полная генерация + регистрация меню — всё за один проход |

> Для всех перечисленных сценариев есть работающие демонстрации (проект `demo_admin`) и скриншоты — см. `docs/典型场景操作指南-演示后台demo.md` (китайский).

---

## 6. Основной рабочий процесс

```
┌──────────────┐   ┌────────────────────┐   ┌──────────────────────────────────┐
│ Приём таблиц │ → │ Настройка полей и  │ → │ Генерация в один клик:           │
│              │   │ флагов генерации   │   │ самопроверка → бэкап → запись    │
│              │   │                    │   │ → компиляция → меню → маршруты   │
└──────────────┘   └────────────────────┘   └──────────────────────────────────┘
  Импорт БД / DDL    контролы/валидация/      Запись на диск только после
                     словари                 прохождения всех проверок;
                                             рукописный код сохраняется
```

- **Предпросмотр различий**: каждый сгенерированный артефакт сравнивается файл за файлом с текущим состоянием диска; запись выполняется только после подтверждения, что исключает случайную перезапись.
- **Реестр генерации**: для каждого файла фиксируются действие, размер в байтах, MD5 и место резервной копии; пакет можно откатить целиком.

---

## 7. Система одной фразой (Pipeline)

Высокоуровневая возможность для «поднять бэкенд с нуля». После описания бизнес-домена конвейер автоматически проходит 5 стадий:

| Стадия | Смысл |
| --- | --- |
| `CHECK` | Проверка конфигурации целевого проекта и classpath зависимостей |
| `WRITE` | Создание БД и таблиц, запись каркаса и сгенерированных артефактов |
| `COMPILE` | Бэкенд `mvn package` / сборка фронтенда, самопроверка компиляцией в памяти |
| `MENU` | Формирование и регистрация прав меню (два выхода: SQL-артефакт / прямая запись через `internal`) |
| `ROUTE` | Перестройка фрагментов маршрутов фронтенда |

Сбой на любой стадии немедленно прерывает процесс и выдаёт читаемую ошибку для быстрой локализации.

---

## 8. Архитектура системы

Фронтенд и бэкенд разделены, два репозитория работают совместно:

| Репозиторий | Роль | Технологии |
| --- | --- | --- |
| `codegen-server` | Бэкенд: движок генерации, шаблоны, валидация, реестр, конвейер | Java 21 · Spring Boot 3.2.5 · MyBatis-Plus 3.5.5 · FreeMarker · JWT · MySQL 8 · springdoc-openapi |
| `codegen-web` | Фронтенд: консоль (конфигурация таблиц / шаблоны / реестр / управление системой) | Vue 2.7 · Element UI (platform console only; generated projects use Vue 3 + Element Plus + Vite) · axios · Vue Router (history) |

Слои бэкенда:

```
controller/    Слой API (цепочка генерации Gen* / управление системой Sys* / конвейер)
service/impl/  Основные реализации (цепочка генерации, движок шаблонов, слияние, валидация, выполнение конвейера)
util/          Движок шаблонов, сборка модели, слияние по маркерным блокам, самопроверка компиляцией
config/        Конфигурация вывода, конфигурация самопроверки, инициализатор шаблонов
common/        Result / BaseEntity / исключения / аудит
resources/gen-templates/   22 шаблона FreeMarker (группы backend / frontend / shared / test)
```

**Базовые возможности, которые обязателен целевой проект** (генератор создаёт только бизнес-код; при отсутствии базы отказ происходит молча):

1. Плагин пагинации MyBatis-Plus (`PaginationInnerInterceptor`)
2. Базовые классы `Result` / `BaseEntity` / `PageQuery` и т. п. (префикс пакета должен совпадать с `root-package`)
3. `toPageData` во фронтендном `utils/request.js` (преобразует `Page{records,total}` в `{list,total}`)
4. Зависимости `springdoc-openapi-starter-webmvc-ui` (в артефактах используется `@Operation`) и `poi-ooxml` (Excel)

---

## 9. Технологический стек

| Аспект | Выбор |
| --- | --- |
| Язык / фреймворк бэкенда | Java 21 / Spring Boot 3.2.5 |
| Слой персистентности | MyBatis-Plus 3.5.5 |
| Движок шаблонов | FreeMarker (22 seed-шаблона, онлайн-редактирование + откат версий) |
| Безопасность | Аутентификация JWT |
| База данных | MySQL 8 |
| Фронтенд (generated projects) | Vue 3 + Element Plus + Vite |
| Фронтенд (platform console) | Vue 2.7 + Element UI |
| Локальный AI | qwen2.5-coder:7b (моделирование / рекомендации конфигурации / обогащение seed-данных) |
| Документация API | springdoc-openapi (Swagger UI) |

---

## 10. Быстрый старт

### 1. Создание базы данных (13 таблиц платформы + учётная запись по умолчанию admin/admin123)

```bash
mysql -uroot -p -e "CREATE DATABASE gen_platform DEFAULT CHARSET utf8mb4;"
mysql -uroot -p gen_platform < docs/sql/V1.0__init.sql
```

### 2. Настройка целевого проекта

Скопируйте шаблон конфигурации и измените пути под свою машину:

```bash
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
```

`application-local.yml` исключён в `.gitignore` и не попадёт в коммит. Основные параметры:

```yaml
gen:
  output:
    backend-root: /path/to/your-target-project      # база записи артефактов на диск
    frontend-root: /path/to/your-target-project
    frontend-path: demo-web                          # подкаталог фронтенда в monorepo
    backend-path: demo-server/src/main/java/com/demo
    package-name: com.demo
    root-package: com.demo                           # префикс импорта базовых классов в артефактах
  selfcheck:
    classpath: /path/to/your-target-project/demo-lib/*
```

Каталог зависимостей для самопроверки выгружается так:

```bash
cd your-target/demo-server
mvn dependency:copy-dependencies -DoutputDirectory=../demo-lib
```

### 3. Запуск бэкенда

```bash
mvn package -DskipTests
java -jar target/codegen-server.jar
```

По умолчанию сервис слушает порт **8120**, документация API — `/swagger-ui/index.html`.

### 4. Запуск фронтенда

```bash
cd ../codegen-web
npm install
npm run serve
```

По умолчанию фронтенд слушает порт **9530**, запросы `/dev-api` проксируются на бэкенд 8120. Учётная запись по умолчанию `admin / admin123`.

### 5. Ключевые параметры конфигурации

| Параметр | Описание |
| --- | --- |
| `gen.output.*` | Пути записи артефактов, имена пакетов, сопоставление модулей |
| `gen.selfcheck.classpath` | Classpath зависимостей для компиляции в памяти при самопроверке, поддерживает `dir/*` |
| `gen.menu.outlet` | `artifact` — только SQL меню и фрагменты маршрутов; `internal` — дополнительно запись в собственную `sys_menu` платформы |

---

## 11. Навигация по документации

| Документ | Содержание |
| --- | --- |
| `docs/代码生成器-操作手册.md` (китайский) | Развёртывание, старт за пять минут, конфигурация таблиц, пакетное подключение, управление шаблонами, реестр, каталог API, полный процесс конвейера (со скриншотами) |
| `docs/典型场景操作指南-演示后台demo.md` (китайский) | 6 таблиц, покрывающих 5 типовых сценариев, с работающей демонстрацией и скриншотами реальных прогонов |
| `docs/项目介绍.md` (китайский) | Документ с описанием проекта, тот же источник, что и эта статья |
| `docs/代码生成器-Vx.x-规划.md` (китайский) | Планы версий и перечень функций от V3.1 → V7.3 |
| `codegen-web/README.md` | Краткое руководство по консоли фронтенда |

---

## 12. История версий

| Версия | Тема версии / документ плана | Коммит реализации |
| --- | --- | --- |
| V1.2 / V1.3 | Генерация в один клик / пакетная обработка / откат; предпросмотр diff и синхронизация структуры | — (только в комментариях `src/api/gen.js`) |
| V2.0 | Динамические маршруты (дерево меню, отдаваемое бэкендом) | — |
| V3.0 / V3.1 | Мультисистемный реестр; замкнутый цикл для нескольких систем + первые автотесты | V3.1 (174 строки) |
| V4.2 | Прослеживаемые и откатываемые результаты генерации (реестр записи на диск) | V4.2 (292 строки) |
| V4.3 | Регрессия шаблонов и защитные барьеры качества | V4.3 (200 строк) |
| V4.4 | Один мастер и много деталей, полнота каскадной записи, разделение шаблонов по потокам | V4.4 (154 строки) |
| V4.5 | Печатные документы A4 (без сторонних зависимостей) | V4.5 (127 строк) |
| V5.0 | Система одной фразой: конвейер + AI-моделирование + основа каркаса | — |
| V5.1 | Автоматическое дополнение аудит-колонок в DDL | V5.1 (100 строк) |
| V5.2 | Шаг инициализации seed-данных в конвейере | V5.2 (107 строк), 84ec8dd |
| V5.5 | Завершение генерации многомодульных проектов | af73dd3 |
| V6.0 | Инфраструктура микросервисов (Nacos / Gateway / Feign, третье состояние micro) | V6.0 (111 строк), 1deecbd |
| V6.1 | Двухдвижковый workflow Activiti | V6.1 (100 строк), 02b671e |
| V6.2 | Поверхность поставки артефактов (CLI / артефакты развёртывания / безопасность конфигурации) | V6.2 (114 строк), 02b671e |
| V6.3 | Пакет возможностей платежей (WeChat / Alipay + Mock) | V6.3 (104 строки), 1c4ee6a, 22eede5 |
| V6.4 | Базовый уровень безопасности прав (персистентность токена / BCrypt / права на API / защита входа) | V6.4 (107 строк), 007a202 |
| V6.5 | Мобильный uni-app (H5 + мини-программа WeChat) | V6.5 (105 строк), 779ac41 |
| V6.6 | Пакет файловых возможностей | 98f3c09 |
| V6.7 | Заводские приёмочные тесты артефактов (трёхсостояние `test_enabled` + каркас H2) | V6.7 (134 строки), 4e7d318 |
| V6.8 | Поддерживаемость артефактов (dryRun / пропуск защищённых файлов / параметризация бренда) | V6.8 (141 строка), be6f858 |
| V6.9 | Центр документации платформы (основа бэкенда, фронтенд завершается в том же пакете) | — |
| V6.10 | Наблюдаемость платформы: Actuator + окно метрик в памяти + встроенная страница мониторинга | — |
| V7.0 | AI-рекомендации страниц и меню (preview / apply) | V7.0 (94 строки), 45f2670 |
| V7.1 | AI-обогащение seed-данных (AI отвечает за семантику, правила — за структуру) | V7.1 (42 строки), 5ca6e72 |
| V7.2 | Запись SQL-артефактов в `db/` после успешного конвейера | eebff88 |
| **V7.3** | **Достоверность поставки: тесты самопроверки скомпилированных артефактов / единый выход SQL-поставки / AI-рекомендации на уровне таблицы** | **V7.3 (138 строк)** |
| **V7.4** | **Повторяемая поставка: развёртывание на пустой базе, гарантия работоспособности при каждом коммите** | c306e29 |
| **V7.5** | Языковая конфигурация проекта: список 206 языков / язык по умолчанию / включённые языки, вставка lang и dir в генерируемые файлы | 7a9afa0 + abac56d |
| **V8.0** | Полностраничная i18n: каркас на 206 языков (8 переведены профессионально), двухконтурная i18n с контрактом нулевой разницы при OFF | 9e5dd57 → 7d57aea |
| **V8.1** | Укрепление качества: офлайн-стенд контракта (9 режимов, нулевая разница OFF) + юнит-тесты i18n-core + CI-шлюз + честное разделение в README (каркас 206 / переведено 8) + check-locale-keys.mjs | 93a12d5 + e49330b |
| **V9.0** | Генерируемые артефакты переведены на Vue 3 + Element Plus + Vite; проверено в рантайме (40/40 проверок, успешный vite build, 14 скриншотов вкл. ar-SA RTL); исправлены 3 рантайм-дефекта | 93a12d5 + e49330b  |
| **V9.1** | **Рефакторинг ради удобства сопровождения · `GenScaffoldServiceImpl` 5,072 → 931 lines / 8 Writers; generated output byte-identical (new vs old jar: 119 + 62 files, `diff -r` empty); 312/312 tests; offline i18n contract 9/9** | 654b8e0 → b0d081e  |
| **V9.2** | **Центр тестирования и центр проверок · Test Center (7 tables: env/suite/case/dataset/run/result/schedule) + Verification Center (tc_run/tc_case_result/tc_artifact, 9 suites S1-S9, single-run 409 lock, `codegen.testcenter/v1`); 373/373 tests; 206/206 locales; output byte-identical** | V9.2 release, **текущая версия** |
| **V9.3** | **Generated-artifact runtime fixes (3 Vue2 leftovers in templates broke V9.0 pages) + verification hub frontend integration + end-to-end one-sentence system run (self-check / subprocess paths / frontend startup / rerun cleanup); version-history source of truth synced to V9.3 across 96 multilingual docs** | 52f3bab / 8dabbd1 / 85e279c |
| **V9.4** | **One-sentence system staged confirmation: recommend (AI) -> edit/preview (same-source DDL, read-only) -> confirm (draft/DB) with per-stage gates; DDL preview shares the exact buildDdl assembler with DB execution so what you preview is what you get** | b3f0587 (incl. leftover intake) |
| **V9.5** | **AI table recommendation with human confirmation at `/gen/ai-build`: AI recommends table structures -> editable -> same-source DDL preview -> confirm to draft/DB; supplement mode diffs against the target system's existing tables with server-side hard dedup** | 570f6fc + 3104317 |
| **V9.6** | **Batched AI modeling jobs for large/huge systems: gen_ai_build_job + gen_ai_build_batch tables, conditional-update claim scheduler (2s tick, multi-worker, multi-instance safe), timeout reclaim & retry (900s / 2 retries), frontend 2s polling with per-batch progress; measured 11 batches / 70 tables / 8s (stub, 4 workers); pipeline-no collision fixed (4-digit seq + uk_no retry)** | 5a2bcac + ecbe2ba |
| **V9.7** | **Fast table creation: two-phase skeleton generation (AI lists table/comment/column names only; types & PKs filled by naming-semantics rules in TableSkeletonExpander — real-model measured 3m13s -> 54s, ~3.6x) + industry template library (e-commerce / ERP / CRM / CMS JSON packs, clone via the same assemblePlan funnel as AI, second-level, zero AI)** | d38ba7c + fd2440c |
| **V9.8** | **Multi-pipeline concurrent runs: PipelineRunGate (global max-running cap + same-project mutual exclusion; cross-system parallel safe) replacing the old single-thread executor + global AtomicBoolean; startup recovery marks orphaned `running` pipelines as failed after restart (real incident fixed); 462/462 tests green** | 157f5ca + 07e8607, **current** |
| **V9.9** | **Библиотека отраслевых шаблонов расширена до 250+ пакетов / 19 категорий / 2100+ таблиц: переиспользуемые доменные блоки + скрипт генерации; список стал лёгким (без деталей таблиц), детали по запросу, фильтр по категориям и поиск; 464/464 тестов зелёные** | pending, **current** |
| **V9.10** | **Расширение полей отраслевых шаблонов: 2191 таблица дополнена бизнес-полями по семантике таблицы (код / номер документа / сумма / контакт / период / содержание / сортировка / статус / примечание), в среднем 6,12 → 7,87 столбцов на таблицу, покрытие статуса 100 % / примечания 96 % / кода 82 %; семантические группы эквивалентности предотвращают дублирование столбцов; исправлен конфликт create_time со служебным столбцом в таблицах рецептов; 465/465 тестов зелёные** | pending, **current** |
| **V9.11** | **Отраслевые шаблоны превращены в полные системы: +15 общих таблиц платформы (согласование, вложения, журнал, задачи, сообщения, справочник, настройки) + 10–15 отраслевых таблиц на категорию (19 категорий, 248 таблиц). Каждый шаблон теперь содержит 29–45 таблиц (в среднем 34,8 против 8,6) и 10–20 столбцов на таблицу (в среднем 14,25 против 7,87); семантическое обогащение полей с учётом вспомогательных таблиц; 466/466 тестов зелёные** | pending, **current** |
| **V9.12** | **Dedicated smart-village template: village_affairs (85 tables / 1414 columns) covering household registration, land rights, three-asset management, party governance, three-affairs disclosure, convenience services, human settlement and sentiment analytics; dedicated generator script with Chinese column-comment dictionary, idempotent and audit-safe; generic deepening scripts skip dedicated templates; 467/467 tests green** | pending, **current** |
| **V9.13** | **Smart-village system hardening: replan menu into 12 business domains (replacing 'Other/66 pages'); seed data for 28 tables (98 menus, 5 users, household/land/asset/party/service/flow data, all interlinked); full approval flow verified end-to-end (submit 0-1, approve 1-2, reject 1-3). Fixed two generator defects: flow tables sys_flow_def/sys_flow_task id missing AUTO_INCREMENT (submit 500), auth filter not injecting userId (approve 403, audit create_by null); 3 anti-regression tests, 468/468 green** | 049027a, **current** |
| **V9.14** | **Smart-village UI & data hardening: Chinese field labels (52 foreign-key comments fixed at source + 129 page labels synced), 12 business-domain menu icons, real-time dashboard stats (DashboardController whitelist COUNT + 12 stat cards), demo data for all 90 business tables (100% coverage, real foreign-key links). Fixed 3 script-level pitfalls (invalid Map icon, date-rule misfire, English-token comments); 3 new contract tests, 474/474 green** | 039ae7e, **current** |
| **V9.15** | **Пакет функций визуализации данных (универсальный / независимый от домена): трёхсостоятельный переключатель chart_enabled (NULL/0=выкл, 1=вкл; при выкл вывод побайтово идентичен); GenChartDeriver выводит круговую/линейную/столбчатую/шкалу диаграммы исключительно из метаданных колонок, без доменных ключевых слов; для каждой таблицы endpoint агрегации /{module}/stats с whitelist полей на этапе генерации против SQL-инъекций; компонент ChartCard на ECharts + дашборд по нескольким таблицам, цвета серий следуют --app-primary; 486/486 тестов зелёные, 64 сгенерированных StatsController скомпилированы, 4 типа диаграмм отрисованы в реальном браузере с 0 ошибок консоли** | 69d5a06 (web 5097231), **current** |
| **V9.16** | **Try-it-in-minutes and demo experience: a multi-stage Dockerfile plus docker-compose (MySQL 8 healthcheck + codegen-server), 33 numerically ordered init scripts under scripts/docker/init (fixing the V9.15/V6.10 lexicographic pitfall), and the built-in V1.0 admin/admin123 seed so no extra seeding step is needed. A new H2 in-memory demo mode ships application-h2.yml (MODE=MySQL, 34 scripts in numeric order) with a SQL converter handling stored procedures and dynamic DDL; known limit: direct DB import and dictionary probing via information_schema are incomplete under H2. The showcase page converts 8 images from PNG to WebP (877KB to 332KB, 38%) with lazy loading and an analytics placeholder, and docs/quick-start-docker.md completes the path.** | d1ca428 |
| **V9.17** | **Capability-pack depth completion: five agents worked in parallel on payment, workflow, printing, security and uniqueness validation. Payment adds JSAPI/H5 ordering, refund result queries and pay_code table-level binding; workflow adds an SVG node progress chart, countersign/delegation and a lightweight process designer; printing supports print_title, landscape, RMB amount in words and CODE128 barcodes (QR placeholder); security adds API rate limiting, data-scope loading with a config page, password policy and kick notices; uniqueness validation aligns the 400 assertion between front and back end. Template-side contracts stay byte-identical to the V6.3/V4.5 baselines when switches are off, with V917PrintEnhanceTest, PayRefundContractTest and V917UniquenessAlignTemplateTest added; follow-up 6a83e79 regenerated Docker init No.35 and the H2 conversion script.** | 88da5ad, 6a83e79 |
| **V9.18** | **Качество генерации и сопровождаемость: предпросмотр влияния шаблонов и child_save_mode (0 = полная замена, 1 = трёхстороннее слияние; mode 0 — побайтово идентично), а также снимки S8 и diff S9 в центре верификации с CI-гейтом.** | a5f5b10 |
| **V9.19** | **Масштабное моделирование: пакетный DDL при confirm (по умолчанию 50, 7 модульных тестов), покрытие i18n 12 языков × 60 ключей на 100 % (четыре новых перевода) и прототип рынка шаблонов с внешним каталогом и импортом/экспортом ZIP/JSON.** | 0863a1f |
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

> **V6.10 Наблюдаемость платформы**: подключены Actuator + Micrometer, выборка каждые 5 секунд пишется в кольцевой буфер в памяти (окно 30 минут), добавлена встроенная страница «Системный монитор» — агрегирующие API бэкенда `/monitor/*` + панели ECharts на фронтенде. Из эндпоинтов в белый список включены только `health/info/metrics`: `/actuator/health` доступен без токена, для `metrics` и других требуется аутентификация; `env/beans/heapdump/threaddump/loggers` не раскрываются никогда. Окно выборки существует только внутри процесса, теряется при перезапуске и не разделяется между экземплярами. Подробнее см. `docs/可观测性说明.md` (китайский).

## 13. Состояние проекта

- Текущая плановая линейка версий достигла **V9.8**, возможности продолжают развиваться (AI-моделирование, обогащение seed-данных, система пакетов возможностей и т. д.).
- Подготовлен сопровождающий демонстрационный проект `demo_admin` (бэкенд 8140 / фронтенд 9040), покрывающий все сценарии: дерево / CRUD / мастер-деталь / только чтение / печать; запускается автономно для проверки.
- Оба репозитория размещены на Gitee: `https://gitee.com/hustxiayuhong/CodeGen.git`

---

## 14. Автор и техническая поддержка

- **Автор**: китайский программист (независимый разработчик)
- **E-mail**: `hustxiayuhong@126.com`
- **Техническая поддержка**: пишите письма **на китайском языке**, указав описание проблемы, окружение (JDK / MySQL / версия) и шаги воспроизведения

> Я читаю и отвечаю на все письма. Сообщения об ошибках, предложения по функциям и запросы о сотрудничестве приветствуются.

---

## 15. Сравнение с аналогичными инструментами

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
