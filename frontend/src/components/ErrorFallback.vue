<!--
  ErrorFallback — 致命的エラー時に表示されるフォールバック画面

  使い方:
    <ErrorFallback :error="someError" @retry="retryFn" />

    または router の onError ハンドラから動的に表示

  Props:
    - error?: Error | string | null  表示する追加情報（dev 環境のみ表示）
    - onRetry?: () => void           再試行ボタンのハンドラ（デフォルトは reload）

  Note: i18n JSON を改変しないため、ja/zh/en 文言は inline 定義。
        localStorage の `strawberry_locale` から言語を推測。
-->
<script setup lang="ts">
import { computed } from 'vue'

interface Props {
  error?: Error | string | null
  onRetry?: () => void
}

const props = withDefaults(defineProps<Props>(), {
  error: null,
  onRetry: undefined,
})

const isDev = import.meta.env.DEV

const errorText = computed(() =>
  props.error instanceof Error
    ? props.error.message
    : typeof props.error === 'string'
      ? props.error
      : ''
)

// ----- inline i18n -----
type Lang = 'ja' | 'zh' | 'en'
const STRINGS: Record<Lang, Record<string, string>> = {
  ja: {
    title: '申し訳ありません、エラーが発生しました',
    message:
      'ページの表示中に予期しない問題が発生しました。再試行してください。問題が続く場合はお問い合わせください。',
    devDetails: '開発者向け情報（本番では非表示）',
    retry: '再試行',
    home: 'ホームへ戻る',
    contactPrefix: 'お困りの場合: ',
    contactSuffix: ' までご連絡ください。',
  },
  zh: {
    title: '抱歉,发生了错误',
    message: '页面渲染时发生了意外问题。请重试。如问题持续,请联系我们。',
    devDetails: '开发者信息(生产环境隐藏)',
    retry: '重试',
    home: '返回首页',
    contactPrefix: '如遇到困难: 请联系 ',
    contactSuffix: '。',
  },
  en: {
    title: "Sorry, something went wrong",
    message:
      'An unexpected problem occurred while rendering this page. Please try again. If the issue persists, please contact us.',
    devDetails: 'Developer info (hidden in production)',
    retry: 'Retry',
    home: 'Go Home',
    contactPrefix: 'Need help? Contact ',
    contactSuffix: ' for support.',
  },
}

function getLang(): Lang {
  const saved = localStorage.getItem('strawberry_locale') || ''
  if (saved.startsWith('zh')) return 'zh'
  if (saved.startsWith('en')) return 'en'
  if (saved.startsWith('ja')) return 'ja'
  const nav = (navigator.language || '').toLowerCase()
  if (nav.startsWith('zh')) return 'zh'
  if (nav.startsWith('en')) return 'en'
  return 'ja'
}

const t = computed(() => STRINGS[getLang()])

function retry() {
  if (props.onRetry) {
    props.onRetry()
  } else {
    window.location.reload()
  }
}

function goHome() {
  window.location.href = '/'
}
</script>

<template>
  <div class="error-fallback">
    <div class="ef-card">
      <div class="ef-icon">!</div>
      <h1 class="ef-title">{{ t.title }}</h1>
      <p class="ef-message">{{ t.message }}</p>

      <details v-if="isDev && errorText" class="ef-details">
        <summary>{{ t.devDetails }}</summary>
        <pre>{{ errorText }}</pre>
      </details>

      <div class="ef-actions">
        <el-button type="primary" size="large" @click="retry">{{ t.retry }}</el-button>
        <el-button size="large" @click="goHome">{{ t.home }}</el-button>
      </div>

      <p class="ef-contact">
        <span>{{ t.contactPrefix }}</span>
        <a href="mailto:support@strawberry-detection.local">support@strawberry-detection.local</a>
        <span>{{ t.contactSuffix }}</span>
      </p>
    </div>
  </div>
</template>

<style scoped>
.error-fallback {
  min-height: 60vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
}

.ef-card {
  max-width: 520px;
  width: 100%;
  text-align: center;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: 12px;
  padding: 40px 32px;
  box-shadow: var(--shadow-sm);
}

.ef-icon {
  font-size: 56px;
  line-height: 1;
  margin-bottom: 16px;
  width: 80px;
  height: 80px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: rgba(245, 108, 108, 0.12);
  color: #f56c6c;
  font-weight: 700;
}

.ef-title {
  font-size: 22px;
  font-weight: 700;
  color: var(--text-primary);
  margin: 0 0 12px;
}

.ef-message {
  font-size: 14px;
  color: var(--text-secondary);
  margin: 0 0 24px;
  line-height: 1.6;
}

.ef-details {
  margin: 0 0 20px;
  text-align: left;
  font-size: 12px;
  background: var(--bg-primary, #fafafa);
  border-radius: 6px;
  padding: 8px 12px;
  border: 1px dashed var(--border);
}
.ef-details summary {
  cursor: pointer;
  font-weight: 600;
  color: var(--text-secondary);
}
.ef-details pre {
  margin: 8px 0 0;
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--text-tertiary);
  font-family: 'SFMono-Regular', 'Consolas', monospace;
  font-size: 11px;
}

.ef-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin: 0 0 20px;
  flex-wrap: wrap;
}

.ef-contact {
  font-size: 12px;
  color: var(--text-tertiary);
  margin: 0;
}
.ef-contact a {
  color: var(--primary);
  text-decoration: none;
}
.ef-contact a:hover {
  text-decoration: underline;
}
</style>
