# Majiang · Generador de Código (CodeGen) — Presentación del Proyecto

**Live demo:** [hustxia.github.io/majiang-codegen](https://hustxia.github.io/majiang-codegen/) · **Source:** [github.com/hustxia/majiang-codegen](https://github.com/hustxia/majiang-codegen)

[![verify](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml) [![License: Apache-2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)


<details>
<summary>All languages / 全部语言（48）</summary>

> Languages: [简体中文](README_ZH.md) · [繁體中文](README_ZH_TW.md) · [English](README.md) · [日本語](README_JA.md) · [한국어](README_KO.md) · [Türkçe](README_TR.md) · [Русский](README_RU.md) · [Tiếng Việt](README_VI.md) · [ไทย](README_TH.md) · [Deutsch](README_DE.md) · **Español** · [Français](README_FR.md) · [Українська](README_UK.md) · [Polski](README_PL.md) · [Português (Brasil)](README_PT_BR.md) · [Português](README_PT.md) · [العربية](README_AR.md) · [فارسی](README_FA.md) · [Bahasa Indonesia](README_ID.md) · [Italiano](README_IT.md) · [Ελληνικά](README_EL.md) · [മലയാളം](README_ML.md) · [Roman Urdu](README_UR_ROMA.md) · [اردو](README_UR.md) · [Română](README_RO.md) · [Български](README_BG.md) · [हिन्दी](README_HI.md) · [বাংলা](README_BN.md) · [Nederlands](README_NL.md) · [Svenska](README_SV.md) · [Dansk](README_DA.md) · [Suomi](README_FI.md) · [Norsk](README_NO.md) · [Čeština](README_CS.md) · [Magyar](README_HU.md) · [Hrvatski](README_HR.md) · [Slovenčina](README_SK.md) · [Slovenščina](README_SL.md) · [Eesti](README_ET.md) · [עברית](README_HE.md) · [தமிழ்](README_TA.md) · [తెలుగు](README_TE.md) · [မြန်မာ](README_MY.md) · [ខ្មែរ](README_KM.md) · [Filipino](README_TL.md) · [Kiswahili](README_SW.md) · [Հայերեն](README_HY.md) · [ქართული](README_KA.md)

</details>


<details>
<summary>All languages / 全部语言（48）</summary>

> Idiomas: [中文](README_ZH.md) · [English](README.md) · [日本語](README_JA.md) · [Português](README_PT.md) · **Español** · [한국어](README_KO.md) · [Français](README_FR.md) · [Deutsch](README_DE.md) · [हिन्दी](README_HI.md) · [العربية](README_AR.md) · [বাংলা](README_BN.md) · [Русский](README_RU.md) · [اردو](README_UR.md)

</details>


---

> Un generador de código multiproyecto para **Spring Boot + Vue**: partiendo de la estructura de las tablas de la base de datos, produce código de negocio de front-end y back-end **compilable, ejecutable y con menús y permisos**, y se encarga del ciclo completo de entrega: escritura en disco, copias de seguridad, registro contable (ledger) y reversión.

GitHub: https://github.com/hustxia/majiang-codegen

## 1. ¿Qué es esto?

CodeGen es una fábrica de código "guiada por tablas". Basta con incorporar tus tablas de negocio (importándolas desde la base de datos o pegando un DDL), configurar los campos y los interruptores de generación y pulsar "Generar": el sistema produce por ti el Entity/Mapper/Service/Controller/DTO/VO del backend, el `api.js` y las páginas Vue del frontend, los menús y las rutas, e incluso páginas de impresión A4 y esqueletos de pruebas de integración, escribiéndolo todo de forma segura en tu proyecto destino.

No se limita a "escupir código": es una **línea de entrega con puertas de calidad y capacidad de reversión**:

```
Toma de tablas (importación de BD / DDL)
   → Configuración de campos y opciones (con recomendaciones de IA)
      → Generación con un clic: autochequeo → copia de seguridad → escritura en disco → compilación/validación → registro de menú → reconstrucción de rutas
         → Registro contable (ledger) → reversible
```

---

## 2. Quiénes son los usuarios y cómo lo usan

| Usuario | Necesidad típica | El camino que ofrece la plataforma |
| --- | --- | --- |
| Desarrollador back-end | Tiene un lote de tablas (o DDL) y quiere levantar CRUD rápidamente | Página de configuración de tablas: importar → configurar campos → Generación con un clic |
| Desarrollador full-stack / independiente | Quiere crear desde cero un sistema completo (con inicio de sesión, permisos, diccionarios) | Página Pipeline: crear un sistema con una frase |
| Líder de equipo | Quiere unificar el estilo de código, las convenciones y la estructura de directorios | Administración del sistema: un sistema = una configuración de salida, aplicada en lote |
| Mantenedor de la plataforma | Quiere modificar las plantillas sin tocar el código | Gestión de plantillas: edición en línea, efecto inmediato al guardar, con reversión de versiones |

## 3. ¿Qué problemas resuelve?

| Punto de dolor | Qué hace CodeGen |
| --- | --- |
| Infierno de CRUD repetitivo: cada tabla exige montañas de código repetitivo | Los interruptores por tabla generan un front-end y back-end completos con un clic, incluidos CRUD, paginación, validación e importación/exportación |
| Desajustes de campos y APIs entre front-end y back-end que obligan a corregir una y otra vez | Los mismos metadatos de tabla alimentan a la vez las APIs del backend y las páginas del frontend: cero desviación semántica |
| Normas de equipo difíciles de unificar; cada persona escribe con un estilo distinto | Las plantillas son la norma: 22 plantillas FreeMarker gestionadas de forma centralizada, editables en línea y con reversión de versiones |
| Los generadores "sobrescriben y pierden": la lógica escrita a mano queda arrasada | Mecanismo de fusión por bloques marcados (marker block): el código escrito a mano se conserva y solo se sustituyen las zonas generadas |
| Resultados generados poco fiables: los problemas aparecen al compilar | Autochequeo con compilación en memoria (`javac` real), comprobación de contratos estructurales, vista previa de diferencias en disco: si no compila, no se escribe |
| Montar el andamiaje de un sistema nuevo desde cero lleva mucho tiempo | La línea de producción "crea un sistema con una frase": crear BD → andamiaje → generar → empaquetar → registrar menús, todo automático |

---

## 4. Panorama de capacidades

- **Toma de tablas**: análisis de DDL, importación directa desde la base de datos, asistente de incorporación por lotes, deducción automática de la configuración de columnas (control / validación / diccionario / relación).
- **Formas de tabla**: tabla simple, tabla en árbol (API `tree` + tabla en árbol), maestro-detalle (guardado en la misma transacción + pestañas de detalle), tablas intermedias de muchos a muchos.
- **Artefactos generados**: Entity / Mapper / Service / Controller / DTO / VO + `api.js` + páginas Vue + páginas de impresión A4 + esqueletos de pruebas de integración.
- **Mejoras de negocio**: desplegables de relación, traducción por diccionario, enmascaramiento de datos, validación de unicidad, vinculación de formularios, permisos de datos, importación/exportación de Excel, flujo de aprobación, y paquetes de capacidades de pago / archivos / móvil.
- **Puertas de calidad**: autochequeo con compilación en memoria (`javac` real), comprobación de contratos estructurales, comprobación de coherencia de permisos, vista previa de diferencias en disco, validación real de los artefactos de frontend.
- **Aterrizaje seguro**: escritura en disco + copias de seguridad por lote en `.gen-backup`, fusión por bloques marcados que preserva el código escrito a mano, ledger de cuatro estados en `gen_output` (creado / fusionado / omitido / fallido), reversión histórica.
- **Aislamiento multisistema**: cada proyecto destino es una "configuración de sistema" (rutas de front y back, nombre de paquete, prefijo de gateway, classpath de dependencias, valores por defecto de los interruptores de generación), lo que permite atender varios proyectos en paralelo.
- **Mejoras de IA**: crear un sistema con una frase (modelado por IA), enriquecimiento de datos semilla con IA, configuración recomendada por tabla con IA (vista previa de diferencias + aplicación selectiva).

---

## 5. Escenarios típicos

| Escenario | Descripción |
| --- | --- |
| Tabla en árbol | Datos jerárquicos como categorías de producto: genera automáticamente la API `tree`, la tabla en árbol y el desplegable de selección de padre |
| CRUD de tabla simple | Clientes, productos, etc.: desplegables de clave foránea + traducción por diccionario + importación/exportación listos para usar |
| Maestro-detalle | Pedido de venta + líneas de pedido: guardado en la misma transacción, cajón de detalle con dos pestañas (datos maestros / detalle) |
| Solo lectura / estadísticas | Movimientos de inventario, etc.: se desactivan los interruptores de alta, baja y modificación y solo se conservan consulta y exportación |
| Impresión de documentos | Al marcar el interruptor "Imprimir" se generan una página A4 de impresión y su ruta, con cabecera + tabla de detalle |
| Crear un sistema con una frase | Describes el dominio de negocio y la IA crea la BD y las tablas + andamiaje + generación completa + registro de menús de una sola vez |

> Todos estos escenarios cuentan con una demostración ejecutable (proyecto `demo_admin`) y capturas de pantalla asociadas; consulta `docs/典型场景操作指南-演示后台demo.md` (Chino).

---

## 6. Flujo de trabajo principal

```
┌────────────────┐   ┌────────────────────────┐   ┌──────────────────────────────────────────────┐   ┌──────────────────────┐
│ Toma de tablas │ → │ Configuración de       │ → │ Generación con un clic                       │ → │ Registro · Reversión │
│ (BD / DDL)     │   │ campos y opciones      │   │ (autochequeo→copia→escritura→compilar        │   │ por lote             │
└────────────────┘   │ (con recomendación IA) │   │  →menú→rutas)                                │   └──────────────────────┘
                     └────────────────────────┘   └──────────────────────────────────────────────┘
```

- **Vista previa de diferencias**: los artefactos generados se comparan archivo por archivo con el estado actual del disco; se confirma antes de escribir nada, evitando sobrescrituras accidentales.
- **Ledger de generación**: cada archivo registra su acción, número de bytes, MD5 y ubicación de la copia de seguridad; un lote completo puede revertirse de una sola vez.

---

## 7. Crear un sistema con una frase (Pipeline)

Capacidad avanzada orientada a "montar un back-office desde cero". Tras describir el dominio de negocio, la línea de producción avanza automáticamente por 5 etapas:

| Etapa | Significado |
| --- | --- |
| `CHECK` | Valida la configuración del proyecto destino y el classpath de dependencias |
| `WRITE` | Crea la base de datos y las tablas, escribe el andamiaje y los artefactos generados |
| `COMPILE` | `mvn package` del backend / build del frontend, autochequeo con compilación en memoria |
| `MENU` | Genera y registra los permisos de menú (doble salida: SQL como artefacto / escritura directa en modo internal) |
| `ROUTE` | Reconstruye los fragmentos de rutas del frontend |

Cualquier fallo en una etapa interrumpe el proceso de inmediato y devuelve un error legible que facilita la localización del problema.

---

## 8. Arquitectura del sistema

Front-end y back-end separados, con dos repositorios que trabajan conjuntamente:

| Repositorio | Rol | Stack |
| --- | --- | --- |
| `codegen-server` | Backend: motor de generación, plantillas, validación, ledger, pipeline | Java 21 · Spring Boot 3.2.5 · MyBatis-Plus 3.5.5 · FreeMarker · JWT · MySQL 8 · springdoc-openapi |
| `codegen-web` | Frontend: consola (configuración de tablas / plantillas / ledger / administración del sistema) | Vue 2.7 · Element UI (platform console only; generated projects use Vue 3 + Element Plus + Vite) · axios · Vue Router (modo history) |

Capas del backend:

```
controller/    Capa de API (cadena de generación Gen* / administración del sistema Sys* / pipeline)
service/impl/  Implementaciones centrales (cadena de generación, motor de plantillas, fusión, validación, ejecución del pipeline)
util/          Motor de plantillas, ensamblado de modelos, fusión por bloques marcados, compilación de autochequeo
config/        Configuración de salida, configuración del autochequeo, sembrador de plantillas
common/        Result / BaseEntity / excepciones / auditoría
resources/gen-templates/   22 plantillas FreeMarker (grupos backend / frontend / shared / test)
```

**Capacidades de base que el proyecto destino debe aportar obligatoriamente** (el generador solo produce código de negocio; si falta la base, el fallo es silencioso):

1. Plugin de paginación de MyBatis-Plus (`PaginationInnerInterceptor`)
2. Clases base como `Result` / `BaseEntity` / `PageQuery` (el prefijo del paquete debe coincidir con `root-package`)
3. `toPageData` en el `utils/request.js` del frontend (convierte `Page{records,total}` en `{list,total}`)
4. Dependencias `springdoc-openapi-starter-webmvc-ui` (el código generado usa `@Operation`) y `poi-ooxml` (Excel)

---

## 9. Stack tecnológico de un vistazo

| Dimensión | Elección |
| --- | --- |
| Lenguaje / framework del backend | Java 21 / Spring Boot 3.2.5 |
| Persistencia | MyBatis-Plus 3.5.5 |
| Motor de plantillas | FreeMarker (22 plantillas semilla, edición en línea + reversión de versiones) |
| Seguridad | Autenticación JWT |
| Base de datos | MySQL 8 |
| Frontend (generated projects) | Vue 3 + Element Plus + Vite |
| Frontend (platform console) | Vue 2.7 + Element UI |
| IA local | qwen2.5-coder:7b (modelado / configuración recomendada / enriquecimiento de datos semilla) |
| Documentación de API | springdoc-openapi (Swagger UI) |

---

## 10. Inicio rápido

### 1. Crear la base de datos (13 tablas de plataforma + cuenta por defecto admin/admin123)

```bash
mysql -uroot -p -e "CREATE DATABASE gen_platform DEFAULT CHARSET utf8mb4;"
mysql -uroot -p gen_platform < docs/sql/V1.0__init.sql
```

### 2. Configurar el proyecto destino

Copia la plantilla de configuración y ajústala a las rutas de tu máquina:

```bash
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
```

`application-local.yml` está excluido en `.gitignore` y no se enviará al repositorio. Ajustes principales:

```yaml
gen:
  output:
    backend-root: /path/to/your-target-project      # base de escritura en disco de los artefactos
    frontend-root: /path/to/your-target-project
    frontend-path: demo-web                          # subdirectorio del frontend en monorepos
    backend-path: demo-server/src/main/java/com/demo
    package-name: com.demo
    root-package: com.demo                           # prefijo de las clases base importadas por los artefactos
  selfcheck:
    classpath: /path/to/your-target-project/demo-lib/*
```

El directorio de dependencias para el autochequeo se exporta así:

```bash
cd your-target/demo-server
mvn dependency:copy-dependencies -DoutputDirectory=../demo-lib
```

### 3. Arrancar el backend

```bash
mvn package -DskipTests
java -jar target/codegen-server.jar
```

El servicio escucha por defecto en el puerto **8120**; la documentación de la API está en `/swagger-ui/index.html`.

### 4. Arrancar el frontend

```bash
cd ../codegen-web
npm install
npm run serve
```

El frontend escucha por defecto en el puerto **9530** y redirige `/dev-api` al backend en el 8120. Cuenta por defecto `admin / admin123`.

### 5. Elementos de configuración clave

| Ajuste | Descripción |
| --- | --- |
| `gen.output.*` | Rutas de escritura de los artefactos, nombres de paquete, mapeo de módulos |
| `gen.selfcheck.classpath` | Classpath de dependencias para la compilación en memoria del autochequeo; admite `dir/*` |
| `gen.menu.outlet` | `artifact` genera solo el SQL de menús y los fragmentos de rutas; `internal` escribe además en el `sys_menu` de la propia plataforma |

---

## 11. Mapa de documentación

| Documento | Contenido |
| --- | --- |
| `docs/代码生成器-操作手册.md` (Chino) | Despliegue, inicio en cinco minutos, configuración de tablas, incorporación por lotes, gestión de plantillas, ledger, catálogo de APIs y pipeline completo (con capturas reales) |
| `docs/典型场景操作指南-演示后台demo.md` (Chino) | 6 tablas que cubren 5 escenarios típicos, con demo ejecutable y capturas de ejecuciones reales |
| `docs/项目介绍.md` | Documento de presentación del proyecto, con el mismo origen que este archivo |
| `docs/代码生成器-Vx.x-规划.md` | Planificación e inventario de funcionalidades de las versiones V3.1 → V7.3 |
| `codegen-web/README.md` | Referencia de inicio rápido de la consola de frontend |

---

## 12. Historial de versiones

| Versión | Tema / documento de planificación | Commit de implementación |
| --- | --- | --- |
| V1.2 / V1.3 | Generación con un clic / por lotes / reversión; vista previa de diferencias y sincronización de estructura | — (solo en comentarios de `src/api/gen.js`) |
| V2.0 | Rutas dinámicas (árbol de menús entregado por el backend) | — |
| V3.0 / V3.1 | Ledger multisistema; ciclo cerrado multisistema + primeras pruebas automatizadas | V3.1 (174 líneas) |
| V4.2 | Resultados de generación trazables y reversibles (ledger de escritura) | V4.2 (292 líneas) |
| V4.3 | Regresión de plantillas y barandillas de calidad | V4.3 (200 líneas) |
| V4.4 | Un maestro y varios detalles, escritura en cascada completa, carriles de plantillas | V4.4 (154 líneas) |
| V4.5 | Documentos de impresión A4 (sin dependencias de terceros) | V4.5 (127 líneas) |
| V5.0 | Crear un sistema con una frase: pipeline + modelado por IA + base de andamiaje | — |
| V5.1 | Completado automático de columnas de auditoría en DDL | V5.1 (100 líneas) |
| V5.2 | Paso de inicialización de datos semilla en el pipeline | V5.2 (107 líneas), 84ec8dd |
| V5.5 | Cierre de la generación de proyectos multimódulo | af73dd3 |
| V6.0 | Infraestructura de microservicios (Nacos / Gateway / Feign, tercer modo "micro") | V6.0 (111 líneas), 1deecbd |
| V6.1 | Doble motor de flujos de trabajo Activiti | V6.1 (100 líneas), 02b671e |
| V6.2 | Superficie de entrega de artefactos (CLI / artefactos de despliegue / seguridad de configuración) | V6.2 (114 líneas), 02b671e |
| V6.3 | Paquete de capacidades de pago (WeChat / Alipay + Mock) | V6.3 (104 líneas), 1c4ee6a, 22eede5 |
| V6.4 | Línea base de seguridad y permisos (persistencia de token / BCrypt / permisos de API / protección de inicio de sesión) | V6.4 (107 líneas), 007a202 |
| V6.5 | Móvil con uni-app (H5 + Mini Program de WeChat) | V6.5 (105 líneas), 779ac41 |
| V6.6 | Paquete de capacidades de archivos | 98f3c09 |
| V6.7 | Aceptación de pruebas de los artefactos (triestado de `test_enabled` + esqueleto H2) | V6.7 (134 líneas), 4e7d318 |
| V6.8 | Mantenibilidad de los artefactos (dryRun / omisión protegida / parametrización de marca) | V6.8 (141 líneas), be6f858 |
| V6.9 | Centro de documentación de la plataforma (base del backend, cierre del frontend en el mismo lote) | — |
| V6.10 | Observabilidad de la plataforma: Actuator + ventana de métricas en memoria + página de monitorización integrada | — |
| V7.0 | Recomendaciones de IA para páginas y menús (preview / apply) | V7.0 (94 líneas), 45f2670 |
| V7.1 | Enriquecimiento de datos semilla con IA (la IA gobierna la semántica, las reglas la estructura) | V7.1 (42 líneas), 5ca6e72 |
| V7.2 | Volcado de entregables SQL en `db/` tras un pipeline exitoso | eebff88 |
| **V7.3** | **Fiabilidad de la entrega: pruebas de los artefactos compilados en el autochequeo / salida unificada de entregables SQL / recomendaciones de IA por tabla** | **V7.3 (138 líneas)** |
| **V7.4** | **Entrega repetible: desplegable desde una base de datos vacía, cada commit garantiza que se puede ejecutar** | c306e29 |
| **V7.5** | Configuración de idiomas del proyecto: lista de 206 idiomas / idioma predeterminado / idiomas habilitados, inyección de lang y dir en los generados | 7a9afa0 + abac56d |
| **V8.0** | i18n de página completa: marco de 206 idiomas (8 traducidos profesionalmente), i18n de doble vía con contrato de dif cero en OFF | 9e5dd57 → 7d57aea |
| **V8.1** | Reforzamiento de calidad: arnés de contrato fuera de línea (9 modos, dif cero en OFF) + pruebas unitarias i18n-core + compuerta CI + división honesta del README (marco 206 / traducidos 8) + check-locale-keys.mjs | 93a12d5 + e49330b |
| **V9.0** | Artefactos generados modernizados a Vue 3 + Element Plus + Vite; verificados en tiempo de ejecución (40/40 aserciones, vite build exitoso, 14 capturas incl. ar-SA RTL); 3 defectos de ejecución corregidos | 93a12d5 + e49330b  |
| **V9.1** | **Refactorización de mantenibilidad · `GenScaffoldServiceImpl` 5,072 → 931 lines / 8 Writers; generated output byte-identical (new vs old jar: 119 + 62 files, `diff -r` empty); 312/312 tests; offline i18n contract 9/9** | 654b8e0 → b0d081e  |
| **V9.2** | **Centro de pruebas y centro de verificación · Test Center (7 tables: env/suite/case/dataset/run/result/schedule) + Verification Center (tc_run/tc_case_result/tc_artifact, 9 suites S1-S9, single-run 409 lock, `codegen.testcenter/v1`); 373/373 tests; 206/206 locales; output byte-identical** | V9.2 release, **Versión actual** |
| **V9.3** | **Generated-artifact runtime fixes (3 Vue2 leftovers in templates broke V9.0 pages) + verification hub frontend integration + end-to-end one-sentence system run (self-check / subprocess paths / frontend startup / rerun cleanup); version-history source of truth synced to V9.3 across 96 multilingual docs** | 52f3bab / 8dabbd1 / 85e279c |
| **V9.4** | **One-sentence system staged confirmation: recommend (AI) -> edit/preview (same-source DDL, read-only) -> confirm (draft/DB) with per-stage gates; DDL preview shares the exact buildDdl assembler with DB execution so what you preview is what you get** | b3f0587 (incl. leftover intake) |
| **V9.5** | **AI table recommendation with human confirmation at `/gen/ai-build`: AI recommends table structures -> editable -> same-source DDL preview -> confirm to draft/DB; supplement mode diffs against the target system's existing tables with server-side hard dedup** | 570f6fc + 3104317 |
| **V9.6** | **Batched AI modeling jobs for large/huge systems: gen_ai_build_job + gen_ai_build_batch tables, conditional-update claim scheduler (2s tick, multi-worker, multi-instance safe), timeout reclaim & retry (900s / 2 retries), frontend 2s polling with per-batch progress; measured 11 batches / 70 tables / 8s (stub, 4 workers); pipeline-no collision fixed (4-digit seq + uk_no retry)** | 5a2bcac + ecbe2ba |
| **V9.7** | **Fast table creation: two-phase skeleton generation (AI lists table/comment/column names only; types & PKs filled by naming-semantics rules in TableSkeletonExpander — real-model measured 3m13s -> 54s, ~3.6x) + industry template library (e-commerce / ERP / CRM / CMS JSON packs, clone via the same assemblePlan funnel as AI, second-level, zero AI)** | d38ba7c + fd2440c |
| **V9.8** | **Multi-pipeline concurrent runs: PipelineRunGate (global max-running cap + same-project mutual exclusion; cross-system parallel safe) replacing the old single-thread executor + global AtomicBoolean; startup recovery marks orphaned `running` pipelines as failed after restart (real incident fixed); 462/462 tests green** | 157f5ca + 07e8607, **current** |
| **V9.9** | **Biblioteca de plantillas industriales ampliada a 250+ paquetes / 19 categorías / 2100+ tablas: bloques de dominio reutilizables + script generador; lista ligera (sin detalle de tablas), detalle bajo demanda, filtro por categoría y búsqueda; 464/464 pruebas en verde** | pending, **current** |
| **V9.10** | **Ampliación de campos de plantillas industriales: 2191 tablas enriquecidas con campos de negocio según su semántica (código / n.º de documento / importe / contacto / periodo / contenido / orden / estado / observación), media 6,12 → 7,87 columnas por tabla, cobertura estado 100 % / observación 96 % / código 82 %; grupos de equivalencia semántica evitan columnas duplicadas; corregida colisión de create_time con columna de auditoría en tablas de receta; 465/465 pruebas en verde** | pending, **current** |
| **V9.11** | **Plantillas industriales convertidas en sistemas completos: +15 tablas de plataforma común (flujo de aprobación, adjuntos, registro, tareas, mensajes, diccionario, configuración) + 10-15 tablas específicas por categoría (19 categorías, 248 tablas). Cada plantilla tiene ahora 29-45 tablas (media 34,8, antes 8,6) y 10-20 columnas por tabla (media 14,25, antes 7,87); enriquecimiento semántico de campos con conciencia de tablas auxiliares; 466/466 pruebas en verde** | pending, **current** |
| **V9.12** | **Dedicated smart-village template: village_affairs (85 tables / 1414 columns) covering household registration, land rights, three-asset management, party governance, three-affairs disclosure, convenience services, human settlement and sentiment analytics; dedicated generator script with Chinese column-comment dictionary, idempotent and audit-safe; generic deepening scripts skip dedicated templates; 467/467 tests green** | pending, **current** |
| **V9.13** | **Smart-village system hardening: replan menu into 12 business domains (replacing 'Other/66 pages'); seed data for 28 tables (98 menus, 5 users, household/land/asset/party/service/flow data, all interlinked); full approval flow verified end-to-end (submit 0-1, approve 1-2, reject 1-3). Fixed two generator defects: flow tables sys_flow_def/sys_flow_task id missing AUTO_INCREMENT (submit 500), auth filter not injecting userId (approve 403, audit create_by null); 3 anti-regression tests, 468/468 green** | 049027a, **current** |
| **V9.14** | **Smart-village UI & data hardening: Chinese field labels (52 foreign-key comments fixed at source + 129 page labels synced), 12 business-domain menu icons, real-time dashboard stats (DashboardController whitelist COUNT + 12 stat cards), demo data for all 90 business tables (100% coverage, real foreign-key links). Fixed 3 script-level pitfalls (invalid Map icon, date-rule misfire, English-token comments); 3 new contract tests, 474/474 green** | 039ae7e, **current** |
| **V9.15** | **Paquete de gráficos de visualización de datos (genérico / independiente del dominio): interruptor de tres estados chart_enabled (NULL/0=desactivado, 1=activado; salida byte-idéntica cuando desactivado); GenChartDeriver infiere circular/línea/barra/gauge únicamente de metadatos de columna, cero palabras clave de dominio; endpoint de agregación /{module}/stats por tabla con lista blanca de campos en generación contra inyección SQL; componente ChartCard de ECharts + panel entre tablas, colores de serie siguen --app-primary; 486/486 pruebas verdes, 64 StatsController generados compilados, 4 tipos de gráficos renderizados en navegador real con 0 errores de consola** | 69d5a06 (web 5097231), **current** |
| **V9.16** | **Try-it-in-minutes and demo experience: a multi-stage Dockerfile plus docker-compose (MySQL 8 healthcheck + codegen-server), 33 numerically ordered init scripts under scripts/docker/init (fixing the V9.15/V6.10 lexicographic pitfall), and the built-in V1.0 admin/admin123 seed so no extra seeding step is needed. A new H2 in-memory demo mode ships application-h2.yml (MODE=MySQL, 34 scripts in numeric order) with a SQL converter handling stored procedures and dynamic DDL; known limit: direct DB import and dictionary probing via information_schema are incomplete under H2. The showcase page converts 8 images from PNG to WebP (877KB to 332KB, 38%) with lazy loading and an analytics placeholder, and docs/quick-start-docker.md completes the path.** | d1ca428 |
| **V9.17** | **Capability-pack depth completion: five agents worked in parallel on payment, workflow, printing, security and uniqueness validation. Payment adds JSAPI/H5 ordering, refund result queries and pay_code table-level binding; workflow adds an SVG node progress chart, countersign/delegation and a lightweight process designer; printing supports print_title, landscape, RMB amount in words and CODE128 barcodes (QR placeholder); security adds API rate limiting, data-scope loading with a config page, password policy and kick notices; uniqueness validation aligns the 400 assertion between front and back end. Template-side contracts stay byte-identical to the V6.3/V4.5 baselines when switches are off, with V917PrintEnhanceTest, PayRefundContractTest and V917UniquenessAlignTemplateTest added; follow-up 6a83e79 regenerated Docker init No.35 and the H2 conversion script.** | 88da5ad, 6a83e79 |
| **V9.18** | **Calidad de generación y mantenibilidad: vista previa de impacto de plantillas y child_save_mode (0 = reemplazo total, 1 = fusión en tres vías; mode 0 idéntico byte a byte), con capturas S8 y diff S9 en el centro de verificación y el gate de CI.** | a5f5b10 |
| **V9.19** | **Modelización a escala: DDL por lotes en confirm (50 por defecto, 7 pruebas unitarias), cobertura i18n de 12 idiomas × 60 claves al 100 % (cuatro traducciones nuevas) y prototipo de mercado de plantillas con directorio externo e importación/exportación ZIP/JSON.** | 0863a1f |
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

> **V6.10 Observabilidad de la plataforma**: se integran Actuator + Micrometer, con muestreo cada 5 segundos hacia un búfer circular en memoria (ventana de 30 minutos), y se añade una nueva página integrada de "Monitorización del sistema": APIs de agregación `/monitor/*` en el backend + paneles ECharts en el frontend. Solo se permiten por lista blanca los endpoints `health/info/metrics`; `/actuator/health` no requiere token, mientras que `metrics` y otros sí exigen autenticación; `env/beans/heapdump/threaddump/loggers` nunca se exponen. La ventana de muestreo es solo dentro del proceso, se pierde al reiniciar y no se comparte entre instancias. Consulta `docs/可观测性说明.md` (Chino) para más detalles.

## 13. Estado del proyecto

- La línea de versiones planificada ha alcanzado la **V9.8**, con capacidades en iteración continua (modelado por IA, enriquecimiento de datos semilla, sistema de paquetes de capacidades, etc.).
- Se ha consolidado el proyecto de demostración complementario `demo_admin` (backend 8140 / frontend 9040), que cubre los escenarios de árbol / CRUD / maestro-detalle / solo lectura / impresión y puede ejecutarse de forma independiente para su verificación.
- Ambos repositorios están alojados en Gitee: `https://gitee.com/hustxiayuhong/CodeGen.git`

---

## 14. Autor y Soporte Técnico

- **Autor**: programador chino (desarrollador independiente)
- **Correo**: `hustxiayuhong@126.com`
- **Soporte técnico**: escriba el correo **en chino**, incluyendo la descripción del problema, el entorno (JDK / MySQL / versión) y los pasos para reproducirlo

> Leo y respondo todos los correos. Se agradecen los informes de errores, las sugerencias de funcionalidades y las propuestas de colaboración.

---

## 15. Comparación con herramientas similares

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
