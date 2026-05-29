import { defineStore } from 'pinia'
import { ref, computed, watch } from 'vue'

/**
 * テーマモード
 * - light: 明るい
 * - dark: 暗い
 * - system: OS の prefers-color-scheme に追従
 */
export type ThemeMode = 'light' | 'dark' | 'system'

const STORAGE_KEY = 'strawberry_theme'
const DARK_CLASS = 'dark'

function readStored(): ThemeMode {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (raw === 'light' || raw === 'dark' || raw === 'system') return raw
  } catch {}
  return 'system'
}

function getSystemPrefersDark(): boolean {
  if (typeof window === 'undefined' || !window.matchMedia) return false
  return window.matchMedia('(prefers-color-scheme: dark)').matches
}

function applyDomClass(isDark: boolean) {
  if (typeof document === 'undefined') return
  const html = document.documentElement
  if (isDark) html.classList.add(DARK_CLASS)
  else html.classList.remove(DARK_CLASS)
  // Element Plus が dark を判定する color-scheme も同期させる
  html.style.colorScheme = isDark ? 'dark' : 'light'
}

export const useThemeStore = defineStore('theme', () => {
  // ユーザー選択（永続化対象）
  const mode = ref<ThemeMode>(readStored())

  // 実際に適用されている状態（system のときに OS から推定）
  const systemDark = ref<boolean>(getSystemPrefersDark())

  // 現在 dark を適用しているか
  const isDark = computed(() => {
    if (mode.value === 'dark') return true
    if (mode.value === 'light') return false
    return systemDark.value
  })

  // mode と systemDark の変化を DOM と localStorage に反映
  watch(
    [mode, systemDark],
    () => {
      applyDomClass(isDark.value)
      try {
        localStorage.setItem(STORAGE_KEY, mode.value)
      } catch {}
    },
    { immediate: true }
  )

  // システムテーマ変化の購読
  if (typeof window !== 'undefined' && window.matchMedia) {
    const mq = window.matchMedia('(prefers-color-scheme: dark)')
    const handler = (e: MediaQueryListEvent) => {
      systemDark.value = e.matches
    }
    // 一部の古い iOS Safari は addEventListener を持たないので両対応
    if (mq.addEventListener) mq.addEventListener('change', handler)
    else if ((mq as any).addListener) (mq as any).addListener(handler)
  }

  /** light <-> dark のトグル（system だった場合は現在の見た目の逆へ） */
  function toggle() {
    if (mode.value === 'system') {
      mode.value = systemDark.value ? 'light' : 'dark'
    } else if (mode.value === 'light') {
      mode.value = 'dark'
    } else {
      mode.value = 'light'
    }
  }

  function setTheme(next: ThemeMode) {
    mode.value = next
  }

  return { mode, isDark, systemDark, toggle, setTheme }
})
