/**
 * useErrorHandler — グローバルエラーハンドラ
 *
 * 役割:
 * - Vue の `app.config.errorHandler` に登録するハンドラを生成
 * - 未捕捉の Promise rejection / window.onerror も拾う
 * - ユーザーには ElNotification で **要約のみ** 表示（stack は出さない）
 * - 開発者向けに console には完全な stack を出力
 * - 直近 50 件のエラーを inMemory に保持（後の Metrics 画面で参照可能）
 *
 * 使い方:
 *   import { installErrorHandler } from '@/composables/useErrorHandler'
 *   installErrorHandler(app)
 *
 * 設計メモ:
 * - i18n JSON を改変しないため、ja/zh/en のメッセージは inline 定義
 * - locale は localStorage の `strawberry_locale` から推測（i18n と同じキー）
 */

import type { App } from 'vue'
import { ElNotification } from 'element-plus'

export interface CapturedError {
  ts: number
  source: 'vue' | 'promise' | 'window' | 'manual'
  message: string
  stack?: string
  componentName?: string
  url?: string
}

const MAX_ERRORS = 50
const errorLog: CapturedError[] = []

// ----------------- i18n strings (inline, JSON を改変しないため) -----------------
type Lang = 'ja' | 'zh' | 'en'

const STRINGS: Record<Lang, Record<string, string>> = {
  ja: {
    globalTitle: 'エラーが発生しました',
    globalFallback: '申し訳ありません、予期しないエラーが発生しました。',
    network: 'ネットワークに接続できません。接続を確認してください。',
    aborted: '処理がキャンセルされました。',
    forbidden: 'アクセス権限がありません。',
    unauthorized: 'ログインが必要です。',
    notFound: 'リソースが見つかりません。',
    server: 'サーバーエラーが発生しました。しばらく経ってから再試行してください。',
  },
  zh: {
    globalTitle: '发生错误',
    globalFallback: '抱歉，发生了未预期的错误。',
    network: '网络连接失败,请检查您的连接。',
    aborted: '操作已被取消。',
    forbidden: '没有访问权限。',
    unauthorized: '需要登录。',
    notFound: '资源未找到。',
    server: '服务器错误,请稍后重试。',
  },
  en: {
    globalTitle: 'An Error Occurred',
    globalFallback: 'Sorry, an unexpected error occurred.',
    network: 'Network connection failed. Please check your connection.',
    aborted: 'The operation was cancelled.',
    forbidden: 'You do not have permission to access this resource.',
    unauthorized: 'Please log in to continue.',
    notFound: 'Resource not found.',
    server: 'A server error occurred. Please try again later.',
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

function tr(key: string): string {
  const lang = getLang()
  return STRINGS[lang][key] || STRINGS.ja[key] || key
}

// ----------------- public API -----------------

function pushError(e: CapturedError) {
  errorLog.push(e)
  if (errorLog.length > MAX_ERRORS) errorLog.shift()
}

export function getErrorLog(): readonly CapturedError[] {
  return errorLog
}

export function clearErrorLog() {
  errorLog.length = 0
}

/**
 * ユーザー向け通知 — stack を含まない、短い文言だけ
 */
function notifyUser(message: string) {
  ElNotification({
    title: tr('globalTitle'),
    message: message || tr('globalFallback'),
    type: 'error',
    duration: 5000,
    position: 'top-right',
  })
}

/**
 * 「ユーザーに見せる」短いメッセージへ要約
 * - Network エラー、HTTP エラー、AbortError などは個別文言
 * - それ以外は generic
 */
function summarize(err: unknown): string {
  if (err instanceof Error) {
    const m = err.message || ''
    if (/network|fetch|timeout/i.test(m)) return tr('network')
    if (/abort/i.test(m)) return tr('aborted')
    if (/403|forbidden/i.test(m)) return tr('forbidden')
    if (/401|unauthorized/i.test(m)) return tr('unauthorized')
    if (/404|not found/i.test(m)) return tr('notFound')
    if (/5\d\d/.test(m)) return tr('server')
    // ユーザー向けにそのまま出して良い短い文言ならそのまま使う
    return m.length > 0 && m.length < 120 ? m : tr('globalFallback')
  }
  return tr('globalFallback')
}

// HMR で多重登録しないようガード
let globalListenersBound = false

/**
 * Vue / window / unhandledrejection を全て一括登録
 */
export function installErrorHandler(app: App) {
  // Vue runtime error
  app.config.errorHandler = (err, instance, info) => {
    const e = err as Error
    const componentName =
      // @ts-expect-error internal Vue instance shape
      instance?.$options?.name || instance?.type?.name || 'Anonymous'

    console.error('[GlobalErrorHandler] Vue error', {
      info,
      component: componentName,
      error: e,
      stack: e?.stack,
    })

    pushError({
      ts: Date.now(),
      source: 'vue',
      message: e?.message || String(e),
      stack: e?.stack,
      componentName,
    })

    notifyUser(summarize(e))
  }

  // window 系リスナーは 1 回だけ登録（HMR 対策）
  if (globalListenersBound) return
  globalListenersBound = true

  // 未捕捉 Promise rejection
  window.addEventListener('unhandledrejection', (ev) => {
    const reason = ev.reason
    const e = reason instanceof Error ? reason : new Error(String(reason))

    console.error('[GlobalErrorHandler] Unhandled promise rejection', {
      reason,
      stack: e.stack,
    })

    pushError({
      ts: Date.now(),
      source: 'promise',
      message: e.message,
      stack: e.stack,
    })

    notifyUser(summarize(e))
  })

  // window.onerror
  window.addEventListener('error', (ev) => {
    // リソース読込エラー（img/script の onerror）はスキップ
    if (!ev.error && ev.target !== window) return
    const e = ev.error instanceof Error ? ev.error : new Error(ev.message || 'Unknown error')

    console.error('[GlobalErrorHandler] window.onerror', {
      message: ev.message,
      filename: ev.filename,
      lineno: ev.lineno,
      colno: ev.colno,
      stack: e.stack,
    })

    pushError({
      ts: Date.now(),
      source: 'window',
      message: e.message,
      stack: e.stack,
      url: ev.filename,
    })

    notifyUser(summarize(e))
  })
}

/**
 * 手動で「エラーログに記録 + 通知」する公開 API
 * try/catch の catch 節などから呼び出す用途
 */
export function reportError(err: unknown, contextMessage?: string) {
  const e = err instanceof Error ? err : new Error(String(err))
  console.error('[reportError]', contextMessage || '(no context)', e)
  pushError({
    ts: Date.now(),
    source: 'manual',
    message: contextMessage ? `${contextMessage}: ${e.message}` : e.message,
    stack: e.stack,
  })
}
