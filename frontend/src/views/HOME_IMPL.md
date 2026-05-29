# Home.vue 営業 LP 実装報告 (2026-05-27)

## 1. 设计决策

### なぜこの構成？
日本 B2B SaaS（SmartHR / freee / kintone / Anycrew）の鉄板パターンを踏襲：

```
Hero (CTA × 2 + trust) → 3 特長 → 3 ユースケース → 4 クラス → 4 ステップ
                       → 数字（dark） → 料金 3 段 → FAQ → 最終 CTA → 会社情報
```

**情報密度を最優先**（日本企業 LP の特徴）。
- アニメーションは Hero mockup の `rotate(-1deg) → 0deg + translateY(-4px)` のみ。
- 各カード `transform: translateY(-2px) + shadow` のホバーだけ。
- 派手な動画/Lottie/parallax 一切なし。

### 配色戦略
既存の CSS 変数を全面活用、新規色は **追加しない**：
- 主蓝 `var(--primary) #1976D2` — Hero accent、CTA、step circle、eyebrow
- 辅绿 `var(--accent) #2E7D32` — チェックマーク、feature badge 背景
- 4 クラス badge は Dashboard.vue と同じ HEX を直書き（MS 10b981 / FDS dc2626 / FS 3b82f6 / TS f59e0b）— 既存 UX との一貫性のため
- Dark section（数字）は `linear-gradient(#1A2027 → #2c3e50)`、文字に `#90caf9`（primary の light 7）

### Hero の mockup
専用画像なしで「製品が動いてる感」を出すため **純 SVG で BBox 推論結果を描画**:
- 圃場グラデ背景
- 3 つの草莓（FDS 赤・TS 橙・MS 緑）を radialGradient で塗り
- 各草莓に label 付き BBox + monospace `inference: 86 ms / conf=0.25 / iou=0.45 / 3 detections` フッター
- これにより「実際の detect 結果スクショ」と同じ説得力を画像差し替えなしで実現

## 2. 既存リソースの活用

| 利用したもの | 場所 |
|---|---|
| CSS 変数 (色・余白・shadow) | `src/styles/main.css` |
| `.card` クラス | 全カード（feature/usecase/class/plan/faq） |
| `.tabular` (等幅数字) | 数字セクションの `.stat-number` |
| Element Plus `el-button` `el-icon` | 全 CTA・装飾 |
| Element Plus icons (Camera/Star/Cpu/Monitor/Check/Right/Upload/Aim/Document/Download/Promotion/Message/ArrowRight/TrendCharts/CircleCheckFilled) | main.ts で全 icon が global 登録済み、文字列指定でも解決 |
| Vue Router | `useRouter().push()` で CTA 遷移 |
| `api.health()` | mount 時の dummy 呼び出し、stats は静的 fallback |

**新規依存ゼロ**。

## 3. Router / App.vue の変更

### `src/router/index.ts`
```diff
- { path: '/', redirect: '/detect' }
+ { path: '/', name: 'home', component: () => import('@/views/Home.vue'),
+   meta: { title: 'ホーム | Home' } }
```

### `src/App.vue` の `navItems`
```diff
  const navItems = [
+   { path: '/', label: 'ホーム', icon: 'House' },
    { path: '/detect', label: '検出', icon: 'Camera' },
    ...
  ]
```
- `default-active="route.path"` を既に使ってるので、`/` のアクティブ判定は自動。

## 4. ユーザーが後で置換 / 修正すべきプレースホルダ

| 種類 | 場所 | 現在値 | 推奨修正 |
|---|---|---|---|
| メール（営業） | Home.vue L168, L549 周辺 | `sales@strawberry-detect.example.jp` | 実メールアドレスに |
| メール（一般お問合せ） | Home.vue L549 周辺 | `contact@strawberry-detect.example.jp` | 実メールアドレスに |
| 料金（Standard） | Home.vue `plans[1].price` | `¥9,800` | 実際の販売価格 |
| 料金注記 | Home.vue 「plan-note」 | 「初月無料、3 ヶ月以内のキャンセル可能」 | 実条件に |
| 統計数字 | Home.vue `stats.patterns` | `90+` | 実装/学習済みパターン数の根拠を補強推奨（現状概算） |
| 会社所在地 | Home.vue 「company-block」 | 「日本国内（リモート対応）」 | 実所在地（住所登録時に） |
| デモ URL | Home.vue `goDemo()` | `/share/99` | 実際に存在する公開済み record ID に差し替え（無いと 404） |
| 「お知らせ」「FAQ」リンク | Home.vue 既存ルーティング | 既に存在 | 中身の充実は別タスク |
| 草莓 mockup の数字 | Home.vue SVG 内 `inference: 86 ms` | 平均推論時間 | 実測値に置換可（任意） |
| 商標 / 法人名 | Home.vue 「Strawberry Detection Lab」 | 仮称 | 屋号確定後に置換 |

## 5. 既知の注意点・制約

1. **i18n は未対応**：本 LP は全部 **ハードコード日本語**。指示通り `src/i18n/*.json` は触らない。後で別 agent / フェーズで `t('home.hero.title')` 化が必要。
2. **`navItems` の active 判定**：Element Plus `el-menu` の `default-active="route.path"` は `/` をリテラル比較するので、`/detect` 等にいる時の `/` ハイライト戻りは自動 OK。子ルートが増えた場合は要確認。
3. **`api.health()` 呼び出し**：mount 時の一回だけ、戻り値は今は使ってない。将来 admin/stats API ができたらここで取得 → `stats.value` を上書きする想定。
4. **`/share/99` は record が無いと 404**：「デモを見る」ボタンの遷移先。実 record ID に差し替えるか、もしくは固定の demo ページを別途用意。
5. **Element Plus deep セレクタ**：`:deep(.el-button)` で CTA サイズを上書きしてる。Element Plus のバージョン依存（現バージョンで動作確認可能）。

## 6. レスポンシブ

- `> 960px`: フル 4 列レイアウト
- `<= 960px` (タブレット): hero 縦並び、feature/usecase/plan 1 列、classes 2x2、steps 2x2、stats 2x2
- `<= 540px` (スマホ): フォントサイズ縮小、company info 1 列、trust chip 圧縮

## 7. アクセシビリティ / 印刷

- 全画像は SVG（拡縮自由・スクリーンリーダ可能だが `aria-label` は未付与、次フェーズで追加推奨）
- `main.css` の `@media print` ルールでヘッダ/フッタ/health/action-bar は非表示済み、印刷時は本 LP もそのまま使える
- 色だけに依存しない情報設計（CTA はテキスト + icon、検査クラスはコード + 名前両方表記）

## 8. ファイルサイズ・コスト

- Home.vue: 約 900 行（うち style が約 500 行）
- 新規 npm package: **0 個**
- 新規 CSS 変数: **0 個**
- 新規画像ファイル: **0 個**（SVG inline）

以上。
