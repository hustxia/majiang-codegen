# Majiang · Trình tạo mã (CodeGen) — Giới thiệu dự án

**Live demo:** [hustxia.github.io/majiang-codegen](https://hustxia.github.io/majiang-codegen/) · **Source:** [github.com/hustxia/majiang-codegen](https://github.com/hustxia/majiang-codegen)

[![verify](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml) [![License: Apache-2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)


<details>
<summary>All languages / 全部语言（48）</summary>

> Languages: [简体中文](README_ZH.md) · [繁體中文](README_ZH_TW.md) · [English](README.md) · [日本語](README_JA.md) · [한국어](README_KO.md) · [Türkçe](README_TR.md) · [Русский](README_RU.md) · **Tiếng Việt** · [ไทย](README_TH.md) · [Deutsch](README_DE.md) · [Español](README_ES.md) · [Français](README_FR.md) · [Українська](README_UK.md) · [Polski](README_PL.md) · [Português (Brasil)](README_PT_BR.md) · [Português](README_PT.md) · [العربية](README_AR.md) · [فارسی](README_FA.md) · [Bahasa Indonesia](README_ID.md) · [Italiano](README_IT.md) · [Ελληνικά](README_EL.md) · [മലയാളം](README_ML.md) · [Roman Urdu](README_UR_ROMA.md) · [اردو](README_UR.md) · [Română](README_RO.md) · [Български](README_BG.md) · [हिन्दी](README_HI.md) · [বাংলা](README_BN.md) · [Nederlands](README_NL.md) · [Svenska](README_SV.md) · [Dansk](README_DA.md) · [Suomi](README_FI.md) · [Norsk](README_NO.md) · [Čeština](README_CS.md) · [Magyar](README_HU.md) · [Hrvatski](README_HR.md) · [Slovenčina](README_SK.md) · [Slovenščina](README_SL.md) · [Eesti](README_ET.md) · [עברית](README_HE.md) · [தமிழ்](README_TA.md) · [తెలుగు](README_TE.md) · [မြန်မာ](README_MY.md) · [ខ្មែរ](README_KM.md) · [Filipino](README_TL.md) · [Kiswahili](README_SW.md) · [Հայերեն](README_HY.md) · [ქართული](README_KA.md)

</details>


---

> Một công cụ sinh mã đa dự án cho **Spring Boot + Vue**: bắt đầu từ cấu trúc bảng cơ sở dữ liệu, tạo ra mã nghiệp vụ **có thể biên dịch, chạy được, sẵn sàng menu và quyền** ở cả front-end và back-end, đồng thời xử lý toàn bộ quy trình giao hàng: ghi đĩa, sao lưu, ghi sổ và khôi phục (rollback).

GitHub: https://github.com/hustxia/majiang-codegen

## 1. Đây là gì

CodeGen là một "nhà máy mã" theo hướng dẫn bởi bảng dữ liệu. Đưa các bảng nghiệp vụ của bạn vào (qua nhập CSDL hoặc dán DDL), cấu hình trường và các công tắc sinh mã, sau đó nhấn "Generate" — nó sẽ tạo ra Entity/Mapper/Service/Controller/DTO/VO ở back-end, `api.js` và các trang Vue ở front-end, menu và route, thậm chí cả trang in A4 và khung kiểm thử tích hợp, rồi ghi an toàn vào dự án đích của bạn.

Nó không chỉ "nhả ra mã" — mà là một **quy trình giao hàng có cổng chất lượng và khả năng rollback**:

```
Table intake (DB import / DDL)
   → Field & switch configuration (with AI recommendations)
      → One-click generation: self-check → backup → write to disk → compile/validate → register menu → rebuild routes
         → Ledger bookkeeping → rollback-capable
```

---

## 2. Người dùng là ai, và họ dùng thế nào

| Người dùng | Nhu cầu điển hình | Đường dẫn nền tảng cung cấp |
| --- | --- | --- |
| Lập trình viên back-end | Có một loạt bảng (hoặc DDL) và muốn nhanh chóng dựng CRUD | Trang cấu hình bảng: nhập → cấu hình trường → sinh một cú nhấp |
| Lập trình viên full-stack / độc lập | Muốn xây dựng trọn vẹn một hệ thống từ con số 0 (gồm đăng nhập, quyền, từ điển) | Trang pipeline: dựng hệ thống bằng một câu |
| Trưởng nhóm | Muốn thống nhất phong cách mã, quy tắc viết mã, cấu trúc thư mục | Quản lý hệ thống: một hệ thống = một cấu hình đầu ra, áp dụng hàng loạt |
| Người bảo trì nền tảng | Muốn đổi template mà không đổi mã | Quản lý template: chỉnh sửa trực tuyến, lưu là có hiệu lực, hỗ trợ rollback lịch sử |
## 3. Những vấn đề nó giải quyết

| Điểm đau | CodeGen làm gì |
| --- | --- |
| "Địa ngục" CRUD lặp lại — hàng đống mã khuôn mẫu cho mỗi bảng | Công tắc từng bảng sinh toàn bộ front/back-end chỉ bằng một cú nhấp, bao gồm CRUD, phân trang, xác thực, nhập/xuất |
| Front/back-end lệch trường & API gây sửa lỗi tích hợp vô tận | Cùng một siêu dữ liệu bảng điều khiển cả API back-end và trang front-end — không trôi dạt ngữ nghĩa |
| Quy ước nhóm khó thống nhất; mỗi người một phong cách | Template chính là quy ước: 22 template FreeMarker quản lý tập trung, chỉnh sửa trực tuyến kèm rollback phiên bản |
| Trình sinh "ghi đè rồi mất" logic viết tay | Cơ chế merge khối đánh dấu: giữ lại mã viết tay, chỉ thay thế vùng được sinh |
| Mã sinh ra chưa tin cậy cho đến lúc biên dịch | Tự kiểm tra biên dịch trong bộ nhớ (dùng `javac` thật), kiểm tra hợp đồng cấu trúc, xem trước diff trên đĩa — không biên dịch thì không ghi đĩa |
| Dựng hệ thống mới từ con số 0 tốn thời gian | Pipeline "dựng hệ thống bằng một câu": tạo DB → scaffold → sinh → đóng gói → đăng ký menu, tự động hoàn toàn |

---

## 4. Bản đồ năng lực

- **Nạp bảng**: phân tích DDL, nhập trực tiếp từ CSDL, trình hướng dẫn nhập hàng loạt, tự suy cấu hình cột (điều khiển / xác thực / từ điển / quan hệ).
- **Hình dạng bảng**: bảng đơn, bảng cây (API cây + lưới cây), bảng cha-con (lưu cùng giao dịch + tab chi tiết), bảng trung gian nhiều-nhiều.
- **Sản phẩm sinh ra**: Entity / Mapper / Service / Controller / DTO / VO + `api.js` + trang Vue + trang in A4 + khung kiểm thử tích hợp.
- **Tăng cường nghiệp vụ**: dropdown quan hệ, dịch từ điển, che dữ liệu, kiểm tra duy nhất, liên kết form, quyền phạm vi dữ liệu, nhập/xuất Excel, quy trình phê duyệt, gói năng lực thanh toán / tệp / di động.
- **Cổng chất lượng**: tự kiểm tra biên dịch trong bộ nhớ (dùng `javac` thật), kiểm tra hợp đồng cấu trúc, kiểm tra nhất quán quyền, xem trước diff trên đĩa, xác thực thật sự các sản phẩm front-end.
- **Hạ cánh an toàn**: ghi đĩa + sao lưu hàng loạt `.gen-backup`, merge khối đánh dấu để giữ mã viết tay, sổ `gen_output` 4 trạng thái (tạo / gộp / bỏ qua / lỗi), rollback lịch sử.
- **Cách ly đa hệ thống**: mỗi dự án đích là một "cấu hình hệ thống" (đường dẫn front/back, tên package, tiền tố gateway, classpath phụ thuộc, mặc định công tắc sinh) — phục vụ nhiều dự án song song.
- **Tăng cường AI**: dựng hệ thống bằng một câu (mô hình hóa AI), tăng cường dữ liệu hạt giống bằng AI, cấu hình đề xuất AI từng bảng (xem trước diff + áp dụng có chọn).

---

## 5. Kịch bản điển hình

| Kịch bản | Mô tả |
| --- | --- |
| Bảng cây | Dữ liệu phân cấp như danh mục sản phẩm — tự động sinh API cây, lưới cây và dropdown chọn cha |
| CRUD bảng đơn | Khách hàng, sản phẩm,... — dropdown khóa ngoại + dịch từ điển + nhập/xuất có sẵn |
| Cha-con | Đơn bán hàng + chi tiết đơn — lưu cùng giao dịch, ngăn kéo chi tiết hai tab (thông tin chính / chi tiết) |
| Chỉ đọc / thống kê | Luân chuyển tồn kho,... — tắt công tắc ghi, chỉ truy vấn và xuất |
| In tài liệu | Tích chọn công tắc "print" để sinh trang in A4 và route, kèm header + bảng chi tiết |
| Dựng hệ thống một câu | Mô tả miền nghiệp vụ — AI tạo DB & bảng + scaffold + sinh đầy đủ + đăng ký menu trong một lần |

> Mọi kịch bản đều có demo chạy được (dự án `demo_admin`) kèm ảnh chụp màn hình — xem `docs/典型场景操作指南-演示后台demo.md` (tiếng Trung).

---

## 6. Quy trình cốt lõi

```
┌─────────────┐   ┌───────────────────┐   ┌──────────────────────────────────────────────────┐
│ Table intake │ → │ Field/switch conf. │ → │ One-click generate (self-check→backup→write→     │ → │ Ledger · Rollback │
│              │   │                    │   │ compile→menu→route)                              │   │                   │
└─────────────┘   └───────────────────┘   └──────────────────────────────────────────────────┘
  DB import/DDL     controls/validation     Lands on disk only after all quality gates pass;      Batch-level traceability
                    /dictionaries           hand-written code is preserved
```

- **Xem trước diff**: các sản phẩm sinh ra được so sánh từng tệp với trạng thái đĩa hiện tại; bạn xác nhận trước khi ghi, tránh ghi đè ngoài ý muốn.
- **Sổ sinh mã**: mỗi tệp ghi lại hành động, số byte, MD5 và vị trí sao lưu; toàn bộ lô có thể rollback.

---

## 7. Dựng hệ thống bằng một câu (Pipeline)

Một năng lực cao cấp nhắm đến "dựng back-end từ đầu". Sau khi bạn mô tả miền nghiệp vụ, pipeline tự động tiến qua 5 giai đoạn:

| Giai đoạn | Ý nghĩa |
| --- | --- |
| `CHECK` | Xác thực cấu hình dự án đích và classpath phụ thuộc |
| `WRITE` | Tạo CSDL & bảng, ghi scaffold và các sản phẩm sinh ra |
| `COMPILE` | Back-end `mvn package` / build front-end, tự kiểm tra biên dịch trong bộ nhớ |
| `MENU` | Sinh và đăng ký quyền menu (hai đầu ra: SQL sản phẩm / ghi trực tiếp nội bộ) |
| `ROUTE` | Xây lại các mảnh route front-end |

Bất kỳ giai đoạn nào thất bại sẽ dừng ngay lập tức với lỗi dễ đọc để dễ định vị.

---

## 8. Kiến trúc hệ thống

Tách biệt front-end và back-end, hai kho lưu trữ phối hợp:

| Kho | Vai trò | Stack |
| --- | --- | --- |
| `codegen-server` | Back-end: engine sinh, template, xác thực, sổ, pipeline | Java 21 · Spring Boot 3.2.5 · MyBatis-Plus 3.5.5 · FreeMarker · JWT · MySQL 8 · springdoc-openapi |
| `codegen-web` | Front-end: bảng điều khiển (cấu hình bảng / template / sổ / quản lý hệ thống) | Vue 2.7 · Element UI (platform console only; generated projects use Vue 3 + Element Plus + Vite) · axios · Vue Router (chế độ history) |

Phân lớp back-end:

```
controller/    API layer (Gen* generation chain / Sys* system management / pipeline)
service/impl/  Core implementations (generation chain, template engine, merge, validation, pipeline execution)
util/          Template engine, model assembly, marker-block merge, self-check compilation
config/        Output config, self-check config, template seeder
common/        Result / BaseEntity / exceptions / audit
resources/gen-templates/   22 FreeMarker templates (backend / frontend / shared / test groups)
```

**Năng lực nền tảng mà dự án đích phải cung cấp** (trình sinh chỉ tạo mã nghiệp vụ; thiếu nền tảng sẽ thất bại âm thầm):

1. Plugin phân trang MyBatis-Plus (`PaginationInnerInterceptor`)
2. Các lớp nền tảng như `Result` / `BaseEntity` / `PageQuery` (tiền tố package phải khớp `root-package`)
3. `utils/request.js` front-end có `toPageData` (chuyển `Page{records,total}` thành `{list,total}`)
4. Các phụ thuộc `springdoc-openapi-starter-webmvc-ui` (mã sinh dùng `@Operation`) và `poi-ooxml` (Excel)

---

## 9. Tổng quan công nghệ

| Khía cạnh | Lựa chọn |
| --- | --- |
| Ngôn ngữ / framework back-end | Java 21 / Spring Boot 3.2.5 |
| Persistence | MyBatis-Plus 3.5.5 |
| Template engine | FreeMarker (22 template hạt giống, chỉnh sửa trực tuyến + rollback phiên bản) |
| Bảo mật | Xác thực JWT |
| Cơ sở dữ liệu | MySQL 8 |
| Front-end (generated projects) | Vue 3 + Element Plus + Vite |
| Front-end (platform console) | Vue 2.7 + Element UI |
| Local AI | qwen2.5-coder:7b (mô hình hóa / cấu hình đề xuất / tăng cường dữ liệu hạt giống) |
| API docs | springdoc-openapi (Swagger UI) |

---

## 10. Bắt đầu nhanh

### 1. Tạo cơ sở dữ liệu (13 bảng nền tảng + tài khoản mặc định admin/admin123)

```bash
mysql -uroot -p -e "CREATE DATABASE gen_platform DEFAULT CHARSET utf8mb4;"
mysql -uroot -p gen_platform < docs/sql/V1.0__init.sql
```

### 2. Cấu hình dự án đích

Sao chép mẫu cấu hình và chỉnh sửa theo đường dẫn local của bạn:

```bash
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
```

`application-local.yml` bị loại trừ bởi `.gitignore` và sẽ không được commit. Các cài đặt chính:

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

Xuất thư mục phụ thuộc tự kiểm tra như sau:

```bash
cd your-target/demo-server
mvn dependency:copy-dependencies -DoutputDirectory=../demo-lib
```

### 3. Khởi chạy back-end

```bash
mvn package -DskipTests
java -jar target/codegen-server.jar
```

Dịch vụ mặc định dùng port **8120**; tài liệu API tại `/swagger-ui/index.html`.

### 4. Khởi chạy front-end

```bash
cd ../codegen-web
npm install
npm run serve
```

Front-end mặc định dùng port **9530**, proxy `/dev-api` tới port 8120 của back-end. Tài khoản mặc định `admin / admin123`.

### 5. Các mục cấu hình chính

| Cài đặt | Mô tả |
| --- | --- |
| `gen.output.*` | Đường dẫn ghi sản phẩm, tên package, ánh xạ module |
| `gen.selfcheck.classpath` | Classpath phụ thuộc cho tự kiểm tra biên dịch trong bộ nhớ, hỗ trợ `dir/*` |
| `gen.menu.outlet` | `artifact` chỉ sinh SQL menu & mảnh route; `internal` còn ghi `sys_menu` của nền tảng |

---

## 11. Bản đồ tài liệu

| Tài liệu | Nội dung |
| --- | --- |
| `docs/代码生成器-操作手册.md` (tiếng Trung) | Triển khai, bắt đầu 5 phút, cấu hình bảng, nhập hàng loạt, quản lý template, sổ, danh mục API, pipeline đầy đủ (có ảnh) |
| `docs/典型场景操作指南-演示后台demo.md` (tiếng Trung) | 6 bảng bao phủ 5 kịch bản điển hình, kèm demo chạy được và ảnh chụp thực tế |
| `docs/项目介绍.md` | Tài liệu giới thiệu dự án, cùng nguồn với tệp này |
| `docs/代码生成器-Vx.x-规划.md` | Kế hoạch phiên bản và danh mục tính năng từ V3.1 → V7.3 |
| `codegen-web/README.md` | Tham khảo khởi động nhanh bảng điều khiển front-end |

---

## 12. Lịch sử phiên bản

| Phiên bản | Chủ đề / tài liệu kế hoạch | Commit triển khai |
| --- | --- | --- |
| V1.2 / V1.3 | Sinh một cú nhấp / hàng loạt / rollback; xem trước diff & đồng bộ cấu trúc | — (chỉ trong bình luận `src/api/gen.js`) |
| V2.0 | Route động (cây menu do back-end cung cấp) | — |
| V3.0 / V3.1 | Sổ đa hệ thống; vòng lặp đa hệ thống + các test tự động đầu tiên | V3.1 (174 dòng) |
| V4.2 | Kết quả sinh có thể truy vết, rollback được (ghi sổ) | V4.2 (292 dòng) |
| V4.3 | Hồi quy template & hàng rào bảo vệ chất lượng | V4.3 (200 dòng) |
| V4.4 | Một-chính-nhiều-phụ, hoàn thiện ghi cascade, làn template | V4.4 (154 dòng) |
| V4.5 | Tài liệu in A4 (không phụ thuộc bên thứ ba) | V4.5 (127 dòng) |
| V5.0 | Dựng hệ thống một câu: pipeline + mô hình hóa AI + cơ sở scaffold | — |
| V5.1 | Tự động bổ sung cột audit DDL | V5.1 (100 dòng) |
| V5.2 | Bước khởi tạo dữ liệu hạt giống pipeline | V5.2 (107 dòng), 84ec8dd |
| V5.5 | Hoàn thiện sinh dự án đa module | af73dd3 |
| V6.0 | Hạ tầng microservice (Nacos / Gateway / Feign, chế độ thứ ba "micro") | V6.0 (111 dòng), 1deecbd |
| V6.1 | Dual engine quy trình Activiti | V6.1 (100 dòng), 02b671e |
| V6.2 | Bề mặt giao hàng artifact (CLI / artifact triển khai / bảo mật cấu hình) | V6.2 (114 dòng), 02b671e |
| V6.3 | Gói năng lực thanh toán (WeChat / Alipay + Mock) | V6.3 (104 dòng), 1c4ee6a, 22eede5 |
| V6.4 | Đường cơ sở quyền & bảo mật (persist token / BCrypt / quyền API / bảo vệ đăng nhập) | V6.4 (107 dòng), 007a202 |
| V6.5 | Mobile uni-app (H5 + WeChat Mini Program) | V6.5 (105 dòng), 779ac41 |
| V6.6 | Gói năng lực tệp | 98f3c09 |
| V6.7 | Chấp nhận nhà máy test artifact (test_enabled ba trạng thái + khung H2) | V6.7 (134 dòng), 4e7d318 |
| V6.8 | Khả năng bảo trì artifact (dryRun / skip được bảo vệ / tham số hóa thương hiệu) | V6.8 (141 dòng), be6f858 |
| V6.9 | Trung tâm tài liệu nền tảng (cơ sở back-end, front-end hoàn thành cùng lô) | — |
| V6.10 | Khả năng quan sát nền tảng: Actuator + cửa sổ metric trong bộ nhớ + trang giám sát nhúng | — |
| V7.0 | Đề xuất trang & menu AI (xem trước / áp dụng) | V7.0 (94 dòng), 45f2670 |
| V7.1 | Tăng cường dữ liệu hạt giống bằng AI (AI nắm ngữ nghĩa, quy tắc nắm cấu trúc) | V7.1 (42 dòng), 5ca6e72 |
| V7.2 | Sản phẩm SQL được ghi vào `db/` sau khi pipeline thành công | eebff88 |
| **V7.3** | **Độ tin cậy giao hàng: test artifact đã biên dịch tự kiểm / đầu ra SQL thống nhất / đề xuất AI từng bảng** | **V7.3 (138 dòng)** |
| **V7.4** | Giao hàng có thể lặp lại: triển khai từ CSDL rỗng, mọi commit đảm bảo chạy được | c306e29 |
| **V7.5** | Cấu hình ngôn ngữ dự án: danh sách 206 ngôn ngữ / ngôn ngữ mặc định / các ngôn ngữ bật, chèn lang & dir vào mã được tạo | 7a9afa0 + abac56d |
| **V8.0** | i18n toàn trang: khung 206 ngôn ngữ (8 bản dịch chuyên nghiệp), i18n hai luồng với hợp đồng zero-diff khi OFF | 9e5dd57 → 7d57aea |
| **V8.1** | Tăng cường chất lượng: harness hợp đồng offline (9 chế độ, zero-diff OFF) + unit test i18n-core + cổng CI + phân tách README trung thực (khung 206 / đã dịch 8) + check-locale-keys.mjs | 93a12d5 + e49330b |
| **V9.0** | Artifact được tạo hiện đại hóa lên Vue 3 + Element Plus + Vite; đã xác minh lúc runtime (40/40 assertion, vite build thành công, 14 ảnh chụp incl. ar-SA RTL); sửa 3 lỗi runtime | 93a12d5 + e49330b  |
| **V9.1** | **Tái cấu trúc để dễ bảo trì · `GenScaffoldServiceImpl` 5,072 → 931 lines / 8 Writers; generated output byte-identical (new vs old jar: 119 + 62 files, `diff -r` empty); 312/312 tests; offline i18n contract 9/9** | 654b8e0 → b0d081e  |
| **V9.2** | **Trung tâm kiểm thử & trung tâm xác minh · Test Center (7 tables: env/suite/case/dataset/run/result/schedule) + Verification Center (tc_run/tc_case_result/tc_artifact, 9 suites S1-S9, single-run 409 lock, `codegen.testcenter/v1`); 373/373 tests; 206/206 locales; output byte-identical** | V9.2 release, **phiên bản hiện tại** |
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
| **V9.18** | **Chất lượng sinh mã và bảo trì: xem trước ảnh hưởng mẫu và child_save_mode (0 = thay thế toàn bộ, 1 = hợp nhất ba chiều; mode 0 giữ nguyên từng byte), cùng ảnh chụp S8 và diff thư mục S9 trong trung tâm kiểm định và cổng CI.** | a5f5b10 |
| **V9.19** | **Mô hình hóa quy mô lớn: DDL theo lô khi confirm (mặc định 50, 7 unit test), độ phủ i18n 12 ngôn ngữ × 60 khóa đạt 100% (bốn bản dịch mới) và nguyên mẫu chợ mẫu với thư mục ngoài cùng nhập/xuất ZIP/JSON.** | 0863a1f |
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

> **V6.10 Khả năng quan sát nền tảng**: tích hợp Actuator + Micrometer, lấy mẫu mỗi 5 giây vào bộ đệm vòng trong bộ nhớ (cửa sổ 30 phút), cộng thêm trang "System Monitor" nhúng mới — API tổng hợp back-end `/monitor/*` + panel ECharts front-end. Chỉ các endpoint `health/info/metrics` được whitelist; `/actuator/health` không cần token trong khi `metrics` v.v. yêu cầu xác thực; `env/beans/heapdump/threaddump/loggers` không bao giờ được phơi bày. Cửa sổ lấy mẫu chỉ trong một tiến trình, mất khi khởi động lại, và không chia sẻ giữa các instance. Xem `docs/可观测性说明.md` (tiếng Trung) để biết chi tiết.

## 13. Trạng thái dự án

- Dòng phiên bản đã lên kế hoạch hiện tại đã đạt **V9.8** (năng lực tiếp tục lặp: mô hình hóa AI, tăng cường dữ liệu hạt giống, hệ thống gói năng lực,...).
- Dự án demo đi kèm `demo_admin` (back-end 8140 / front-end 9040) bao phủ các kịch bản cây / CRUD / cha-con / chỉ đọc / in, chạy độc lập để xác minh.
- Cả hai kho đều được host trên Gitee: `https://gitee.com/hustxiayuhong/CodeGen.git`

---

## 14. Tác giả & Hỗ trợ

- **Tác giả**: một lập trình viên người Trung Quốc (nhà phát triển độc lập)
- **Email**: `hustxiayuhong@126.com`
- **Hỗ trợ kỹ thuật**: vui lòng viết email **bằng tiếng Trung**, bao gồm mô tả vấn đề, môi trường chạy (JDK / MySQL / phiên bản) và các bước tái hiện

> Tôi đọc và trả lời mọi email. Báo cáo lỗi, yêu cầu tính năng và thắc mắc hợp tác đều được chào đón.

---

## 15. So sánh với các công cụ tương tự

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
