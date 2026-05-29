/**
 * usePwa — PWA 安裝状態とインストール促進を扱う Composable
 *
 * 使い方:
 *   const { isPwa, canInstall, promptInstall, isInstalled } = usePwa()
 *
 *   <el-button v-if="canInstall" @click="promptInstall">PWA を有効化</el-button>
 *   <el-tag v-else-if="isInstalled">インストール済み</el-tag>
 *
 * - isPwa: display-mode が standalone（= ホーム画面から起動された PWA として動作中）
 * - canInstall: ブラウザが `beforeinstallprompt` を発火し、インストール可能な状態
 * - isInstalled: すでにホーム画面に追加済み or PWA として実行中
 * - promptInstall(): ネイティブインストールダイアログを表示
 *
 * 注意:
 * - Safari (iOS) は `beforeinstallprompt` を発火しない → 案内文表示にフォールバック
 * - Chromium 系 (Chrome, Edge, Brave) と Android Chrome で動作
 */

import { ref, onMounted, onUnmounted, readonly } from 'vue'

// `BeforeInstallPromptEvent` は標準 lib.dom.d.ts に無いので最小限の型定義
interface BeforeInstallPromptEvent extends Event {
  readonly platforms: string[]
  readonly userChoice: Promise<{
    outcome: 'accepted' | 'dismissed'
    platform: string
  }>
  prompt(): Promise<void>
}

// 1 ページに複数コンポーネントから呼ばれても 1 つの状態を共有するため、モジュールスコープで保持
let deferredPrompt: BeforeInstallPromptEvent | null = null
const canInstallState = ref(false)
const isInstalledState = ref(false)
const isPwaState = ref(false)

let listenersBound = false

function checkDisplayMode() {
  // standalone モード（PWA として起動）
  const isStandalone =
    window.matchMedia('(display-mode: standalone)').matches ||
    // iOS Safari
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    (window.navigator as any).standalone === true

  isPwaState.value = isStandalone
  if (isStandalone) {
    isInstalledState.value = true
    canInstallState.value = false
  }
}

function bindGlobalListeners() {
  if (listenersBound) return
  listenersBound = true

  // インストール可能になった瞬間
  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault()
    deferredPrompt = e as BeforeInstallPromptEvent
    canInstallState.value = true
  })

  // インストール完了
  window.addEventListener('appinstalled', () => {
    deferredPrompt = null
    canInstallState.value = false
    isInstalledState.value = true
  })

  // display-mode 変化を監視（タブを PWA としてポップアウトされた等）
  const mql = window.matchMedia('(display-mode: standalone)')
  const onChange = () => checkDisplayMode()
  // 互換: addEventListener が無い古いブラウザでは addListener
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  if ((mql as any).addEventListener) {
    mql.addEventListener('change', onChange)
  } else {
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    ;(mql as any).addListener(onChange)
  }
}

export function usePwa() {
  onMounted(() => {
    bindGlobalListeners()
    checkDisplayMode()
  })

  // 単一インスタンスがメモリリークしない範囲で、特に teardown は必要ない
  // （複数コンポーネントが共有するので、片方が unmount しても他方は維持）
  onUnmounted(() => {
    // noop（グローバル状態は維持）
  })

  /**
   * ネイティブインストールダイアログを表示
   * 戻り値: accepted = ユーザーが受け入れた / dismissed = 拒否 / unavailable = プロンプト不可
   */
  async function promptInstall(): Promise<'accepted' | 'dismissed' | 'unavailable'> {
    if (!deferredPrompt) return 'unavailable'
    try {
      await deferredPrompt.prompt()
      const choice = await deferredPrompt.userChoice
      // 一度使ったらブラウザの仕様で破棄
      deferredPrompt = null
      canInstallState.value = false
      if (choice.outcome === 'accepted') {
        isInstalledState.value = true
      }
      return choice.outcome
    } catch {
      return 'unavailable'
    }
  }

  return {
    isPwa: readonly(isPwaState),
    canInstall: readonly(canInstallState),
    isInstalled: readonly(isInstalledState),
    promptInstall,
  }
}
