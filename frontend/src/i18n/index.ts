import { createI18n } from 'vue-i18n'
import ja from './ja.json'
import zh from './zh.json'
import en from './en.json'

const LOCALE_KEY = 'strawberry_locale'

function detectLocale(): string {
  const saved = localStorage.getItem(LOCALE_KEY)
  if (saved) return saved
  const browser = navigator.language.toLowerCase()
  if (browser.startsWith('ja')) return 'ja'
  if (browser.startsWith('zh')) return 'zh'
  return 'ja'   // 默认日文（日本市场为主）
}

export const i18n = createI18n({
  legacy: false,
  locale: detectLocale(),
  fallbackLocale: 'ja',
  messages: { ja, zh, en },
})

export function setLocale(loc: string) {
  i18n.global.locale.value = loc as any
  localStorage.setItem(LOCALE_KEY, loc)
  document.documentElement.lang = loc === 'zh' ? 'zh-CN' : loc
}

export const SUPPORTED_LOCALES = [
  { code: 'ja', label: '日本語', flag: '🇯🇵' },
  { code: 'zh', label: '中文', flag: '🇨🇳' },
  { code: 'en', label: 'English', flag: '🇬🇧' },
]
