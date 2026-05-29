import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
// Element Plus 暗黑模式 CSS 变量（必须在 main.css 之前 import，让 main.css 的 :root.dark 覆盖能生效）
import 'element-plus/theme-chalk/dark/css-vars.css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

import App from './App.vue'
import router from './router'
import { i18n } from './i18n'
import './styles/main.css'
import { installErrorHandler } from './composables/useErrorHandler'

const app = createApp(App)
app.use(i18n)

// Element Plus icons 全局注册
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component as any)
}

app.use(createPinia())
app.use(router)
app.use(ElementPlus)

// グローバルエラーハンドラ — Vue / promise / window のすべてを一括補足
// ElementPlus を install したあとで呼ぶこと（ElNotification を使うため）
installErrorHandler(app)

app.mount('#app')
