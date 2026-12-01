# ماجیانگ · کوڈ جنریٹر (CodeGen) — منصوبے کا تعارف

**Live demo:** [hustxia.github.io/majiang-codegen](https://hustxia.github.io/majiang-codegen/) · **Source:** [github.com/hustxia/majiang-codegen](https://github.com/hustxia/majiang-codegen)

[![verify](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml) [![License: Apache-2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)


<details>
<summary>All languages / 全部语言（48）</summary>

> Languages: [简体中文](README_ZH.md) · [繁體中文](README_ZH_TW.md) · [English](README.md) · [日本語](README_JA.md) · [한국어](README_KO.md) · [Türkçe](README_TR.md) · [Русский](README_RU.md) · [Tiếng Việt](README_VI.md) · [ไทย](README_TH.md) · [Deutsch](README_DE.md) · [Español](README_ES.md) · [Français](README_FR.md) · [Українська](README_UK.md) · [Polski](README_PL.md) · [Português (Brasil)](README_PT_BR.md) · [Português](README_PT.md) · [العربية](README_AR.md) · [فارسی](README_FA.md) · [Bahasa Indonesia](README_ID.md) · [Italiano](README_IT.md) · [Ελληνικά](README_EL.md) · [മലയാളം](README_ML.md) · [Roman Urdu](README_UR_ROMA.md) · **اردو** · [Română](README_RO.md) · [Български](README_BG.md) · [हिन्दी](README_HI.md) · [বাংলা](README_BN.md) · [Nederlands](README_NL.md) · [Svenska](README_SV.md) · [Dansk](README_DA.md) · [Suomi](README_FI.md) · [Norsk](README_NO.md) · [Čeština](README_CS.md) · [Magyar](README_HU.md) · [Hrvatski](README_HR.md) · [Slovenčina](README_SK.md) · [Slovenščina](README_SL.md) · [Eesti](README_ET.md) · [עברית](README_HE.md) · [தமிழ்](README_TA.md) · [తెలుగు](README_TE.md) · [မြန်မာ](README_MY.md) · [ខ្មែរ](README_KM.md) · [Filipino](README_TL.md) · [Kiswahili](README_SW.md) · [Հայերեն](README_HY.md) · [ქართული](README_KA.md)

</details>


<details>
<summary>All languages / 全部语言（48）</summary>

> زبانیں: [中文](README_ZH.md) · [English](README.md) · [日本語](README_JA.md) · [Português](README_PT.md) · [Español](README_ES.md) · [한국어](README_KO.md) · [Français](README_FR.md) · [Deutsch](README_DE.md) · [हिन्दी](README_HI.md) · [العربية](README_AR.md) · [বাংলা](README_BN.md) · [Русский](README_RU.md) · **اردو**

</details>


---

> **Spring Boot + Vue** کے لیے ایک کثیر المنصوبہ کوڈ جنریٹر: ڈیٹابیس ٹیبل کے ڈھانچے سے آغاز کرتے ہوئے ایسا فرنٹ اینڈ و بیک اینڈ بزنس کوڈ تیار کرتا ہے جو **کمپائل ہو سکے، چل سکے اور مینو و اجازتوں کے ساتھ آئے**، اور ڈسک پر تحریر، بیک اپ، لیجر اور رول بیک کا مکمل ترسیلی چکر سنبھالتا ہے۔

GitHub: https://github.com/hustxia/majiang-codegen

## 1. یہ کیا ہے؟

CodeGen ایک "ٹیبل کو بنیاد بنا کر چلنے والی" کوڈ فیکٹری ہے۔ آپ صرف اپنے بزنس ٹیبل منسلک کریں (ڈیٹابیس سے امپورٹ کریں یا DDL کا ایک ٹکڑا چسپاں کریں)، فیلڈز اور جنریشن سوئچز ترتیب دیں، اور "جنریٹ" پر کلک کریں — پھر یہ آپ کے لیے بیک اینڈ کا Entity/Mapper/Service/Controller/DTO/VO، فرنٹ اینڈ کا `api.js` اور Vue صفحات، مینو اور روٹس، حتیٰ کہ A4 پرنٹ صفحہ اور انٹیگریشن ٹیسٹ کا ڈھانچہ سب تیار کر کے محفوظ طریقے سے آپ کے ہدف منصوبے میں لکھ دیتا ہے۔

یہ محض "کوڈ اُگلنے" تک محدود نہیں، بلکہ ایک **کوالٹی گیٹس اور رول بیک کی صلاحیت رکھنے والی ترسیلی پائپ لائن** ہے:

```
ٹیبل منسلک کریں (ڈیٹابیس امپورٹ / DDL)
   → فیلڈ اور جنریشن سوئچ کی ترتیب (AI تجاویز کے ساتھ)
      → ایک کلک جنریشن: سیلف چیک → بیک اپ → ڈسک پر تحریر → کمپائل/توثیق → مینو رجسٹر → روٹ دوبارہ تعمیر
         → لیجر میں اندراج → قابلِ رول بیک
```

---

## 2. صارفین کون ہیں اور کیسے استعمال کریں گے

| صارف | عام ضرورت | پلیٹ فارم کا راستہ |
| --- | --- | --- |
| بیک اینڈ ڈویلپر | اس کے پاس کچھ ٹیبلز (یا DDL) ہیں اور وہ جلد CRUD کھڑا کرنا چاہتا ہے | ٹیبل کنفیگریشن: امپورٹ → فیلڈز کنفیگر → ایک کلک جنریشن |
| فل اسٹیک / آزاد ڈویلپر | وہ شروع سے ایک مکمل سسٹم (لاگ ان، اجازتیں، ڈکشنریز سمیت) بنانا چاہتا ہے | پائپ لائن صفحہ: ایک جملے میں سسٹم بنائیں |
| ٹیم لیڈ | وہ کوڈ کا انداز، کوڈ کنونشنز اور ڈائریکٹری ڈھانچہ متحد کرنا چاہتا ہے | سسٹم مینجمنٹ: ایک سسٹم = ایک آؤٹ پٹ کنفیگریشن، بیچ میں نافذ |
| پلیٹ فارم مینٹینر | وہ کوڈ تبدیل کیے بغیر ٹیمپلیٹس تبدیل کرنا چاہتا ہے | ٹیمپلیٹ مینجمنٹ: آن لائن ترمیم، محفوظ کرتے ہی نافذ، ورژن رول بیک کی سہولت |

## 3. یہ کون سے مسائل حل کرتا ہے؟

| دردِ سر | CodeGen کا طریقہ |
| --- | --- |
| بار بار CRUD کی تکرار، ہر ٹیبل کے لیے ڈھیر سارا بوائلر پلیٹ کوڈ ہاتھ سے لکھنا | ٹیبل سطح کے سوئچ سے ایک کلک میں مکمل فرنٹ اینڈ و بیک اینڈ، بشمول اضافہ/حذف/ترمیم/تلاش، صفحات بندی، توثیق، امپورٹ و ایکسپورٹ |
| فرنٹ اینڈ و بیک اینڈ کے فیلڈز اور انٹرفیس کا میل نہ کھانا، بار بار انٹیگریشن میں تبدیلیاں | ایک ہی ٹیبل میٹاڈیٹا بیک اینڈ انٹرفیس اور فرنٹ اینڈ صفحے دونوں کو چلاتا ہے — فیلڈ کے معانی میں ذرہ برابر فرق نہیں |
| ٹیم کے معیارات کا متحد کرنا مشکل، ہر فرد کا انداز جدا | ٹیمپلیٹ ہی معیار ہے: 22 FreeMarker ٹیمپلیٹس مرکزی طور پر کنٹرول، آن لائن ترمیم اور ورژن رول بیک کے ساتھ |
| جنریٹر "اوور رائٹ کرتے ہی سب ضائع"، ہاتھ سے لکھی منطق مٹ جاتی ہے | مارکر بلاک انضمام کا طریقہ: ہاتھ سے لکھا کوڈ محفوظ رہتا ہے، صرف جنریٹ شدہ حصہ تبدیل ہوتا ہے |
| جنریٹ شدہ کوڈ پر اعتبار نہیں، مسئلہ کمپائل کے وقت کھلتا ہے | میموری میں کمپائل سیلف چیک (اصلی `javac`)، ساختی کنٹریکٹ جانچ، ڈسک ڈف پیش منظر — کمپائل نہ ہو تو ڈسک پر نہیں اترتا |
| نئے سسٹم کا اسکیفولڈنگ شروع سے کرنا وقت طلب | پائپ لائن کا "ایک جملے میں سسٹم بنائیں": ڈیٹابیس بنانا → اسکیفولڈ → جنریشن → پیکجنگ → مینو رجسٹریشن، سب خودکار |

---

## 4. بنیادی صلاحیتوں کا مکمل منظرنامہ

- **ٹیبل منسلک کرنا**: DDL کی تجزیہ گری، ڈیٹابیس ٹیبل کی براہِ راست امپورٹ، بیچ انٹیک وزرڈ، کالم ترتیب کی خودکار اخذ کردہ ترتیب (کنٹرول / توثیق / ڈکشنری / تعلق)۔
- **ٹیبل کی اقسام**: سنگل ٹیبل، ٹری ٹیبل (tree انٹرفیس + ٹری گرڈ)، ماسٹر-ڈیٹیل (ایک ہی ٹرانزیکشن میں محفوظ کرنا + ڈیٹیل ٹیبز)، کثیر الجہتی (many-to-many) لنک ٹیبل۔
- **جنریٹ شدہ مصنوعات**: Entity / Mapper / Service / Controller / DTO / VO + `api.js` + Vue صفحات + A4 پرنٹ صفحہ + انٹیگریشن ٹیسٹ کا ڈھانچہ۔
- **بزنس میں اضافے**: متعلقہ ڈراپ ڈاؤن، ڈکشنری ترجمہ، ڈیٹا ماسکنگ، یکتائی کی جانچ، فارم کا باہمی تعلق، ڈیٹا اسکوپ اجازتیں، Excel امپورٹ و ایکسپورٹ، اپروول ورک فلو، پیمنٹ / فائل / موبائل کیپابیلیٹی پیک۔
- **کوالٹی گیٹس**: میموری میں کمپائل سیلف چیک (اصلی `javac`)، ساختی کنٹریکٹ جانچ، اجازتوں کی ہم آہنگی کی جانچ، ڈسک ڈف پیش منظر، فرنٹ اینڈ مصنوعات کی حقیقی توثیق۔
- **محفوظ ترسیل**: ڈسک پر تحریر + `.gen-backup` بیچ بیک اپ، مارکر بلاک انضمام سے ہاتھ سے لکھا کوڈ محفوظ، `gen_output` کی چار حالتوں والا لیجر (نیا بنایا / ضم کیا / چھوڑا / ناکام)، تاریخی رول بیک۔
- **کثیر السسٹم علیحدگی**: ہر ہدف منصوبہ ایک "سسٹم کنفیگریشن" ہے (فرنٹ اینڈ و بیک اینڈ کے راستے، پیکج نام، گیٹ وے پری فکس، انحصار کی classpath، جنریشن سوئچز کی طے شدہ قدریں) — کئی منصوبے بیک وقت خدمت لیے جا سکتے ہیں۔
- **AI میں اضافے**: ایک جملے میں سسٹم بنائیں (AI ماڈلنگ)، سیڈ ڈیٹا کی AI افزودگی، ٹیبل سطح کی AI تجویز کردہ ترتیب (ڈف پیش منظر + نشان زد کر کے اطلاق)۔

---

## 5. مخصوص منظرنامے

| منظرنامہ | وضاحت |
| --- | --- |
| ٹری ٹیبل | مصنوعات کی اقسام جیسے درجہ بندی والے ڈیٹا کے لیے خودکار tree انٹرفیس، ٹری گرڈ اور والد منتخب کرنے کا ڈراپ ڈاؤن |
| سنگل ٹیبل CRUD | صارفین، مصنوعات وغیرہ — فارن کی ڈراپ ڈاؤن + ڈکشنری ترجمہ + امپورٹ و ایکسپورٹ، فوراً استعمال کے قابل |
| ماسٹر-ڈیٹیل | سیلز آرڈر + آرڈر کی تفصیلات، ایک ہی ٹرانزیکشن میں محفوظ، تفصیل ڈرائر میں دو ٹیبز (ماسٹر معلومات / تفصیلات) |
| صرف پڑھنے / اعداد و شمار | انوینٹری کی حرکات وغیرہ — اضافہ/حذف/ترمیم کے سوئچ بند، صرف تلاش اور ایکسپورٹ باقی |
| پرنٹ دستاویزات | "پرنٹ" سوئچ پر نشان لگائیں تو A4 پرنٹ صفحہ اور روٹ تیار ہوتا ہے، سرورق + تفصیلاتی جدول کی سہولت کے ساتھ |
| ایک جملے میں سسٹم بنانا | بزنس ڈومین بیان کریں — AI ڈیٹابیس و ٹیبل بنانا + اسکیفولڈ + مکمل جنریشن + مینو رجسٹریشن، سب ایک ہی سانس میں |

> مذکورہ بالا تمام منظرناموں کے قابلِ عمل ڈیمو (`demo_admin` منصوبہ) اور متعلقہ اسکرین شاٹس موجود ہیں، تفصیل کے لیے دیکھیں `docs/典型场景操作指南-演示后台demo.md` (چینی)۔

---

## 6. بنیادی ورک فلو

```
ٹیبل منسلک کریں  →  فیلڈ/سوئچ ترتیب  →  ایک کلک جنریشن (سیلف چیک → بیک اپ → تحریر → کمپائل → مینو → روٹ)  →  لیجر · رول بیک
ڈیٹابیس امپورٹ/DDL     کنٹرول/توثیق/ڈکشنری    تمام کوالٹی گیٹس پاس ہونے پر ہی ڈسک پر، ہاتھ سے لکھا کوڈ محفوظ    بیچ سطح پر سراغ لگانا
```

- **ڈف پیش منظر**: جنریٹ شدہ مصنوعات کا ڈسک کی موجودہ حالت سے فائل بہ فائل موازنہ، تصدیق کے بعد ہی تحریر، تاکہ غلطی سے اوور رائٹ نہ ہو۔
- **جنریشن لیجر**: ہر فائل کا عمل، بائٹس کی تعداد، MD5 اور بیک اپ کا مقام درج ہوتا ہے؛ پورا بیچ ایک ساتھ رول بیک ہو سکتا ہے۔

---

## 7. ایک جملے میں سسٹم بنائیں (Pipeline)

یہ "شروع سے ایک بیک اینڈ کھڑا کرنے" کے لیے اعلیٰ درجے کی صلاحیت ہے۔ بزنس ڈومین بیان کرنے کے بعد، پائپ لائن 5 مراحل میں مکمل خودکاری سے آگے بڑھتی ہے:

| مرحلہ | مفہوم |
| --- | --- |
| `CHECK` | ہدف منصوبے کی کنفیگریشن اور انحصار کی classpath کی جانچ |
| `WRITE` | ڈیٹابیس بنانا، ٹیبل بنانا، اسکیفولڈ اور جنریٹ شدہ مصنوعات لکھنا |
| `COMPILE` | بیک اینڈ `mvn package` / فرنٹ اینڈ بلڈ، میموری میں کمپائل سیلف چیک |
| `MENU` | مینو اجازتیں تیار اور رجسٹر کرنا (دو اخراجی راستے: artifact SQL / internal براہِ راست تحریر) |
| `ROUTE` | فرنٹ اینڈ روٹ کے ٹکڑوں کی دوبارہ تعمیر |

کسی بھی مرحلے کی ناکامی فوراً عمل روک دیتی ہے اور قابلِ فہم خرابی پیش کرتی ہے، تاکہ مسئلہ آسانی سے تلاش ہو سکے۔

---

## 8. سسٹم آرکیٹیکچر

فرنٹ اینڈ اور بیک اینڈ الگ الگ، دو ریپوزٹریاں مل کر کام کرتی ہیں:

| ریپوزٹری | کردار | ٹیک اسٹیک |
| --- | --- | --- |
| `codegen-server` | بیک اینڈ: جنریشن انجن، ٹیمپلیٹس، توثیق، لیجر، پائپ لائن | Java 21 · Spring Boot 3.2.5 · MyBatis-Plus 3.5.5 · FreeMarker · JWT · MySQL 8 · springdoc-openapi |
| `codegen-web` | فرنٹ اینڈ: کنسول (ٹیبل کنفیگریشن / ٹیمپلیٹس / لیجر / سسٹم مینجمنٹ) | Vue 2.7 · Element UI (platform console only; generated projects use Vue 3 + Element Plus + Vite) · axios · Vue Router(history) |

بیک اینڈ کی تہیں:

```
controller/    انٹرفیس تہہ (Gen* جنریشن چین / Sys* سسٹم مینجمنٹ / پائپ لائن)
service/impl/  بنیادی عمل درآمد (جنریشن چین، ٹیمپلیٹ انجن، انضمام، توثیق، پائپ لائن کا اجرا)
util/          ٹیمپلیٹ انجن، ماڈل کی ترتیب، مارکر بلاک انضمام، سیلف چیک کمپائلیشن
config/        آؤٹ پٹ کنفیگریشن، سیلف چیک کنفیگریشن، ٹیمپلیٹ سیڈر
common/        Result / BaseEntity / استثنائی حالات / آڈٹ
resources/gen-templates/   22 FreeMarker ٹیمپلیٹس (گروپس: backend / frontend / shared / test)
```

**ہدف منصوبے میں لازماً موجود ہونے والی بنیادی صلاحیتیں** (جنریٹر صرف بزنس کوڈ بناتا ہے، بنیاد نہ ہو تو خاموشی سے خرابی آتی ہے):

1. MyBatis-Plus کا صفحات بندی پلگ ان (`PaginationInnerInterceptor`)
2. `Result` / `BaseEntity` / `PageQuery` جیسی بنیادی کلاسز (پیکج کا سابقہ `root-package` کے مطابق ہو)
3. فرنٹ اینڈ `utils/request.js` میں `toPageData` (جو `Page{records,total}` کو `{list,total}` میں بدلتا ہے)
4. انحصارات `springdoc-openapi-starter-webmvc-ui` (جنریٹ شدہ کوڈ `@Operation` استعمال کرتا ہے) اور `poi-ooxml` (Excel)

---

## 9. ٹیک اسٹیک ایک نظر میں

| پہلو | انتخاب |
| --- | --- |
| بیک اینڈ زبان / فریم ورک | Java 21 / Spring Boot 3.2.5 |
| پرسسٹینس تہہ | MyBatis-Plus 3.5.5 |
| ٹیمپلیٹ انجن | FreeMarker (22 سیڈ ٹیمپلیٹس، آن لائن ترمیم + ورژن رول بیک) |
| سیکیورٹی | JWT کی تصدیق |
| ڈیٹابیس | MySQL 8 |
| فرنٹ اینڈ (generated projects) | Vue 3 + Element Plus + Vite |
| فرنٹ اینڈ (platform console) | Vue 2.7 + Element UI |
| مقامی AI | qwen2.5-coder:7b (ماڈلنگ / تجویز کردہ ترتیب / سیڈ ڈیٹا کی افزودگی) |
| API دستاویزات | springdoc-openapi (Swagger UI) |

---

## 10. فوری آغاز

### 1. ڈیٹابیس بنائیں (13 پلیٹ فارم ٹیبلز + طے شدہ اکاؤنٹ admin/admin123)

```bash
mysql -uroot -p -e "CREATE DATABASE gen_platform DEFAULT CHARSET utf8mb4;"
mysql -uroot -p gen_platform < docs/sql/V1.0__init.sql
```

### 2. ہدف منصوبہ ترتیب دیں

کنفیگریشن ٹیمپلیٹ کاپی کریں اور اپنی مشین کے راستوں کے مطابق تبدیل کریں:

```bash
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
```

`application-local.yml` پہلے ہی `.gitignore` میں خارج شدہ ہے، کمیٹ نہیں ہوگا۔ اہم کنفیگریشن items:

```yaml
gen:
  output:
    backend-root: /path/to/your-target-project      # جنریٹ شدہ مصنوعات کی تحریر کی بنیاد
    frontend-root: /path/to/your-target-project
    frontend-path: demo-web                          # monorepo کی صورت میں فرنٹ اینڈ ذیلی ڈائریکٹری
    backend-path: demo-server/src/main/java/com/demo
    package-name: com.demo
    root-package: com.demo                           # مصنوعات میں بنیادی کلاسز کی import کا سابقہ
  selfcheck:
    classpath: /path/to/your-target-project/demo-lib/*
```

سیلف چیک کے انحصار کی ڈائریکٹری اس طرح ایکسپورٹ کریں:

```bash
cd your-target/demo-server
mvn dependency:copy-dependencies -DoutputDirectory=../demo-lib
```

### 3. بیک اینڈ شروع کریں

```bash
mvn package -DskipTests
java -jar target/codegen-server.jar
```

سروس کا طے شدہ پورٹ **8120** ہے، API دستاویزات `/swagger-ui/index.html` پر۔

### 4. فرنٹ اینڈ شروع کریں

```bash
cd ../codegen-web
npm install
npm run serve
```

فرنٹ اینڈ کا طے شدہ پورٹ **9530** ہے، `/dev-api` کو بیک اینڈ 8120 پر پراکسی کیا جاتا ہے۔ طے شدہ اکاؤنٹ `admin / admin123`۔

### 5. اہم کنفیگریشن آئٹمز

| کنفیگریشن | وضاحت |
| --- | --- |
| `gen.output.*` | مصنوعات کی تحریر کے راستے، پیکج نام، ماڈیول میپنگ |
| `gen.selfcheck.classpath` | میموری کمپائل سیلف چیک کے لیے انحصار کی classpath، `dir/*` کی حمایت |
| `gen.menu.outlet` | `artifact` صرف مینو SQL اور روٹ کے ٹکڑے بناتا ہے؛ `internal` پلیٹ فارم کے اپنے `sys_menu` میں بھی لکھتا ہے |

---

## 11. دستاویزات کی رہنمائی

| دستاویز | مواد |
| --- | --- |
| `docs/代码生成器-操作手册.md` (چینی) | تعیناتی، پانچ منٹ میں آغاز، ٹیبل کنفیگریشن، بیچ انٹیک، ٹیمپلیٹ مینجمنٹ، لیجر، API کیٹلاگ، پائپ لائن کا مکمل عمل (حقیقی اسکرین شاٹس کے ساتھ) |
| `docs/典型场景操作指南-演示后台demo.md` (چینی) | 6 ٹیبلز جو 5 اقسام کے مخصوص منظرناموں کا احاطہ کرتے ہیں، قابلِ عمل ڈیمو اور حقیقی اجرا کے اسکرین شاٹس کے ساتھ |
| `docs/项目介绍.md` (چینی) | منصوبے کا تعارفی دستاویز، اسی ماخذ سے |
| `docs/代码生成器-Vx.x-规划.md` (چینی) | V3.1 → V7.3 کے مختلف ورژنز کی منصوبہ بندی اور خصوصیات کا جائزہ |
| `codegen-web/README.md` | فرنٹ اینڈ کنسول کے فوری آغاز کا حوالہ |

---

## 12. ورژنز کی تاریخی ارتقا

| ورژن | ورژن کا موضوع / منصوبہ بندی دستاویز | لینڈنگ کمیٹ |
| --- | --- | --- |
| V1.2 / V1.3 | ایک کلک جنریشن / بیچ / رول بیک؛ ڈف پیش منظر اور ساختی ہم آہنگی | — (صرف `src/api/gen.js` کے تبصروں میں) |
| V2.0 | متحرک روٹس (بیک اینڈ کا بھیجا ہوا مینو ٹری) | — |
| V3.0 / V3.1 | کثیر السسٹم لیجر؛ کثیر السسٹم کا مکمل چکر + پہلے خودکار ٹیسٹس | V3.1 (174 سطریں) |
| V4.2 | جنریشن کے نتائج قابلِ سراغ اور قابلِ رول بیک (تحریر کا لیجر) | V4.2 (292 سطریں) |
| V4.3 | ٹیمپلیٹ ریگریشن اور کوالٹی گارڈ ریلز | V4.3 (200 سطریں) |
| V4.4 | ایک ماسٹر کئی ڈیٹیل، کاسکیڈ تحریر کی تکمیل، ٹیمپلیٹ کی لینیں | V4.4 (154 سطریں) |
| V4.5 | A4 پرنٹ دستاویزات (کسی تیسرے فریق پر انحصار نہیں) | V4.5 (127 سطریں) |
| V5.0 | ایک جملے میں سسٹم بنائیں: پائپ لائن + AI ماڈلنگ + اسکیفولڈ بنیاد | — |
| V5.1 | DDL آڈٹ کالمز کی خودکار تکمیل | V5.1 (100 سطریں) |
| V5.2 | پائپ لائن میں سیڈ ڈیٹا کی ابتدائی مرحلہ | V5.2 (107 سطریں)، 84ec8dd |
| V5.5 | کثیر ماڈیول منصوبے کی جنریشن کی تکمیل | af73dd3 |
| V6.0 | مائیکرو سروسز کی سہولیات (Nacos / Gateway / Feign، تیسری حالت micro) | V6.0 (111 سطریں)، 1deecbd |
| V6.1 | Activiti ورک فلو کا دوہرا انجن | V6.1 (100 سطریں)، 02b671e |
| V6.2 | مصنوعات کی ترسیل کا رخ (CLI / تعیناتی مصنوعات / کنفیگریشن سیکیورٹی) | V6.2 (114 سطریں)، 02b671e |
| V6.3 | پیمنٹ کیپابیلیٹی پیک (WeChat / Alipay + Mock) | V6.3 (104 سطریں)، 1c4ee6a، 22eede5 |
| V6.4 | اجازت و سیکیورٹی کی بنیاد (token کی مستقل مزاجی / BCrypt / API اجازتیں / لاگ ان کا تحفظ) | V6.4 (107 سطریں)، 007a202 |
| V6.5 | موبائل uni-app (H5 + WeChat Mini Program) | V6.5 (105 سطریں)، 779ac41 |
| V6.6 | فائل کیپابیلیٹی پیک | 98f3c09 |
| V6.7 | مصنوعات کے ٹیسٹ کی فیکٹری قبولیت (test_enabled کی تین حالتیں + H2 ڈھانچہ) | V6.7 (134 سطریں)، 4e7d318 |
| V6.8 | مصنوعات کی دیکھ بھال کی صلاحیت (dryRun / محفوظ چھوڑنا / برانڈ کی پیرامیٹرائزیشن) | V6.8 (141 سطریں)، be6f858 |
| V6.9 | پلیٹ فارم دستاویزات کا مرکز (بیک اینڈ بنیاد، فرنٹ اینڈ اسی بیچ میں مکمل) | — |
| V6.10 | پلیٹ فارم کی مشاہدہ پذیری: Actuator + میموری میٹرک ونڈو + ایمبیڈڈ مانیٹرنگ صفحہ | — |
| V7.0 | AI صفحہ اور مینو کی تجاویز (preview / apply) | V7.0 (94 سطریں)، 45f2670 |
| V7.1 | سیڈ ڈیٹا کی AI افزودگی (معانی AI کے ذمے، ساخت قواعد کے ذمے) | V7.1 (42 سطریں)، 5ca6e72 |
| V7.2 | پائپ لائن کی کامیابی کے بعد SQL مصنوعات کا `db/` میں محفوظ ہونا | eebff88 |
| **V7.3** | **ترسیل کا اعتبار: سیلف چیک کمپائل شدہ مصنوعات کے ٹیسٹ / SQL ترسیل کا متحد اخراجی راستہ / ٹیبل سطح کی AI تجاویز** | **V7.3 (138 سطریں)** |
| **V7.4** | قابلِ تکرار ترسیل: خالی ڈیٹابیس سے تعیناتی ممکن، ہر کمیٹ کے چلنے کی ضمانت | c306e29 |
| **V7.5** | پروجیکٹ کی زبان کنفیگریشن: ۲۰۶ زبانوں کی فہرست / ڈیفالٹ زبان / فعال زبانیں، تیار شدہ کوڈ میں lang اور dir کا داخلہ | 7a9afa0 + abac56d |
| **V8.0** | مکمل صفحہ i18n: ۲۰۶ زبانوں کا فریم ورک (۸ پیشہ ورانہ ترجمہ شدہ)، OFF صفر فرق معاہدے کے ساتھ دوہرا i18n | 9e5dd57 → 7d57aea |
| **V8.1** | معیار کی مضبوطی: آف لائن معاہدہ ہارنس (۹ موڈ، OFF صفر فرق) + i18n-core یونٹ ٹیسٹ + CI گیٹ + ایماندار README تقسیم (فریم ورک ۲۰۶ / ترجمہ شدہ ۸) + check-locale-keys.mjs | 93a12d5 + e49330b |
| **V9.0** | تیار شدہ artifacts کو Vue 3 + Element Plus + Vite پر جدید بنایا گیا؛ رن ٹائم پر تصدیق شدہ (۴۰/۴۰، کامیاب vite build، ۱۴ اسکرین شاٹس بشمول ar-SA RTL)؛ ۳ رن ٹائم خرابیاں درست کی گئیں | 93a12d5 + e49330b  |
| **V9.1** | **دیکھ بھال کے لیے ری فیکٹرنگ · `GenScaffoldServiceImpl` 5,072 → 931 lines / 8 Writers; generated output byte-identical (new vs old jar: 119 + 62 files, `diff -r` empty); 312/312 tests; offline i18n contract 9/9** | 654b8e0 → b0d081e  |
| **V9.2** | **ٹیسٹ سینٹر اور تصدیقی مرکز · Test Center (7 tables: env/suite/case/dataset/run/result/schedule) + Verification Center (tc_run/tc_case_result/tc_artifact, 9 suites S1-S9, single-run 409 lock, `codegen.testcenter/v1`); 373/373 tests; 206/206 locales; output byte-identical** | V9.2 release, **موجودہ ورژن** |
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
| **V9.18** | **تیاری کا معیار اور دیکھ بھال: ٹیمپلیٹ اثر کا پیش منظر اور child_save_mode (0 = مکمل تبدیلی، 1 = سہ رخی ضم؛ mode 0 بائٹ بہ بائٹ یکساں)، نیز S8 اسکرین شاٹس اور S9 ڈائریکٹری diff توثیقی مرکز اور CI گیٹ میں۔** | a5f5b10 |
| **V9.19** | **بڑے پیمانے پر ماڈلنگ: confirm پر بیچ DDL (ڈیفالٹ 50، 7 یونٹ ٹیسٹ)، i18n کوریج 12 زبانیں × 60 کلیدیں 100% (چار نئے تراجم) اور بیرونی ڈائریکٹری کے ساتھ ZIP/JSON درآمد/برآمد والا ٹیمپلیٹ مارکیٹ کا نمونہ۔** | 0863a1f |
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

> **V6.10 پلیٹ فارم کی مشاہدہ پذیری**: Actuator + Micrometer شامل، ہر 5 سیکنڈ پر نمونہ لے کر میموری کے رنگ بفر میں لکھا جاتا ہے (30 منٹ کی ونڈو محفوظ)، نیز نیا ایمبیڈڈ «سسٹم مانیٹرنگ» صفحہ — بیک اینڈ `/monitor/*` ایگریگیشن انٹرفیس + فرنٹ اینڈ ECharts پینل۔ صرف وائٹ لسٹ شدہ `health/info/metrics` اینڈ پوائنٹس کی اجازت ہے، `/actuator/health` بغیر token ہے، جبکہ `metrics` وغیرہ کے لیے تصدیق ضروری ہے؛ `env/beans/heapdump/threaddump/loggers` کبھی ظاہر نہیں کیے جاتے۔ نمونہ لینے کی ونڈو صرف عمل (process) کے اندر ہے، دوبارہ آغاز پر ختم ہو جاتی ہے اور متعدد مثالوں میں مشترک نہیں۔ تفصیل کے لیے دیکھیں `docs/可观测性说明.md` (چینی)۔

## 13. منصوبے کی موجودہ حیثیت

- موجودہ منصوبہ بندی کی ورژن لائن **V9.8** تک پہنچ چکی ہے، صلاحیتیں مسلسل بڑھ رہی ہیں (AI ماڈلنگ، سیڈ ڈیٹا کی افزودگی، کیپابیلیٹی پیک کا نظام وغیرہ)۔
- ساتھ ساتھ ڈیمو منصوبہ `demo_admin` (بیک اینڈ 8140 / فرنٹ اینڈ 9040) تیار ہے، جو ٹری / CRUD / ماسٹر-ڈیٹیل / صرف پڑھنے / پرنٹ کے تمام منظرناموں کا احاطہ کرتا ہے اور آزادانہ چل کر تصدیق ہو سکتا ہے۔
- دونوں ریپوزٹریاں Gitee پر میزبانی شدہ ہیں: `https://gitee.com/hustxiayuhong/CodeGen.git`

---

## 14. مصنف اور تکنیکی معاونت

- **مصنف**: چینی پروگرامر (آزاد ڈویلپر)
- **ای میل**: `hustxiayuhong@126.com`
- **تکنیکی معاونت**: براہِ کرم ای میل **چینی زبان** میں لکھیں اور مسئلے کی تفصیل، ماحول (JDK / MySQL / ورژن) اور دوبارہ پیدا کرنے کے مراحل شامل کریں

> میں ہر ای میل پڑھتا ہوں اور جواب دیتا ہوں۔ بگ رپورٹس، تجاویز اور تعاون کی درخواستیں خوش آئند ہیں۔

---

## 15. اسی طرح کے ٹولز کے ساتھ موازنہ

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
