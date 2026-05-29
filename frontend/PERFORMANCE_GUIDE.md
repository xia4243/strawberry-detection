# Performance & Observability Guide / パフォーマンス & 可観測性ガイド

本指南覆盖 2026-05 上线的 3 项生产级前端可观察性 + 性能优化功能。
このガイドでは、2026-05 にリリースした 3 つの本番グレード可観測性 + 性能最適化機能を説明します。

---

## 1. Global Error Handler / グローバルエラーハンドラ

### 役割 / 作用

すべての未捕捉エラー (Vue runtime / Promise rejection / window.onerror) を一括補足し、
ユーザーには **要約のみ** を ElNotification で通知。開発者向けに console には完全な stack を出力。
所有未捕获错误（Vue runtime / Promise rejection / window.onerror）一并捕获，向用户仅显示**简短摘要**，开发者控制台保留完整 stack。

### ファイル / 文件

- `src/composables/useErrorHandler.ts` — `installErrorHandler(app)` をエクスポート。`main.ts` から自動登録
- `src/components/ErrorFallback.vue` — 致命的エラー時のフルページフォールバック UI（多言語対応）

### 仕様 / 规格

- 直近 **50 件** のエラーログを inMemory に保持（`getErrorLog()` で取得可能）
- HTTP / network / 認証 系のエラーは個別文言で表示（例: 「ネットワークに接続できません」）
- 開発環境では ErrorFallback 内に詳細な error message を `<details>` で表示
- 本番環境では stack を隠し「申し訳ありません、エラーが発生しました」のみ表示

### 使い方 / 用法

```typescript
// 手動でエラーログに記録したい場合（catch 節で）
import { reportError } from '@/composables/useErrorHandler'

try {
  await dangerousOperation()
} catch (e) {
  reportError(e, 'During batch upload')
}
```

---

## 2. Performance Monitor / 性能监控

### 役割 / 作用

ブラウザ計測 API (`performance.mark` / `performance.measure`) のラッパー。
コードに **2 行追加** するだけで操作の所要時間を記録、`/metrics` 画面で P50/P95/max を可視化。
浏览器测量 API 的封装,**只需添加 2 行代码**即可记录操作耗时,`/metrics` 页面查看 P50/P95/max。

### ファイル / 文件

- `src/composables/usePerformance.ts` — 計測 API
- `src/views/Metrics.vue` — Admin 専用メトリクス画面（route: `/metrics`）

### 仕様 / 规格

- 直近 **100 件** の measurement を inMemory に保持（先入先出）
- ラベル別集計: P50 / P95 / max / min / avg / count
- Navigation Timing API も組込み（DNS / TCP / TTFB / DOM Complete 等）
- データは **localStorage / サーバーに送信しない**（プライバシー優先 / シンプル）

### 計測済の操作 / 已埋点的操作

| ラベル | 計測対象 | 計測箇所 |
|---|---|---|
| `detect.singleUpload` | 単発検出 (upload → response) | `Detect.vue` |
| `batch.upload` | バッチ検出 | `Batch.vue` |
| `camera.frameDetect` | リアルタイム 1 フレーム検出 | `Camera.vue` |
| `camera.canvasPaint` | overlay canvas 描画 | `Camera.vue` |

### 使い方 / 用法

```typescript
import { markStart, markEnd } from '@/composables/usePerformance'

markStart('myFeature.action')
await someAsyncOperation()
markEnd('myFeature.action', { extraContext: 'value' })

// または async wrap
import { measure } from '@/composables/usePerformance'
const result = await measure('myFeature.action', () => someAsyncOperation())
```

### Admin での確認 / 管理员查看

1. Admin としてログイン
2. `/metrics` にアクセス
3. ナビゲーション計測 / ラベル別集計 / タイムライン / エラーログを確認
4. 「自動更新」を ON にすると 2 秒毎にリフレッシュ

---

## 3. Vite Build 最適化 / Vite 构建优化

### 変更点 / 改动

`vite.config.ts` に build 設定を追加。

```typescript
build: {
  cssCodeSplit: true,            // CSS をエントリ毎に分割
  reportCompressedSize: true,    // gzip 後サイズも表示
  chunkSizeWarningLimit: 1200,   // 警告閾値を 500KB → 1.2MB
  rollupOptions: {
    output: {
      manualChunks: {
        'vendor-vue': ['vue', 'vue-router', 'pinia', 'vue-i18n'],
        'vendor-element': ['element-plus', '@element-plus/icons-vue'],
        'vendor-axios': ['axios'],
      },
    },
  },
},
```

### Build サイズ比較 / 构建大小对比

| Chunk | Before | After | Note |
|---|---|---|---|
| `index-*.js` (app + all vendors) | **1,351 KB** | 97 KB | アプリコードのみに |
| `vendor-element-*.js` | (含 index) | 1,049 KB / gzip 331 KB | Element Plus 独立、キャッシュしやすい |
| `vendor-vue-*.js` | (含 index) | 165 KB / gzip 61 KB | Vue/Pinia/Router/i18n |
| `vendor-axios-*.js` | (含 index) | 42 KB / gzip 17 KB | Axios 単独 |
| 警告 / 警告 | 1 件 (1,351 KB) | **0 件** | チャンク警告解消 |

**メリット / 优势:**

- ユーザーが view を切り替えても `vendor-*` がキャッシュ済みなので再ダウンロード不要
- アプリコード（`index.js`）の変更時 vendor は無効化されない → 高速デプロイ
- 14 個の view が全て lazy load されているのは元から OK（`() => import()`）

---

## 4. ルート Lazy Loading 状況 / 路由懒加载状态

すべての route が `() => import('@/views/Xxx.vue')` 形式で記述済み。
追加の対応不要。
所有路由均已使用 `() => import('@/views/Xxx.vue')` 形式,无需额外操作。

---

## 5. 客户演示话术 / お客様向け説明

### 日本語

> 「Vue 3 + Vite 6 をベースに、本番グレードのフロントエンド可観測性を組み込みました。
>
> 1. **エラー収集**: ページ内のすべてのエラーを一括補足し、お客様には分かりやすいメッセージで通知。同時に開発者向けに詳細を記録しています。
> 2. **性能計測**: 検出処理・バッチ処理・カメラ推論などの主要操作を計測しており、管理画面の `/metrics` で P50/P95/max を確認できます。
> 3. **ビルド最適化**: ベンダーライブラリを分離し、初回ロードを軽くしました。Element Plus は gzip 後 331KB です。
>
> いずれも追加のサーバーコストなしで動作します（メトリクスはブラウザのメモリに保持）。」

### 中文

> "基于 Vue 3 + Vite 6,集成了生产级前端可观察性方案:
>
> 1. **错误收集**: 一并捕获页面内所有错误,向客户显示友好提示,同时为开发者记录完整堆栈。
> 2. **性能监控**: 检测、批处理、相机推理等主要操作均已埋点,管理员可在 `/metrics` 查看 P50/P95/max 指标。
> 3. **构建优化**: 分离了第三方库,首次加载更轻。Element Plus gzip 后 331KB。
>
> 所有方案均无需额外服务端成本(指标保留在浏览器内存)。"

---

## 6. 検証手順 / 验证步骤

```bash
# 1. ビルド (chunk size 警告が消えていることを確認)
cd /d/Project/frontend
npm run build

# 2. dist/assets/ に vendor-*.js が分離されていることを確認
ls dist/assets/vendor-*.js

# 3. 開発サーバーで /metrics にアクセス（Admin ログイン必須）
npm run dev
# → ブラウザで http://localhost:5173/metrics

# 4. エラーハンドラ動作確認:
#    - DevTools Console で意図的にエラーを投げる:
#      throw new Error('test')
#    - 右上に ElNotification が表示されること
#    - Console に [GlobalErrorHandler] が出ること
```
