# Swagger / OpenAPI ガイド · API 文档使用指南

> Strawberry Detection Backend に追加された **springdoc-openapi (Swagger UI)** の使い方。
> 给日本 B2B 客户做 demo 时直接发这一份。

---

## 1. アクセス方法 / 访问入口

Backend (Spring Boot, context-path = `/api`) が `localhost:8080` で稼働中であることを前提とします。

| 種別 | URL | 説明 |
|---|---|---|
| Swagger UI | http://localhost:8080/api/swagger-ui/index.html | ブラウザで対話的に API を試せる UI |
| OpenAPI JSON | http://localhost:8080/api/v3/api-docs | 機械可読仕様 (Postman/SDK 生成等で使用) |
| OpenAPI YAML | http://localhost:8080/api/v3/api-docs.yaml | 同上 (YAML 形式) |

起動: 在 `D:/Project/backend/` 下双击 `mvnw.cmd spring-boot:run` 或 `./mvnw spring-boot:run`。

---

## 2. JWT トークンを使った認証付きエンドポイントのテスト

ほとんどのエンドポイントは JWT (Bearer) を要求します。手順:

### Step 1. ログインしてトークンを取得 / 登录拿到 token

Swagger UI で `認証 > POST /v1/auth/login` を展開し、`Try it out` をクリック → リクエストボディに以下を入力:

```json
{
  "username": "admin",
  "password": "your_password"
}
```

`Execute` を押下するとレスポンスボディに `token` フィールドが返ってきます。

### Step 2. Authorize ボタンに貼る / 把 token 贴到 Authorize 框

画面右上の緑色の **`Authorize`** ボタンをクリック。`bearerAuth (http, Bearer)` の入力欄に Step 1 で取得した token 文字列をそのまま貼り付け (※ `Bearer ` プレフィックスは Swagger UI が自動付与するので**不要**)。

`Authorize` → `Close`。これで以降の `Try it out` リクエストには自動的に `Authorization: Bearer ...` ヘッダーが付きます。

> `persistAuthorization: true` を有効化しているため、ブラウザリロード後もトークンは保持されます。

### Step 3. 任意の保護エンドポイントを呼ぶ / 调用受保护接口

例: `検出 > GET /v1/me/records` を試すと、自分の検出履歴がページネーションで返ってきます。

---

## 3. 主要エンドポイント / 主要端点一览

| Tag | Endpoint | 説明 |
|---|---|---|
| **認証** | `POST /v1/auth/register` | ユーザー登録 |
| **認証** | `POST /v1/auth/login` | ログイン (JWT 発行) |
| **認証** | `GET /v1/auth/me` | 自分の情報 |
| **検出** | `POST /v1/detect` | 画像 1 枚を検出 |
| **検出** | `POST /v1/detect/batch` | 複数画像を一括検出 |
| **検出** | `GET /v1/records` | 全履歴 (ページネーション) |
| **検出** | `GET /v1/me/records` | 自分の履歴 |
| **検出** | `GET /v1/records/{id}/report.pdf` | PDF レポートをダウンロード |
| **検出** | `GET /v1/records/{id}/annotated.png` | 注釈付き画像 (bbox 描画) |
| **検出** | `GET /v1/records/export.csv` | 履歴を CSV エクスポート |
| **検出** | `GET /v1/share/{id}` | 公開共有 (認証不要) |
| **管理** | `GET /v1/admin/stats` | 全体統計 (admin only) |
| **管理** | `GET /v1/admin/users` | ユーザー一覧 (admin only) |

---

## 4. OpenAPI 仕様をフロントエンドが使うパターン / 前端 / 客户对接方式

### パターン A: 仕様 JSON を「看板」として共有

`http://localhost:8080/api/v3/api-docs` を保存して客户に渡す。Postman / Insomnia / curl / Swagger Editor 等で読み込み可。

### パターン B: SDK 自動生成 / 自动生成客户端

OpenAPI Generator または `openapi-typescript-codegen` 等のツールで、TypeScript / Java / Python クライアントを自動生成可能:

```bash
npx openapi-typescript-codegen --input http://localhost:8080/api/v3/api-docs --output ./src/api --client fetch
```

これで `await DetectionService.detect({ file })` のような型付きクライアントが手に入る。フロントエンドの保守コストが激減する。

### パターン C: フロントエンドの開発時参照 / 前端开发参考

開発中のフロントエンド (Vue/React) 開発者は Swagger UI を「動く API ドキュメント」として常時開いておき、リクエスト/レスポンス形式を都度確認できる。

---

## 5. 環境差分 / 当前 H2 与生产环境差异

| 項目 | 開発 (H2 file mode) | 生産 (推奨: MySQL) |
|---|---|---|
| DB | `./data/strawberry` ファイル | MySQL 8 |
| 切替方法 | `application.yml` の datasource ブロックを差し替え | 同左 + `mysql-connector-j` は既に依存に含む |
| JWT secret | `application.yml` のデフォルト値 | 必ず `JWT_SECRET` 環境変数で上書き |
| Swagger UI | 公開 (誰でも閲覧可) | **本番では `springdoc.swagger-ui.enabled: false` または認証必須化推奨** |
| CORS | `localhost:5173,4173` のみ | 本番ドメインを `cors.allowed-origins` に追加 |

### Swagger を本番でオフにしたい場合

`application-prod.yml` に以下を追加:

```yaml
springdoc:
  api-docs:
    enabled: false
  swagger-ui:
    enabled: false
```

---

## 6. 起動 + 検証 / 启动 + 验证

```bash
# Windows
cd D:/Project/backend
./mvnw -DskipTests spring-boot:run

# OpenAPI 仕様 (JSON) を取得して確認
curl -I http://localhost:8080/api/v3/api-docs

# Swagger UI HTML を取得して確認
curl -I http://localhost:8080/api/swagger-ui/index.html
```

### 動作確認結果 / 验证结果 (2026-05-27)

| URL | HTTP Status | 確認 |
|---|---|---|
| `http://localhost:8080/api/v3/api-docs` | **200 OK** (application/json) | OpenAPI 仕様 JSON が返却される |
| `http://localhost:8080/api/swagger-ui/index.html` | **200 OK** (text/html) | Swagger UI ページが表示される |

> 注: Spring Boot が起動するまで 15-30 秒ほどかかります (H2 初期化 + JPA スキーマ更新)。

---

## 7. トラブルシュート / 故障排查

| 症状 | 原因 | 対処 |
|---|---|---|
| `/swagger-ui/index.html` が 401 | SecurityConfig の permitAll に Swagger パスが入っていない | `SecurityConfig.java` の `requestMatchers` に `/v3/api-docs/**` `/swagger-ui/**` を追加 |
| `/v3/api-docs` が 404 | springdoc が classpath に無い | `pom.xml` に `springdoc-openapi-starter-webmvc-ui:2.7.0` があるか確認 |
| 「Try it out」を押しても 401 | Authorize に token を貼っていない / 期限切れ | 再ログインしてトークンを更新 |
| 文字化け (日本語が `??`) | Windows ターミナルの cp936 影響 (UI 自体は問題なし) | ブラウザで開けば正常 |

---

## 8. なぜ Swagger / OpenAPI を入れたか / 为什么加 Swagger

1. **日本 B2B 客户最重视 API 文档化**。Swagger UI があるだけで「ちゃんと作られている」という第一印象を与えられる。
2. フロントエンド開発者と「いま何が叩けるか」を共有するコストがゼロになる。
3. テスト用の curl コマンドを手動で書かなくても、ブラウザから即座に試せる。
4. 仕様 JSON から SDK / モッククライアント / Postman コレクションを自動生成可能。
5. **無料でプロフェッショナル感を 1 段引き上げる**。投入工数 30 分、得るもの大。

---

最終更新: 2026-05-27
