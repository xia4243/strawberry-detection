# イチゴ検出 — フルスタック AI Web アプリケーション

> 改良型 YOLOv8 をベースにイチゴの 4 段階の熟度を自動検出する、Vue 3 + Spring Boot 3 + FastAPI 構成の Web アプリケーションです。

> [English](README.md) | [日本語](README.ja.md) | [简体中文](README.zh.md)

<p align="center">
  <img src="./docs/screenshots/hero.svg" alt="イチゴ検出 — ヒーローイメージ" width="820">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/license-MIT-blue.svg" alt="License: MIT">
  <img src="https://img.shields.io/badge/Vue-3.5-42b883.svg" alt="Vue 3.5">
  <img src="https://img.shields.io/badge/Spring%20Boot-3.4-6db33f.svg" alt="Spring Boot 3.4">
  <img src="https://img.shields.io/badge/Python-3.10%2B-3776ab.svg" alt="Python 3.10+">
  <img src="https://img.shields.io/badge/YOLOv8-Ultralytics-ff6f61.svg" alt="YOLOv8">
  <img src="https://img.shields.io/badge/status-portfolio-orange.svg" alt="Status: Portfolio">
</p>

---

## 概要

本プロジェクト **Strawberry Detection** は、アップロードされた画像からイチゴを 4 つの熟度ステージ — Mature Stage (MS) / Fully Developed Stage (FDS) / Fruit Stage (FS) / Turning Stage (TS) — で検出する、フルスタック Web アプリケーションです。学部の卒業研究で開発した改良型 YOLOv8 アーキテクチャ (SYOLOv8 — Strawberry YOLOv8) を起点に、ポートフォリオおよびクライアント様向けのデモを目的として三層構成の Web サービスとして再構築しました。

本アプリは特定ドメインに依存しない設計です。検出対象を変更したい場合は、モデルの重みファイルとクラスラベルを差し替えるだけで、外観検査・棚割分析・医療画像など他のシングルドメイン物体検出タスクにそのまま適用できます。

**ステータス:** ポートフォリオ用プロジェクト。エンドツーエンドで全機能が一貫して動作します。本番向けの強化（負荷試験・シークレット管理・可観測性）は次のステップとして想定しています。

---

## 主な機能

- **単一画像検出** — JPEG / PNG をアップロードすると、バウンディングボックス、クラスラベル、クラス別集計を 2 秒以内（CPU 推論）で返します。
- **バッチ処理** — 最大 50 枚の画像を一括で処理し、統合 PDF レポートとしてダウンロードできます。
- **ダッシュボード** — クラス別 / 日別の検出件数をチャートで可視化します。
- **履歴管理と検索** — 過去の検出結果をページネーション付きで一覧表示し、注釈付き画像をワンクリックで再ダウンロードできます。
- **共有リンク** — 認証不要で閲覧できる読み取り専用の `/share/:id` URL を発行できます。
- **PDF / CSV エクスポート** — 単一レコードの PDF、バッチ PDF、Excel が日本語を正しく読み込める UTF-8 BOM 付き CSV に対応しています。
- **JWT 認証** — Spring Security と JJWT を用いたユーザー登録 / ログイン / 自情報取得エンドポイントを備えています。
- **管理者パネル** — `ADMIN` ロールのアカウントには、集計値とユーザー一覧を表示する管理画面を提供します。
- **OpenAPI / Swagger UI** — 日本語と英語を併記したインタラクティブな API ドキュメントを同梱します。
- **多言語 UI** — `vue-i18n` により日本語 / 英語 / 中国語に対応しています。
- **Docker Compose** — MySQL を含むスタック全体を 1 コマンドで起動できます。

---

## デモ

| 画面 | 説明 |
| --- | --- |
| `/detect` | 単一画像をアップロードし、バウンディングボックスをライブ表示します。 |
| `/batch` | 複数ファイル（最大 50 件）のアップロードと進捗表示、バッチ PDF を発行します。 |
| `/dashboard` | KPI とクラス別分布を集計表示します。 |
| `/history` | 過去の検出結果を一覧化し、CSV エクスポートが可能です。 |
| `/share/:id` | 認証不要の読み取り専用ページです。 |
| `/admin` | `ADMIN` ロール限定の集計・ユーザー一覧画面です。 |

スクリーンショットの一覧は [`docs/SCREENSHOTS.md`](./docs/SCREENSHOTS.md) を参照してください。`docs/screenshots/` 配下に PNG を配置すれば、本 README から自動的に参照されます。

```
![検出画面](./docs/screenshots/detect.png)
![バッチ画面](./docs/screenshots/batch.png)
![ダッシュボード](./docs/screenshots/dashboard.png)
```

---

## アーキテクチャ

```mermaid
flowchart LR
    User[ユーザーのブラウザ]
    Front[フロントエンド<br/>Vue 3 + Vite + Element Plus<br/>:5173]
    Back[バックエンド<br/>Spring Boot 3.4 + JPA + Security<br/>:8080/api]
    AI[AI サービス<br/>FastAPI + Ultralytics YOLOv8<br/>:8000]
    DB[(MySQL 8 / H2<br/>:3306)]
    FS[(ローカルストレージ<br/>uploads/)]

    User -- HTTPS --> Front
    Front -- REST + JWT --> Back
    Back -- multipart/form-data --> AI
    Back -- JDBC --> DB
    Back -- 読み書き --> FS
    AI -- best.pt --> AI
```

**検出リクエストの流れ:**

```
ブラウザ  ──(multipart アップロード)──▶  Spring Boot /v1/detect
                                             │
                                             ├─ storage/uploads/ に保存
                                             ├─ FastAPI /detect へ multipart を中継
                                             │      │
                                             │      └─ Ultralytics YOLOv8 推論 (best.pt)
                                             │
                                             ├─ DetectionRecord を JPA で永続化
                                             └─ DetectionResponse (JSON) を返却
```

各層は責務を 1 つに限定しています。フロントエンドは表示のみ、Spring Boot は永続化・認証・レポート出力、FastAPI はステートレスな推論サーバーです。

---

## 技術スタック

### フロントエンド (`/frontend`)

| ライブラリ | バージョン |
| --- | --- |
| Vue | 3.5 |
| Vite | 6.0 |
| TypeScript | 5.7 |
| Element Plus | 2.9 |
| Pinia | 2.3 |
| Vue Router | 4.5 |
| vue-i18n | 10.0 |
| Axios | 1.7 |

### バックエンド (`/backend`)

| ライブラリ | バージョン |
| --- | --- |
| Spring Boot | 3.4.1 |
| Java | 17 |
| Spring Data JPA | 同梱 |
| Spring Security + JJWT | 0.12.6 |
| Spring WebFlux (FastAPI 呼び出し用 HTTP クライアント) | 同梱 |
| Springdoc OpenAPI | 2.7.0 |
| iText Core | 9.0.0 |
| MySQL Connector / H2 | runtime |
| Lombok | provided |

### AI サービス (`/ai-service`)

| ライブラリ | バージョン |
| --- | --- |
| FastAPI | 0.115.6 |
| Uvicorn | 0.34.0 |
| Ultralytics | 8.3.55 |
| Pillow | 11.1.0 |
| OpenCV (headless) | 4.10.0 |
| NumPy | 1.26.4 |
| Pydantic | 2.10.4 |

### インフラ

- Docker Compose (`docker-compose.yml`)
- MySQL 8（または、ゼロコンフィグ開発用に H2 ファイルベース）
- Nginx（フロントエンドの本番ビルド配信）

---

## はじめに

### 前提環境

| ツール | 最低バージョン | 備考 |
| --- | --- | --- |
| Node.js | 18.x | 推奨は 20.x |
| Java | 17 | OpenJDK 17 で動作確認 |
| Python | 3.10 | 3.11 でも動作 |
| Docker Desktop | 最新 | Compose 利用時のみ |
| Maven | 同梱の `mvnw` | システム側の Maven は不要 |

加えて、YOLOv8 の重みファイルを `ai-service/models/best.pt` に配置する必要があります。本リポジトリには重みは同梱されていません。詳細は [AI モデルの詳細](#ai-モデルの詳細) をご参照ください。

### クイックスタート（Docker Compose）

```bash
# 1. YOLO の重みを配置
cp /path/to/best.pt ai-service/models/best.pt

# 2. スタック全体を起動
docker compose up -d

# 3. ログを確認（任意）
docker compose logs -f
```

起動後、以下にアクセスできます。

- フロントエンド: <http://localhost:5173>
- バックエンド API: <http://localhost:8080/api/v1/health>
- AI サービス: <http://localhost:8000/docs>
- Swagger UI: <http://localhost:8080/api/swagger-ui.html>
- MySQL: `localhost:3306`（ユーザー `appuser` / パスワード `apppass`）

### クイックスタート（手動起動 — 開発推奨）

3 つのターミナルでそれぞれの層を立ち上げ、ホットリロードを利用します。

**ターミナル 1 — AI サービス**

```bash
cd ai-service
python -m venv venv
# Windows
venv\Scripts\activate
# macOS / Linux
source venv/bin/activate

pip install -r requirements.txt
cp /path/to/best.pt models/best.pt

uvicorn app.main:app --reload --port 8000
```

**ターミナル 2 — バックエンド**

```bash
cd backend
# Windows
mvnw.cmd spring-boot:run
# macOS / Linux
./mvnw spring-boot:run
```

既定では H2 組み込みデータベース（`backend/data/strawberry.mv.db`）を使用します。MySQL に切り替える場合は `backend/src/main/resources/application.yml` を編集してください。

**ターミナル 3 — フロントエンド**

```bash
cd frontend
npm install
npm run dev
```

<http://localhost:5173> を開き、**Detect** 画面で画像をアップロードしてください。

### `curl` での動作確認

```bash
# 1. ヘルスチェック
curl http://localhost:8080/api/v1/health

# 2. 匿名検出（JWT 不要）
curl -F "file=@./sample.jpg" \
     -F "conf=0.25" -F "iou=0.45" \
     http://localhost:8080/api/v1/detect

# 3. 登録 + ログイン
curl -X POST http://localhost:8080/api/v1/auth/register \
     -H "Content-Type: application/json" \
     -d '{"username":"demo","password":"demo1234"}'

curl -X POST http://localhost:8080/api/v1/auth/login \
     -H "Content-Type: application/json" \
     -d '{"username":"demo","password":"demo1234"}'
# -> {"token":"...","user":{...}}

# 4. 認証付きで履歴取得
curl -H "Authorization: Bearer <token>" \
     http://localhost:8080/api/v1/me/records
```

---

## API ドキュメント

バックエンド起動後、Swagger UI が `/api/swagger-ui.html` に公開されます。すべてのエンドポイントは `/v1` 配下にバージョニングされています。

### 検出系

| メソッド | パス | 認証 | 説明 |
| --- | --- | --- | --- |
| GET | `/v1/health` | 不要 | バックエンド + AI サービスのヘルスチェック |
| POST | `/v1/detect` | 任意 | 単一画像の検出 |
| POST | `/v1/detect/batch` | 任意 | 複数画像の一括検出 |
| GET | `/v1/records` | 不要 | グローバル履歴のページネーション一覧 |
| GET | `/v1/me/records` | 必須 | 現在のユーザーの履歴 |
| GET | `/v1/records/{id}` | 不要 | レコード詳細 |
| DELETE | `/v1/records/{id}` | 不要 | レコード削除 |
| GET | `/v1/share/{id}` | 不要 | 公開共有ビュー |
| GET | `/v1/records/{id}/report.pdf` | 不要 | 単一 PDF レポート |
| POST | `/v1/records/batch-report.pdf` | 不要 | バッチ PDF レポート（ボディ `{"ids":[...]}`） |
| GET | `/v1/records/{id}/annotated.png` | 不要 | 注釈付き PNG 再生成 |
| GET | `/v1/records/export.csv` | 任意 | UTF-8 BOM 付き CSV エクスポート |

### 認証系

| メソッド | パス | 説明 |
| --- | --- | --- |
| POST | `/v1/auth/register` | 新規登録、JWT を返却 |
| POST | `/v1/auth/login` | ログイン、JWT を返却 |
| GET | `/v1/auth/me` | 現在の JWT 情報を取得 |

### 管理者系

| メソッド | パス | 説明 |
| --- | --- | --- |
| GET | `/v1/admin/stats` | 集計と直近のレコード |
| GET | `/v1/admin/users` | 全ユーザー一覧（ADMIN ロール限定） |

### AI サービス（内部）

通常は Docker ネットワーク内部からのみアクセスしますが、開発時には直接呼び出しできます。

| メソッド | パス | 説明 |
| --- | --- | --- |
| GET | `/health` | 軽量レディネスチェック |
| POST | `/detect` | 推論、JSON 形式で返却 |
| POST | `/annotate` | 推論、注釈付き PNG を返却 |
| GET | `/docs` | FastAPI 自動生成ドキュメント |

---

## プロジェクト構成

```
D:/Project/
├── frontend/                         # Vue 3 + Vite + Element Plus
│   ├── src/
│   │   ├── App.vue
│   │   ├── main.ts
│   │   ├── api/                      # axios クライアント
│   │   ├── router/
│   │   ├── stores/                   # Pinia
│   │   ├── i18n/                     # ja / en / zh
│   │   ├── components/
│   │   │   └── DetectionCanvas.vue   # bbox オーバーレイ
│   │   ├── views/
│   │   │   ├── Detect.vue
│   │   │   ├── Batch.vue
│   │   │   ├── Dashboard.vue
│   │   │   ├── History.vue
│   │   │   ├── Share.vue
│   │   │   ├── Admin.vue
│   │   │   ├── Login.vue
│   │   │   ├── Register.vue
│   │   │   ├── Settings.vue
│   │   │   ├── Notices.vue
│   │   │   ├── Faq.vue
│   │   │   ├── Terms.vue
│   │   │   ├── Privacy.vue
│   │   │   └── About.vue
│   │   ├── styles/
│   │   └── utils/
│   ├── public/
│   ├── index.html
│   ├── nginx.conf                    # 本番用 Nginx
│   ├── package.json
│   ├── vite.config.ts
│   ├── tsconfig.json
│   └── Dockerfile
│
├── backend/                          # Spring Boot 3.4
│   ├── src/main/java/com/strawberry/detection/
│   │   ├── DetectionApplication.java
│   │   ├── controller/
│   │   │   ├── DetectionController.java
│   │   │   ├── AuthController.java
│   │   │   └── AdminController.java
│   │   ├── service/
│   │   │   ├── DetectionService.java
│   │   │   ├── AiServiceClient.java
│   │   │   ├── StorageService.java
│   │   │   ├── PdfReportService.java
│   │   │   └── AuthService.java
│   │   ├── entity/
│   │   ├── repository/
│   │   ├── dto/
│   │   ├── security/                 # JWT フィルタ + サービス
│   │   └── config/                   # Security, CORS, OpenAPI, 例外ハンドラ
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── application-docker.yml
│   ├── pom.xml
│   └── Dockerfile
│
├── ai-service/                       # FastAPI + YOLOv8
│   ├── app/
│   │   ├── main.py                   # API
│   │   └── yolo_runner.py            # シングルトンのモデルラッパー
│   ├── models/
│   │   └── best.pt                   # YOLOv8 の重み（リポジトリには含まれません）
│   ├── requirements.txt
│   └── Dockerfile
│
├── storage/uploads/                  # アップロード画像（bind マウント）
├── docs/
│   └── SCREENSHOTS.md
├── docker-compose.yml
├── QUICKSTART.md
└── README.md
```

---

## AI モデルの詳細

### アーキテクチャ

同梱を想定しているチェックポイントは、卒業研究で開発した SYOLOv8（Strawberry-YOLOv8）系列の流れを汲んでいます。Ultralytics YOLOv8-s をベースに、以下を追加しています。

- **目的特化型データ拡張 (DA)。** 件数の少ない Fruit Stage (FS) クラスに対してオフラインの Copy-Paste 拡張を実施し、幾何的に拡張しやすい Mature (MS) と Turning (TS) には回転 / 水平反転 / ガウシアンノイズ (σ=8) を組み合わせます。
- **Coordinate Attention (CA)。** *Coordinate Attention for Efficient Mobile Network Design* (CVPR 2021) を採用し、隣接するイチゴ同士を区別しやすいよう方向別の位置情報を保持します。
- **Color Differential Attention (CDfA)。** R/G 比率の局所分散を近似する簡略 2 分岐構造で、P3 / P4 / P5 特徴量に色差ベースの重み付けを行います。最も混同しやすい FS と TS の赤色差を強調することが目的です。
- **CB-Focal Loss。** Class-Balanced Focal Loss (β=0.999, γ=1.5) を λ=0.3 で調整し、4 クラスの不均衡分布下でも安定した収束を実現します。

### データセット

| 項目 | 値 |
| --- | --- |
| 画像枚数 | 646 枚（Kaggle 512 + GitHub firc-dataset 134） |
| 総アノテーション数 | 2,403 boxes |
| クラス数 | 4（MS / FDS / FS / TS） |
| 分割（Seed 20260509） | 8:1:1（学習 517 / 検証 65 / テスト 64） |
| テストセット box 数 | 239（MS 52 / FDS 124 / FS 32 / TS 31） |
| アノテーション形式 | YOLO TXT |

学習セットは v4a 増強パイプラインによりオフラインで **900 枚 / 2,590 boxes**（原画像 517 + 合成 383）まで拡張しています。

### 学習設定

- Optimizer: AdamW（Ultralytics の auto 選択）
- Learning rate: 0.00125（auto）
- Epochs: 100
- Batch size: 8
- 画像サイズ: 640
- ハードウェア: AMD Ryzen 7 8845HS CPU（GPU 非搭載）

```bash
yolo detect train \
     model=yolov8s.pt \
     data=configs/dataset_v3_final.yaml \
     name=v8_gen2_v3 \
     batch=8 epochs=100
```

### 性能（テストセット 64 枚 / 239 boxes）

小規模テストセットでは評価方式の差が無視できないため、2 つの基準を併記します。

| 評価方式 | mAP@0.5 | 備考 |
| --- | --- | --- |
| Ultralytics COCO 101 点 | **0.781** | 運用基準として主に採用 |
| Pascal VOC 11 点 | 0.765 | 学術系比較用 |

最終構成 R1（簡略 CDfA + CA + λ-CB-Focal）のクラス別 mAP@0.5（Ultralytics 基準）:

| クラス | mAP@0.5 | boxes |
| --- | --- | --- |
| MS | 0.811 | 52 |
| FDS | 0.764 | 124 |
| FS | 0.738 | 32 |
| TS | 0.812 | 31 |

640×640 画像 1 枚あたりの CPU 推論遅延は概ね 600〜1,200 ms で、本デモが目標とする 2 秒以内に収まります。

> 元の `best.pt` は卒業研究のリポジトリに含まれており、本リポジトリでは再配布していません。再現または利用には、独自にモデルを学習いただくか、研究リポジトリへのアクセスをご相談ください。

---

## デプロイ

### 単一ホストの Docker Compose

同梱の `docker-compose.yml` は単一の VPS（CPU 推論なら 4 GB RAM で動作可能）に適しています。リバースプロキシ（Nginx / Caddy / Traefik）と組み合わせた構成例:

```
HTTPS → リバースプロキシ → frontend:80
                          → backend:8080/api
                          （プライベート）→ ai-service:8000
                          （プライベート）→ mysql:3306
```

### 分割デプロイ

| 層 | 推奨ホスト |
| --- | --- |
| フロントエンド（静的） | Vercel / Netlify / Cloudflare Pages |
| バックエンド（Spring Boot） | Railway / Render / Fly.io / EC2 |
| AI サービス（FastAPI + YOLO） | Railway（CPU）または GPU VPS |
| データベース | PlanetScale / Neon（PG 系の場合） / マネージド MySQL |

`AI_SERVICE_URL`, `SPRING_DATASOURCE_*`, `JWT_SECRET`, `UPLOAD_DIR` を環境変数で設定してください。CORS の許可オリジンは `application.yml` で設定します。

### オンプレ運用

`systemd` でのミニマル構成は `ai-service.service` / `backend.service` / `nginx.service` の 3 ユニット構成です。フロントエンドは `npm run build` で静的ビルドし、Nginx で配信します。SPA フォールバックの設定は `frontend/nginx.conf` を参照してください。

---

## ロードマップ

- [ ] 匿名検出を IP 単位のレート制限に変更
- [ ] アップロードをローカルディスクから S3 互換ストレージに移行
- [ ] OAuth2 ソーシャルログイン（Google / GitHub）対応
- [ ] バッチエンドポイントでの WebSocket 進捗通知
- [ ] Testcontainers による統合テスト
- [ ] GitHub Actions による CI（Maven + Vitest + pytest）
- [ ] GPU 対応 AI サービスイメージ（CUDA 12）
- [ ] PyTorch → ONNX → ONNX Runtime 化で CPU 推論を高速化
- [ ] 国際化カバレッジの統一（現状 ja > en > zh）

---

## コントリビューション

個人ポートフォリオ用リポジトリですが、バグ報告および小規模な PR は歓迎いたします。新しいモデルヘッドやフロントエンドフレームワークの差し替えなど大きな変更は、事前に Issue を立ててスコープをご相談ください。

```bash
git clone https://github.com/xia4243/strawberry-detection.git
cd strawberry-detection
git checkout -b feature/your-idea
# 変更を加え、3 つのスモークテストを実行
git push origin feature/your-idea
```

---

## ライセンス

本プロジェクトは **MIT License** で公開しています。詳細は [`LICENSE`](./LICENSE) をご参照ください。

YOLOv8 の重みや第三者のデータセットには、元のライセンスがそれぞれ適用されます。詳しくは各データセット / モデルのドキュメントをご確認ください。

---

## 謝辞

- **Ultralytics YOLOv8** — <https://github.com/ultralytics/ultralytics>
- **Coordinate Attention** — Hou Q., Zhou D., Feng J. *Coordinate Attention for Efficient Mobile Network Design.* CVPR 2021.
- **Class-Balanced Loss** — Cui Y. ほか. *Class-Balanced Loss Based on Effective Number of Samples.* CVPR 2019.
- **Focal Loss** — Lin T-Y. ほか. *Focal Loss for Dense Object Detection.* ICCV 2017.
- **Kaggle strawberry-disease データセット**、**firc-dataset (GitHub)** — 学習用画像の提供元。
- **Vue.js**、**Spring Boot**、**FastAPI**、**Element Plus** コミュニティ各位。

---

## お問い合わせ

**フルスタックエンジニア｜Vue + Spring Boot + AI｜日本語 N2｜日本企業向け業務委託対応可能**

中規模 Web アプリケーションの設計・開発を中心に、モダンなフロントエンドと実用的なコンピュータビジョンを組み合わせたサービス開発を行っております。日本語（JLPT N2）、英語、中国語での業務に対応しており、日本のお客様からの B2B 案件を承っております。PoC・MVP 構築・既存システム連携など、ご相談に応じて柔軟に対応いたします。

- GitHub: `https://github.com/xia4243`
- LinkedIn: `https://www.linkedin.com/in/xia4243`
- メール: `xia4243@example.com`

ご相談内容と概要のスケジュールを 1 行ほどお書き添えのうえ、ご連絡ください。原則 1 営業日以内にご返信申し上げます。
