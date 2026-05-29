import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { VitePWA } from 'vite-plugin-pwa'
import path from 'node:path'

export default defineConfig({
  plugins: [
    vue(),
    VitePWA({
      // 自動更新型：新バージョンを検出すると即時更新
      registerType: 'autoUpdate',
      // SVG / favicon / apple-touch-icon を precache に含める
      includeAssets: ['favicon.svg', 'icon.svg', 'apple-touch-icon.png', 'robots.txt'],
      // 開発時にも SW を有効化したい場合のみ ON （production と挙動ズレ防止のため off）
      devOptions: {
        enabled: false,
      },
      manifest: {
        name: 'Strawberry Detection / イチゴ熟度検出',
        short_name: 'Strawberry AI',
        description:
          'YOLOv8 ベースの 4 段階イチゴ熟度自動検出システム。圃場での収穫適期判定を AI が支援します。',
        lang: 'ja',
        dir: 'ltr',
        start_url: '/',
        scope: '/',
        display: 'standalone',
        orientation: 'portrait-primary',
        theme_color: '#1976D2',
        background_color: '#F5F7FA',
        categories: ['productivity', 'business', 'utilities'],
        icons: [
          {
            src: '/icon.svg',
            sizes: '192x192',
            type: 'image/svg+xml',
            purpose: 'any',
          },
          {
            src: '/icon.svg',
            sizes: '512x512',
            type: 'image/svg+xml',
            purpose: 'any',
          },
          {
            src: '/icon.svg',
            sizes: '512x512',
            type: 'image/svg+xml',
            purpose: 'maskable',
          },
        ],
        shortcuts: [
          {
            name: '画像検出',
            short_name: '検出',
            url: '/detect',
            description: '画像をアップロードして熟度検出',
          },
          {
            name: 'バッチ処理',
            short_name: 'バッチ',
            url: '/batch',
            description: '複数画像の一括検出',
          },
          {
            name: '履歴',
            short_name: '履歴',
            url: '/history',
          },
        ],
      },
      workbox: {
        // SPA: ナビゲーションは index.html へフォールバック
        navigateFallback: '/index.html',
        // /api/* は SW を経由しない（バックエンドへ素通し）
        navigateFallbackDenylist: [/^\/api\//],
        // よくあるアセット拡張子を precache
        globPatterns: ['**/*.{js,css,html,svg,png,ico,woff,woff2,ttf}'],
        runtimeCaching: [
          // API は NetworkOnly（古いデータをキャッシュしない）
          {
            urlPattern: /^\/api\//,
            handler: 'NetworkOnly',
          },
          // アップロード画像 / 検出結果画像（バックエンド配信）はオンライン優先
          {
            urlPattern: /^\/api\/uploads\//,
            handler: 'NetworkFirst',
            options: {
              cacheName: 'uploads-cache',
              expiration: {
                maxEntries: 50,
                maxAgeSeconds: 60 * 60 * 24, // 1 day
              },
            },
          },
          // フォント等 CDN（Element Plus 内部 url 想定）
          {
            urlPattern: /^https:\/\/fonts\.(googleapis|gstatic)\.com\/.*/i,
            handler: 'CacheFirst',
            options: {
              cacheName: 'google-fonts-cache',
              expiration: {
                maxEntries: 10,
                maxAgeSeconds: 60 * 60 * 24 * 30, // 30 days
              },
              cacheableResponse: { statuses: [0, 200] },
            },
          },
        ],
        // SW を即時 activate（古いタブにも適用）
        clientsClaim: true,
        skipWaiting: true,
      },
    }),
  ],
  resolve: {
    alias: {
      '@': path.resolve(__dirname, './src'),
    },
  },
  server: {
    port: 5173,
    proxy: {
      // 把 /api 转发到 Spring Boot 后端
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
  build: {
    target: 'es2020',
    sourcemap: false,
    // CSS をエントリ毎に分割（初回ロードを軽く）
    cssCodeSplit: true,
    // dist 出力時に gzip 後のサイズも表示
    reportCompressedSize: true,
    // デフォルト 500KB は厳しいので 1.2MB に
    // (Element Plus 全部入りで gzip 後 330KB → 実質 OK だが minify 前は 1MB 超え)
    chunkSizeWarningLimit: 1200,
    rollupOptions: {
      output: {
        // vendor を意味のある単位で分割
        // ⇒ Element Plus（最大 chunk）を独立させると、view ページの差分更新で
        //   ユーザーが ElementPlus を再ダウンロードしなくて済む
        manualChunks: {
          'vendor-vue': ['vue', 'vue-router', 'pinia', 'vue-i18n'],
          'vendor-element': ['element-plus', '@element-plus/icons-vue'],
          'vendor-axios': ['axios'],
        },
      },
    },
  },
})
