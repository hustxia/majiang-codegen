# 碼匠（マージャン）· コードジェネレーター（CodeGen）— プロジェクト紹介

**Live demo:** [hustxia.github.io/majiang-codegen](https://hustxia.github.io/majiang-codegen/) · **Source:** [github.com/hustxia/majiang-codegen](https://github.com/hustxia/majiang-codegen)

[![verify](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/hustxia/majiang-codegen/actions/workflows/verify.yml) [![License: Apache-2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)


<details>
<summary>All languages / 全部语言（48）</summary>

> Languages: [简体中文](README_ZH.md) · [繁體中文](README_ZH_TW.md) · [English](README.md) · **日本語** · [한국어](README_KO.md) · [Türkçe](README_TR.md) · [Русский](README_RU.md) · [Tiếng Việt](README_VI.md) · [ไทย](README_TH.md) · [Deutsch](README_DE.md) · [Español](README_ES.md) · [Français](README_FR.md) · [Українська](README_UK.md) · [Polski](README_PL.md) · [Português (Brasil)](README_PT_BR.md) · [Português](README_PT.md) · [العربية](README_AR.md) · [فارسی](README_FA.md) · [Bahasa Indonesia](README_ID.md) · [Italiano](README_IT.md) · [Ελληνικά](README_EL.md) · [മലയാളം](README_ML.md) · [Roman Urdu](README_UR_ROMA.md) · [اردو](README_UR.md) · [Română](README_RO.md) · [Български](README_BG.md) · [हिन्दी](README_HI.md) · [বাংলা](README_BN.md) · [Nederlands](README_NL.md) · [Svenska](README_SV.md) · [Dansk](README_DA.md) · [Suomi](README_FI.md) · [Norsk](README_NO.md) · [Čeština](README_CS.md) · [Magyar](README_HU.md) · [Hrvatski](README_HR.md) · [Slovenčina](README_SK.md) · [Slovenščina](README_SL.md) · [Eesti](README_ET.md) · [עברית](README_HE.md) · [தமிழ்](README_TA.md) · [తెలుగు](README_TE.md) · [မြန်မာ](README_MY.md) · [ខ្មែរ](README_KM.md) · [Filipino](README_TL.md) · [Kiswahili](README_SW.md) · [Հայերեն](README_HY.md) · [ქართული](README_KA.md)

</details>


<details>
<summary>All languages / 全部语言（48）</summary>

> 言語: [中文](README_ZH.md) · [English](README.md) · **日本語** · [Português](README_PT.md) · [Español](README_ES.md) · [한국어](README_KO.md) · [Français](README_FR.md) · [Deutsch](README_DE.md) · [हिन्दी](README_HI.md) · [العربية](README_AR.md) · [বাংলা](README_BN.md) · [Русский](README_RU.md) · [اردو](README_UR.md)

</details>


---

> **Spring Boot + Vue** 向けのマルチプロジェクト対応コードジェネレーター。データベースのテーブル構造を出発点として、**コンパイル可能・そのまま実行可能・メニュー権限付き**のフロントエンド／バックエンド業務コードを生成し、ディスクへの書き込み、バックアップ、台帳記録、ロールバックまでの完全なデリバリーループを担います。

GitHub: https://github.com/hustxia/majiang-codegen

## 1. これは何か

CodeGen は「テーブルを源とする」コード工場です。業務テーブルを取り込むだけ（DB 接続インポート、または DDL を貼り付け）で、フィールドと生成スイッチを設定し、「生成」ボタンを押せば、バックエンドの Entity／Mapper／Service／Controller／DTO／VO、フロントエンドの `api.js` と Vue ページ、メニューとルーティング、さらには A4 印刷ページや結合テストのスケルトンまでをすべて生成し、安全にターゲットプロジェクトへ書き込みます。

単に「コードを吐き出す」だけでなく、**品質ゲートとロールバック能力を備えたデリバリーパイプライン**です：

```
テーブル取込（DB インポート / DDL）
   → フィールド／スイッチ設定（AI レコメンド対応）
      → ワンクリック生成：セルフチェック → バックアップ → ディスク書込 → コンパイル／検証 → メニュー登録 → ルート再構築
         → 台帳記録 → ロールバック可能
```

---

## 2. 誰がユーザーで、どう使うか

| 利用者 | 典型的な要望 | プラットフォームが示す道筋 |
| --- | --- | --- |
| バックエンド開発者 | 手元に複数のテーブル（または DDL）があり、CRUD を手早く立ち上げたい | テーブル設定ページ：インポート → フィールド設定 → ワンクリック生成 |
| フルスタック／個人開発者 | ゼロから完全なシステム（ログイン・権限・辞書込み）を立ち上げたい | パイプライン ページ：一言でシステム構築 |
| チーム リーダー | コード スタイル、コーディング規約、ディレクトリ構造を統一したい | システム管理：1 システム ＝ 1 出力設定、一括で適用 |
| プラットフォーム管理者 | コードを変えずにテンプレートを変更したい | テンプレート管理：オンライン編集、保存で即時反映、履歴ロールバックに対応 |
## 3. どんな問題を解決するか

| 課題 | CodeGen のアプローチ |
| --- | --- |
| 繰り返しの CRUD 地獄 — テーブルごとに大量のボイラープレート | テーブル単位のスイッチでフロント・バック完全セットをワンクリック生成（CRUD・ページング・バリデーション・入出力込み） |
| 前後間のフィールド／API の不整合で結合テストが何度も手戻り | 同一のテーブルメタデータがバックエンド API とフロントエンド画面の両方を駆動 — 意味のズレはゼロ |
| チームの規約を統一しにくい | テンプレート＝規約。FreeMarker テンプレート 22 本を一元管理、オンライン編集とバージョン ロールバック対応 |
| 生成器が「上書きして消す」— 手書きコードが消える | マーカーブロック統合機構：手書きコードは保持され、生成領域だけが置換される |
| コンパイルするまで生成物を信用できない | メモリ内コンパイル セルフチェック（本物の `javac`）、構造コントラクト検査、ディスク diff プレビュー — コンパイルが通らなければディスクに書き込まない |
| 新規システムをゼロから足場構築するのは時間がかかる | パイプライン「一言でシステム構築」：DB 作成 → 足場 → 生成 → パッケージ → メニュー登録を全自動 |

---

## 4. コア機能の全体像

- **テーブル取込**：DDL パース、DB 直結インポート、一括取込ウィザード、列設定の自動推論（コントロール／バリデーション／辞書／リレーション）。
- **テーブル形態**：単一テーブル、ツリー テーブル（tree API ＋ツリーグリッド）、マスター・ディテール（同一トランザクション保存＋ディテールタブ）、多対多の中間テーブル。
- **生成物**：Entity／Mapper／Service／Controller／DTO／VO ＋ `api.js` ＋ Vue ページ ＋ A4 印刷ページ ＋ 結合テスト スケルトン。
- **業務強化**：リレーション ドロップダウン、辞書変換、マスキング、一意性チェック、フォーム連動、データ権限、Excel 入出力、承認ワークフロー、決済／ファイル／モバイル能力パック。
- **品質ゲート**：メモリ内コンパイル セルフチェック（本物の `javac`）、構造コントラクト検査、権限整合性チェック、ディスク diff プレビュー、フロントエンド生成物の実検証。
- **安全な着地**：ディスク書込 ＋ `.gen-backup` バッチ バックアップ、マーカーブロック統合による手書きコード保持、`gen_output` の 4 状態台帳（新規／統合／スキップ／失敗）、履歴ロールバック。
- **マルチシステム分離**：各ターゲットプロジェクトは 1 つの「システム設定」（前後のパス、パッケージ名、ゲートウェイ プレフィックス、依存 classpath、生成スイッチの既定値）であり、複数プロジェクトを並行運用できます。
- **AI 強化**：一言でシステム構築（AI モデリング）、シードデータの AI 強化、テーブル単位の AI 推奨設定（diff プレビュー＋チェックして適用）。

---

## 5. 典型的なユースケース

| シナリオ | 説明 |
| --- | --- |
| ツリー テーブル | 商品カテゴリなど階層データ — tree API、ツリーグリッド、上位選択ドロップダウンを自動生成 |
| 単一テーブル CRUD | 顧客・商品など — 外部キー ドロップダウン＋辞書変換＋入出力をすぐ使える状態で提供 |
| マスター・ディテール | 販売注文＋注文明細 — 同一トランザクション保存、詳細ドロワーに 2 タブ（マスター情報／明細） |
| 参照専用／集計 | 在庫フローなど — 追加・変更・削除スイッチをオフ、照会と出力のみ |
| 印刷伝票 | 「印刷」スイッチをチェックすると A4 印刷ページとルートを生成、ヘッダー＋明細テーブル対応 |
| 一言でシステム構築 | 業務ドメインを記述するだけで、AI が DB・テーブル作成＋足場＋全量生成＋メニュー登録まで一気に実行 |

> 上記シナリオはすべて実行可能なデモ（`demo_admin` プロジェクト）とスクリーンショットを用意しています。詳細は `docs/典型场景操作指南-演示后台demo.md`（中国語）を参照してください。

---

## 6. コア ワークフロー

```
┌──────────────┐   ┌────────────────────┐   ┌────────────────────────────────────────────────────┐
│ テーブル取込  │ → │ フィールド／スイッチ │ → │ ワンクリック生成（セルフチェック→バックアップ→書込→  │ → │ 台帳 · ロールバック │
│              │   │ 設定               │   │ コンパイル→メニュー→ルート）                        │   │                    │
└──────────────┘   └────────────────────┘   └────────────────────────────────────────────────────┘
  DB取込／DDL        コントロール／検証／      品質ゲート全通過でのみディスク着地、                     バッチ単位の追跡
                     辞書                     手書きコードは保持
```

- **差分プレビュー**：生成物とディスク上の現状をファイル単位で diff、確認後に書き込むため誤上書きを防止。
- **生成台帳**：各ファイルのアクション、バイト数、MD5、バックアップ位置を記録し、バッチ全体のロールバックが可能。

---

## 7. 一言でシステム構築（Pipeline）

「ゼロからバックエンドを作る」ための高機能モードです。業務ドメインを記述すると、パイプラインが 5 段階を全自動で進行します：

| 段階 | 意味 |
| --- | --- |
| `CHECK` | ターゲットプロジェクトの設定と依存 classpath を検証 |
| `WRITE` | DB・テーブル作成、足場と生成物の書き込み |
| `COMPILE` | バックエンド `mvn package`／フロントエンド ビルド、メモリ内コンパイル セルフチェック |
| `MENU` | メニュー権限の生成と登録（二重出口：artifact SQL／internal 直書き） |
| `ROUTE` | フロントエンド ルート断片の再構築 |

いずれかの段階が失敗すると即座に中断し、読み取り可能なエラーを返します。

---

## 8. システム アーキテクチャ

フロントエンドとバックエンドを分離し、2 つのリポジトリが連携します：

| リポジトリ | 役割 | 技術スタック |
| --- | --- | --- |
| `codegen-server` | バックエンド：生成エンジン、テンプレート、検証、台帳、パイプライン | Java 21 · Spring Boot 3.2.5 · MyBatis-Plus 3.5.5 · FreeMarker · JWT · MySQL 8 · springdoc-openapi |
| `codegen-web` | フロントエンド：コンソール（テーブル設定／テンプレート／台帳／システム管理） | Vue 2.7 · Element UI (platform console only; generated projects use Vue 3 + Element Plus + Vite) · axios · Vue Router（history モード） |

バックエンドのレイヤー構成：

```
controller/    API 層（Gen* 生成チェーン／Sys* システム管理／パイプライン）
service/impl/  コア実装（生成チェーン、テンプレート エンジン、統合、検証、パイプライン実行）
util/          テンプレート エンジン、モデル組み立て、マーカーブロック統合、セルフチェック コンパイル
config/        出力設定、セルフチェック設定、テンプレート シーダー
common/        Result／BaseEntity／例外／監査
resources/gen-templates/   FreeMarker テンプレート 22 本（backend／frontend／shared／test グループ）
```

**ターゲットプロジェクトが自前で備えるべき基盤能力**（生成器は業務コードのみ生成。基盤が欠けると静かに故障します）：

1. MyBatis-Plus ページネーション プラグイン（`PaginationInnerInterceptor`）
2. `Result`／`BaseEntity`／`PageQuery` などの基盤クラス（パッケージ接頭辞は `root-package` と一致させること）
3. フロントエンド `utils/request.js` の `toPageData`（`Page{records,total}` を `{list,total}` に変換）
4. 依存関係 `springdoc-openapi-starter-webmvc-ui`（生成物は `@Operation` を使用）と `poi-ooxml`（Excel）

---

## 9. 技術スタック一覧

| 項目 | 選定 |
| --- | --- |
| バックエンド言語／フレームワーク | Java 21 / Spring Boot 3.2.5 |
| 永続化層 | MyBatis-Plus 3.5.5 |
| テンプレート エンジン | FreeMarker（シード テンプレート 22 本、オンライン編集＋バージョン ロールバック対応） |
| セキュリティ | JWT 認証 |
| データベース | MySQL 8 |
| フロントエンド (generated projects) | Vue 3 + Element Plus + Vite |
| フロントエンド (platform console) | Vue 2.7 + Element UI |
| ローカル AI | qwen2.5-coder:7b（モデリング／推奨設定／シードデータ強化） |
| API ドキュメント | springdoc-openapi（Swagger UI） |

---

## 10. クイック スタート

### 1. DB 作成（プラットフォーム テーブル 13 枚 ＋ 既定アカウント admin/admin123）

```bash
mysql -uroot -p -e "CREATE DATABASE gen_platform DEFAULT CHARSET utf8mb4;"
mysql -uroot -p gen_platform < docs/sql/V1.0__init.sql
```

### 2. ターゲットプロジェクトの設定

設定テンプレートをコピーし、ローカルのパスに合わせて修正：

```bash
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
```

`application-local.yml` は `.gitignore` で除外されており、コミットされません。主な設定項目：

```yaml
gen:
  output:
    backend-root: /path/to/your-target-project      # 生成物のディスク書込基準パス
    frontend-root: /path/to/your-target-project
    frontend-path: demo-web                          # monorepo の場合のフロントエンド サブディレクトリ
    backend-path: demo-server/src/main/java/com/demo
    package-name: com.demo
    root-package: com.demo                           # 生成物が基盤クラスを import する際の接頭辞
  selfcheck:
    classpath: /path/to/your-target-project/demo-lib/*
```

セルフチェック用の依存ディレクトリは次のようにエクスポートします：

```bash
cd your-target/demo-server
mvn dependency:copy-dependencies -DoutputDirectory=../demo-lib
```

### 3. バックエンド起動

```bash
mvn package -DskipTests
java -jar target/codegen-server.jar
```

サービスの既定ポートは **8120**、API ドキュメントは `/swagger-ui/index.html`。

### 4. フロントエンド起動

```bash
cd ../codegen-web
npm install
npm run serve
```

フロントエンドの既定ポートは **9530**、`/dev-api` はバックエンド 8120 にプロキシされます。既定アカウントは `admin / admin123`。

### 5. 主要な設定項目

| 設定 | 説明 |
| --- | --- |
| `gen.output.*` | 生成物の書込パス、パッケージ名、モジュール マッピング |
| `gen.selfcheck.classpath` | メモリ内コンパイル セルフチェックの依存 classpath、`dir/*` 形式対応 |
| `gen.menu.outlet` | `artifact` はメニュー SQL とルート断片のみ出力。`internal` はプラットフォーム自身の `sys_menu` にも書き込む |

---

## 11. ドキュメント ナビゲーション

| ドキュメント | 内容 |
| --- | --- |
| `docs/代码生成器-操作手册.md`（中国語） | デプロイ、5 分で開始、テーブル設定、一括取込、テンプレート管理、台帳、API 目録、パイプライン全フロー（実写スクリーンショット付き） |
| `docs/典型场景操作指南-演示后台demo.md`（中国語） | 6 テーブルで 5 種類の典型シナリオをカバー、実行可能デモと実跑スクリーンショット付き |
| `docs/项目介绍.md` | 本文と同源のプロジェクト紹介ドキュメント |
| `docs/代码生成器-Vx.x-规划.md` | V3.1 → V7.3 の各バージョン計画と機能棚卸し |
| `codegen-web/README.md` | フロントエンド コンソールのクイック スタート参考 |

---

## 12. バージョン履歴

| バージョン | テーマ／計画ドキュメント | 着地コミット |
| --- | --- | --- |
| V1.2 / V1.3 | ワンクリック生成／一括／ロールバック。diff プレビューと構造同期 | —（`src/api/gen.js` のコメントのみに記載） |
| V2.0 | 動的ルーティング（バックエンド配信のメニューツリー） | — |
| V3.0 / V3.1 | マルチシステム台帳。マルチシステム クローズドループ＋初の自動テスト | V3.1（174 行） |
| V4.2 | 生成結果の追跡・ロールバック可能化（書込台帳） | V4.2（292 行） |
| V4.3 | テンプレート回帰と品質ガードレール | V4.3（200 行） |
| V4.4 | 1 親多子、カスケード書込の完全化、テンプレート分離 | V4.4（154 行） |
| V4.5 | A4 印刷伝票（サードパーティ依存ゼロ） | V4.5（127 行） |
| V5.0 | 一言でシステム構築：パイプライン＋AI モデリング＋足場基盤 | — |
| V5.1 | DDL 監査列の自動補完 | V5.1（100 行） |
| V5.2 | パイプラインのシードデータ初期化ステップ | V5.2（107 行）、84ec8dd |
| V5.5 | マルチモジュール プロジェクト生成の仕上げ | af73dd3 |
| V6.0 | マイクロサービス基盤（Nacos／Gateway／Feign、第 3 モード micro） | V6.0（111 行）、1deecbd |
| V6.1 | Activiti ワークフロー デュアル エンジン | V6.1（100 行）、02b671e |
| V6.2 | 成果物デリバリー面（CLI／デプロイ物／設定セキュリティ） | V6.2（114 行）、02b671e |
| V6.3 | 決済能力パック（WeChat／Alipay＋Mock） | V6.3（104 行）、1c4ee6a、22eede5 |
| V6.4 | 権限・セキュリティ基線（token 永続化／BCrypt／API 権限／ログイン保護） | V6.4（107 行）、007a202 |
| V6.5 | モバイル uni-app（H5＋WeChat ミニプログラム） | V6.5（105 行）、779ac41 |
| V6.6 | ファイル能力パック | 98f3c09 |
| V6.7 | 成果物テスト出荷検査（test_enabled 3 値＋H2 スケルトン） | V6.7（134 行）、4e7d318 |
| V6.8 | 成果物の保守性（dryRun／保護スキップ／ブランド パラメータ化） | V6.8（141 行）、be6f858 |
| V6.9 | プラットフォーム ドキュメント センター（バックエンド基盤、フロントエンド同批仕上げ） | — |
| V6.10 | プラットフォーム可観測性：Actuator＋インメトリ指標ウィンドウ＋組込みモニターページ | — |
| V7.0 | AI ページ・メニュー レコメンド（preview／apply） | V7.0（94 行）、45f2670 |
| V7.1 | シードデータ AI 強化（AI が意味を、ルールが構造を担当） | V7.1（42 行）、5ca6e72 |
| V7.2 | パイプライン成功後の SQL デリバラブルを `db/` に書き出し | eebff88 |
| **V7.3** | **デリバリーの信頼性：セルフチェック コンパイル产物テスト／統一 SQL デリバリー出口／テーブル単位 AI レコメンド** | **V7.3（138 行）** |
| **V7.4** | 再現可能デリバリー：空 DB からでもデプロイ可能、全コミットで実行を保証 | c306e29 |
| **V7.5** | プロジェクト言語設定：206 言語リスト / デフォルト / 有効言語、生成物への lang・dir 注入 | 7a9afa0 + abac56d |
| **V8.0** | 全ページ i18n：206 言語フレームワーク（8 言語は精訳）、OFF ゼロ diff 契約のデュアルトラック i18n | 9e5dd57 → 7d57aea |
| **V8.1** | 品質強化：オフライン契約ハーネス（9 モード OFF ゼロ diff）+ i18n-core 単体テスト + CI ゲート + README の正直な分割（フレームワーク 206 / 精訳 8）+ check-locale-keys.mjs | 93a12d5 + e49330b |
| **V9.0** | 生成物を Vue 3 + Element Plus + Vite に近代化；ランタイム検証済み（40/40 アサーション、vite build 成功、ar-SA RTL 含む 14 スクリーンショット）；ランタイムで発見した 3 件の欠陥を修正 | 93a12d5 + e49330b  |
| **V9.1** | **保守性リファクタリング · `GenScaffoldServiceImpl` 5,072 → 931 lines / 8 Writers; generated output byte-identical (new vs old jar: 119 + 62 files, `diff -r` empty); 312/312 tests; offline i18n contract 9/9** | 654b8e0 → b0d081e  |
| **V9.2** | **テストセンターと検証ハブ · Test Center (7 tables: env/suite/case/dataset/run/result/schedule) + Verification Center (tc_run/tc_case_result/tc_artifact, 9 suites S1-S9, single-run 409 lock, `codegen.testcenter/v1`); 373/373 tests; 206/206 locales; output byte-identical** | V9.2 release, **現行バージョン** |
| **V9.3** | **Generated-artifact runtime fixes (3 Vue2 leftovers in templates broke V9.0 pages) + verification hub frontend integration + end-to-end one-sentence system run (self-check / subprocess paths / frontend startup / rerun cleanup); version-history source of truth synced to V9.3 across 96 multilingual docs** | 52f3bab / 8dabbd1 / 85e279c |
| **V9.4** | **One-sentence system staged confirmation: recommend (AI) -> edit/preview (same-source DDL, read-only) -> confirm (draft/DB) with per-stage gates; DDL preview shares the exact buildDdl assembler with DB execution so what you preview is what you get** | b3f0587 (incl. leftover intake) |
| **V9.5** | **AI table recommendation with human confirmation at `/gen/ai-build`: AI recommends table structures -> editable -> same-source DDL preview -> confirm to draft/DB; supplement mode diffs against the target system's existing tables with server-side hard dedup** | 570f6fc + 3104317 |
| **V9.6** | **Batched AI modeling jobs for large/huge systems: gen_ai_build_job + gen_ai_build_batch tables, conditional-update claim scheduler (2s tick, multi-worker, multi-instance safe), timeout reclaim & retry (900s / 2 retries), frontend 2s polling with per-batch progress; measured 11 batches / 70 tables / 8s (stub, 4 workers); pipeline-no collision fixed (4-digit seq + uk_no retry)** | 5a2bcac + ecbe2ba |
| **V9.7** | **Fast table creation: two-phase skeleton generation (AI lists table/comment/column names only; types & PKs filled by naming-semantics rules in TableSkeletonExpander — real-model measured 3m13s -> 54s, ~3.6x) + industry template library (e-commerce / ERP / CRM / CMS JSON packs, clone via the same assemblePlan funnel as AI, second-level, zero AI)** | d38ba7c + fd2440c |
| **V9.8** | **Multi-pipeline concurrent runs: PipelineRunGate (global max-running cap + same-project mutual exclusion; cross-system parallel safe) replacing the old single-thread executor + global AtomicBoolean; startup recovery marks orphaned `running` pipelines as failed after restart (real incident fixed); 462/462 tests green** | 157f5ca + 07e8607, **current** |
| **V9.9** | **業界テンプレートライブラリを 250+  packs / 19 カテゴリ / 2100+ テーブルに拡張：再利用可能なドメイン青写真＋生成スクリプト；一覧は軽量（テーブル明細なし）で明細はオンデマンド、カテゴリ絞り込み・検索対応；464/464 テスト成功** | pending, **current** |
| **V9.10** | **業界テンプレートのフィールド拡張：2191 テーブルに表の意味に応じた業務フィールド（コード/伝票番号/金額/連絡先/期間/本文/並び順/ステータス/備考）を追加、1 テーブル平均 6.12 → 7.87 列、ステータス 100% / 備考 96% / コード 82% カバー。意味的等価グループで重複列を防止；処方箋の create_time と監査列の衝突を修正；465/465 テスト成功** | pending, **current** |
| **V9.11** | **業界テンプレートを完全なシステムへ：各テンプレートに共通プラットフォーム表 15 枚（承認フロー/添付/操作ログ/タスク/メッセージ/辞書/設定）＋業界別表 10〜15 枚（19 カテゴリ計 248 枚）を追加。1 テンプレートあたり 29〜45 テーブル（平均 34.8、従来 8.6）、1 テーブルあたり 10〜20 列（平均 14.25、従来 7.87）；補助テーブルの意味を考慮したフィールド拡張；466/466 テスト成功** | pending, **current** |
| **V9.12** | **Dedicated smart-village template: village_affairs (85 tables / 1414 columns) covering household registration, land rights, three-asset management, party governance, three-affairs disclosure, convenience services, human settlement and sentiment analytics; dedicated generator script with Chinese column-comment dictionary, idempotent and audit-safe; generic deepening scripts skip dedicated templates; 467/467 tests green** | pending, **current** |
| **V9.13** | **Smart-village system hardening: replan menu into 12 business domains (replacing 'Other/66 pages'); seed data for 28 tables (98 menus, 5 users, household/land/asset/party/service/flow data, all interlinked); full approval flow verified end-to-end (submit 0-1, approve 1-2, reject 1-3). Fixed two generator defects: flow tables sys_flow_def/sys_flow_task id missing AUTO_INCREMENT (submit 500), auth filter not injecting userId (approve 403, audit create_by null); 3 anti-regression tests, 468/468 green** | 049027a, **current** |
| **V9.14** | **Smart-village UI & data hardening: Chinese field labels (52 foreign-key comments fixed at source + 129 page labels synced), 12 business-domain menu icons, real-time dashboard stats (DashboardController whitelist COUNT + 12 stat cards), demo data for all 90 business tables (100% coverage, real foreign-key links). Fixed 3 script-level pitfalls (invalid Map icon, date-rule misfire, English-token comments); 3 new contract tests, 474/474 green** | 039ae7e, **current** |
| **V9.15** | **データ可視化チャート機能パック（汎用・ドメイン非依存）：chart_enabled 三状態スイッチ（NULL/0=オフ、1=オン、オフ時は成果物バイト同一）；GenChartDeriver は列メタデータのみから円/折れ線/棒/ゲージを推論しドメインキーワードゼロ；テーブル単位の /{module}/stats 集約エンドポイント、生成時フィールドホワイトリストで SQL インジェクションを防止；ECharts チャートカード＋横断ダッシュボード、シリーズ色は --app-primary に追従；486/486 テスト成功、生成物 64 個の StatsController コンパイル成功、実ブラウザで 4 種類のチャートがコンソールエラー 0 で描画** | 69d5a06 (web 5097231), **current** |
| **V9.16** | **Try-it-in-minutes and demo experience: a multi-stage Dockerfile plus docker-compose (MySQL 8 healthcheck + codegen-server), 33 numerically ordered init scripts under scripts/docker/init (fixing the V9.15/V6.10 lexicographic pitfall), and the built-in V1.0 admin/admin123 seed so no extra seeding step is needed. A new H2 in-memory demo mode ships application-h2.yml (MODE=MySQL, 34 scripts in numeric order) with a SQL converter handling stored procedures and dynamic DDL; known limit: direct DB import and dictionary probing via information_schema are incomplete under H2. The showcase page converts 8 images from PNG to WebP (877KB to 332KB, 38%) with lazy loading and an analytics placeholder, and docs/quick-start-docker.md completes the path.** | d1ca428 |
| **V9.17** | **Capability-pack depth completion: five agents worked in parallel on payment, workflow, printing, security and uniqueness validation. Payment adds JSAPI/H5 ordering, refund result queries and pay_code table-level binding; workflow adds an SVG node progress chart, countersign/delegation and a lightweight process designer; printing supports print_title, landscape, RMB amount in words and CODE128 barcodes (QR placeholder); security adds API rate limiting, data-scope loading with a config page, password policy and kick notices; uniqueness validation aligns the 400 assertion between front and back end. Template-side contracts stay byte-identical to the V6.3/V4.5 baselines when switches are off, with V917PrintEnhanceTest, PayRefundContractTest and V917UniquenessAlignTemplateTest added; follow-up 6a83e79 regenerated Docker init No.35 and the H2 conversion script.** | 88da5ad, 6a83e79 |
| **V9.18** | **生成品質と保守性：テンプレート影響範囲プレビューと child_save_mode（0=全量置換、1=主キーによる三方向マージ、mode=0 はゼロ diff）を追加し、S8 スクリーンショットと S9 ディレクトリ diff を検証センターに組み込み CI ゲートに接続。** | a5f5b10 |
| **V9.19** | **モデリング大規模化の仕上げ：confirm 時の DDL をバッチ化（既定50、単体テスト7件）、i18n カバレッジが12言語×60キーで100%（4言語を追加精訳）、テンプレートマーケットの雛形（外部ディレクトリ、ZIP/JSON 入出力）を追加。** | 0863a1f |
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

> **V6.10 プラットフォーム可観測性**：Actuator ＋ Micrometer を統合し、5 秒ごとにサンプリングしてインメモリ リング バッファへ書き込み（30 分ウィンドウを保持）、組込み「システム モニター」ページを新設 — バックエンド `/monitor/*` 集約 API ＋ フロントエンド ECharts パネル。エンドポイントはホワイトリストで `health/info/metrics` のみ許可、`/actuator/health` は token 不要、`metrics` 等は要認証。`env/beans/heapdump/threaddump/loggers` は一切公開しません。サンプリング ウィンドウはプロセス内のみ、再起動で失われ、複数インスタンス間で共有されません。詳細は `docs/可观测性说明.md`（中国語）を参照。

## 13. プロジェクトの現状

- 現在の計画バージョン ラインは **V9.8** に達しており、能力は継続的に反復中（AI モデリング、シードデータ強化、能力パック体系など）。
- 付属デモ プロジェクト `demo_admin`（バックエンド 8140／フロントエンド 9040）が、ツリー／CRUD／マスター・ディテール／参照専用／印刷の全シナリオをカバーし、単独実行で検証可能。
- 両リポジトリは Gitee でホスト：`https://gitee.com/hustxiayuhong/CodeGen.git`

---

## 14. 作者・技術サポート

- **作者**：中国のプログラマー（個人開発者）
- **連絡先メール**：`hustxiayuhong@126.com`
- **技術サポート**：メールは**中国語**でお送りください。問題の内容、実行環境（JDK / MySQL / バージョン）、再現手順を添えてください

> いただいたメールはすべて拝見し、必ず返信します。不具合報告・機能要望・協業のご相談を歓迎します。

---

## 15. 類似ツールとの比較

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
