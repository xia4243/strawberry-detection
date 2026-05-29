<script setup lang="ts">
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useI18n } from 'vue-i18n'
import { api } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'
import { setLocale, SUPPORTED_LOCALES } from '@/i18n'

const { t, locale } = useI18n()
function handleLocaleChange(loc: string) {
  setLocale(loc)
}

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
// テーマ store を初期化（store 生成時に watcher が走り <html> に dark class が即時付与される）
const theme = useThemeStore()
const health = ref<{ backend: string; aiService: string } | null>(null)

function toggleTheme() {
  theme.toggle()
}

const themeTooltip = computed(() =>
  theme.isDark ? t('settings.theme.switchToLight') : t('settings.theme.switchToDark')
)

// レスポンシブ判定 — 768px 未満はモバイル扱い
const isMobile = ref(false)
function checkMobile() {
  isMobile.value = window.innerWidth < 768
}

// モバイル用ドロワー
const drawerOpen = ref(false)
function gotoFromDrawer(p: string) {
  drawerOpen.value = false
  router.push(p)
}

async function refreshHealth() {
  try {
    const h = await api.health()
    health.value = { backend: h.backend, aiService: h.aiService }
  } catch {
    health.value = { backend: 'down', aiService: 'unknown' }
  }
}

function handleUserCommand(cmd: string) {
  if (cmd === 'logout') {
    auth.logout()
    ElMessage.success(t('auth.logoutSuccess'))
    router.push('/detect')
  } else if (cmd === 'my-records') {
    router.push('/history?mine=1')
  } else if (cmd === 'settings') {
    router.push('/settings')
  } else if (cmd === 'admin') {
    router.push('/admin')
  }
}

onMounted(async () => {
  checkMobile()
  window.addEventListener('resize', checkMobile)
  refreshHealth()
  if (auth.isAuthenticated) {
    await auth.refreshMe()
  }
})

onUnmounted(() => {
  window.removeEventListener('resize', checkMobile)
})

// computed → 切换 locale 时响应式更新
const navItems = computed(() => [
  { path: '/', label: t('nav.home'), icon: 'House' },
  { path: '/detect', label: t('nav.detect'), icon: 'Camera' },
  { path: '/batch', label: t('nav.batch'), icon: 'Files' },
  { path: '/history', label: t('nav.history'), icon: 'Clock' },
  { path: '/dashboard', label: t('nav.dashboard'), icon: 'DataAnalysis' },
  { path: '/about', label: t('nav.about'), icon: 'InfoFilled' },
])

const currentLocale = computed(() =>
  SUPPORTED_LOCALES.find((l) => l.code === locale.value)
)
</script>

<template>
  <el-container class="layout">
    <el-header class="header">
      <div class="header-inner">
        <!-- モバイル: ハンバーガー -->
        <el-button
          v-if="isMobile"
          class="hamburger"
          text
          @click="drawerOpen = true"
          aria-label="メニュー"
        >
          <el-icon :size="22"><Menu /></el-icon>
        </el-button>

        <div class="brand">
          <span class="brand-icon">🍓</span>
          <span class="brand-text">{{ t('app.brand') }}</span>
        </div>

        <!-- デスクトップ: 横メニュー -->
        <el-menu
          v-if="!isMobile"
          mode="horizontal"
          :default-active="route.path"
          :ellipsis="false"
          @select="(p: string) => router.push(p)"
          class="nav-menu"
        >
          <el-menu-item v-for="item in navItems" :key="item.path" :index="item.path">
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
          </el-menu-item>
        </el-menu>

        <!-- 健康状態（デスクトップのみ） -->
        <div v-if="!isMobile" class="health-indicators">
          <el-tooltip content="Backend">
            <el-tag :type="health?.backend === 'ok' ? 'success' : 'danger'" size="small">
              API
            </el-tag>
          </el-tooltip>
          <el-tooltip content="AI Service">
            <el-tag :type="health?.aiService === 'ok' ? 'success' : 'warning'" size="small">
              AI
            </el-tag>
          </el-tooltip>
        </div>

        <div class="user-area">
          <!-- ダーク/ライト切替ボタン -->
          <el-tooltip :content="themeTooltip" placement="bottom">
            <button
              type="button"
              class="theme-toggle"
              @click="toggleTheme"
              :aria-label="themeTooltip"
            >
              <el-icon :size="18">
                <Moon v-if="!theme.isDark" />
                <Sunny v-else />
              </el-icon>
            </button>
          </el-tooltip>

          <!-- 言語切替 — モバイルでは旗のみ -->
          <el-dropdown @command="handleLocaleChange" trigger="click" size="small">
            <span class="locale-trigger">
              {{ currentLocale?.flag }}
              <span v-if="!isMobile" class="locale-label">{{ currentLocale?.label }}</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item
                  v-for="l in SUPPORTED_LOCALES"
                  :key="l.code"
                  :command="l.code"
                >
                  {{ l.flag }} {{ l.label }}
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>

          <template v-if="auth.isAuthenticated">
            <el-dropdown @command="handleUserCommand">
              <span class="user-trigger">
                <el-icon><UserFilled /></el-icon>
                <span v-if="!isMobile">{{ auth.user?.username }}</span>
                <el-icon v-if="!isMobile"><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item disabled>
                    {{ auth.user?.username }}
                  </el-dropdown-item>
                  <el-dropdown-item command="my-records">{{ t('nav.myRecords') }}</el-dropdown-item>
                  <el-dropdown-item command="settings">{{ t('nav.settings') }}</el-dropdown-item>
                  <el-dropdown-item v-if="auth.user?.role === 'ADMIN'" command="admin">
                    🛠 {{ t('nav.admin') }}
                  </el-dropdown-item>
                  <el-dropdown-item divided command="logout">{{ t('nav.logout') }}</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button v-if="!isMobile" text @click="router.push('/login')">{{ t('nav.login') }}</el-button>
            <el-button
              type="primary"
              :plain="!isMobile"
              size="small"
              @click="router.push(isMobile ? '/login' : '/register')"
            >
              {{ isMobile ? t('nav.login') : t('nav.register') }}
            </el-button>
          </template>
        </div>
      </div>
    </el-header>

    <!-- モバイル用ドロワーメニュー -->
    <el-drawer
      v-model="drawerOpen"
      direction="ltr"
      size="78%"
      :with-header="false"
      :show-close="false"
      class="mobile-drawer"
    >
      <div class="drawer-header">
        <span class="brand-icon">🍓</span>
        <span class="brand-text">{{ t('app.brand') }}</span>
      </div>
      <div class="drawer-nav">
        <div
          v-for="item in navItems"
          :key="item.path"
          class="drawer-nav-item"
          :class="{ active: route.path === item.path }"
          @click="gotoFromDrawer(item.path)"
        >
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </div>
      </div>

      <div class="drawer-section">
        <div class="drawer-section-label">{{ t('drawer.accountSection') }}</div>
        <template v-if="auth.isAuthenticated">
          <div class="drawer-nav-item" @click="gotoFromDrawer('/history?mine=1')">
            <el-icon><User /></el-icon>
            <span>{{ t('nav.myRecords') }}</span>
          </div>
          <div class="drawer-nav-item" @click="gotoFromDrawer('/settings')">
            <el-icon><Setting /></el-icon>
            <span>{{ t('nav.settings') }}</span>
          </div>
          <div
            v-if="auth.user?.role === 'ADMIN'"
            class="drawer-nav-item"
            @click="gotoFromDrawer('/admin')"
          >
            <el-icon><Tools /></el-icon>
            <span>{{ t('nav.admin') }}</span>
          </div>
        </template>
        <template v-else>
          <div class="drawer-nav-item" @click="gotoFromDrawer('/login')">
            <el-icon><Key /></el-icon>
            <span>{{ t('nav.login') }}</span>
          </div>
          <div class="drawer-nav-item" @click="gotoFromDrawer('/register')">
            <el-icon><Plus /></el-icon>
            <span>{{ t('nav.register') }}</span>
          </div>
        </template>
      </div>

      <div class="drawer-section">
        <div class="drawer-section-label">{{ t('drawer.infoSection') }}</div>
        <div class="drawer-nav-item" @click="gotoFromDrawer('/notices')">
          <el-icon><Bell /></el-icon><span>{{ t('nav.notices') }}</span>
        </div>
        <div class="drawer-nav-item" @click="gotoFromDrawer('/faq')">
          <el-icon><QuestionFilled /></el-icon><span>{{ t('nav.faq') }}</span>
        </div>
        <div class="drawer-nav-item" @click="gotoFromDrawer('/terms')">
          <el-icon><Document /></el-icon><span>{{ t('nav.terms') }}</span>
        </div>
        <div class="drawer-nav-item" @click="gotoFromDrawer('/privacy')">
          <el-icon><Lock /></el-icon><span>{{ t('nav.privacy') }}</span>
        </div>
      </div>

      <div class="drawer-footer">
        <small>© 2026 Strawberry Detection</small>
      </div>
    </el-drawer>

    <el-main class="main">
      <router-view v-slot="{ Component }">
        <transition name="fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </el-main>

    <el-footer class="footer">
      <span class="footer-copy">© 2026 Strawberry Detection · Vue 3 + Spring Boot + FastAPI + YOLOv8</span>
      <span class="footer-links">
        <router-link to="/notices">📢 {{ t('nav.notices') }}</router-link>
        <router-link to="/faq">{{ t('nav.faq') }}</router-link>
        <router-link to="/terms">{{ t('nav.terms') }}</router-link>
        <router-link to="/privacy">{{ t('nav.privacy') }}</router-link>
        <router-link to="/about">{{ t('nav.about') }}</router-link>
      </span>
    </el-footer>
  </el-container>
</template>

<style scoped>
.layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.header {
  background: var(--bg-card);
  border-bottom: 1px solid var(--border);
  padding: 0;
  height: 52px;
  box-shadow: var(--shadow-sm);
}

.header-inner {
  max-width: 1400px;
  margin: 0 auto;
  height: 52px;
  display: flex;
  align-items: center;
  padding: 0 20px;
  gap: 20px;
}

.hamburger {
  margin-right: -4px;
  margin-left: -8px;
  padding: 6px 8px;
  height: 40px;
}

.brand {
  font-size: 16px;
  font-weight: 700;
  color: var(--primary);
  display: flex;
  align-items: center;
  gap: 4px;
  white-space: nowrap;
}
.brand-icon { font-size: 18px; }

.nav-menu {
  flex: 1;
  border-bottom: none !important;
}

.health-indicators {
  display: flex;
  gap: 6px;
}

.user-area {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: 12px;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 4px;
  cursor: pointer;
  padding: 4px 12px;
  border-radius: 6px;
  color: var(--text-primary);
  font-size: 14px;
}

.user-trigger:hover {
  background: rgba(0, 0, 0, 0.04);
}
:root.dark .user-trigger:hover {
  background: rgba(255, 255, 255, 0.06);
}

.locale-trigger {
  cursor: pointer;
  font-size: 13px;
  color: var(--text-secondary);
  padding: 4px 10px;
  border-radius: 4px;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.locale-trigger:hover {
  background: rgba(0, 0, 0, 0.04);
}
:root.dark .locale-trigger:hover {
  background: rgba(255, 255, 255, 0.06);
}

/* ダーク/ライト テーマ切替ボタン */
.theme-toggle {
  background: transparent;
  border: none;
  cursor: pointer;
  padding: 6px 8px;
  border-radius: 6px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: var(--text-secondary);
  transition: background-color 0.18s ease, color 0.18s ease;
  outline: none;
}
.theme-toggle:hover {
  background: rgba(0, 0, 0, 0.05);
  color: var(--primary);
}
:root.dark .theme-toggle:hover {
  background: rgba(255, 255, 255, 0.08);
  color: var(--primary);
}
.theme-toggle:focus-visible {
  outline: 2px solid var(--primary);
  outline-offset: 1px;
}

.main {
  flex: 1;
  padding: 0;
  background: var(--bg-primary);
}

.footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: var(--text-tertiary);
  font-size: 11px;
  background: var(--bg-card);
  border-top: 1px solid var(--border);
  padding: 10px 20px;
  height: auto;
  flex-wrap: wrap;
  gap: 6px;
}
.footer-links {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
}
.footer-links a {
  color: var(--text-secondary);
  font-size: 11px;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.15s;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

/* ===========================
   Drawer (Mobile)
   =========================== */
.drawer-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 16px 20px;
  border-bottom: 1px solid var(--border);
  font-size: 16px;
  font-weight: 700;
  color: var(--primary);
}
.drawer-nav {
  padding: 8px 0;
}
.drawer-nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 20px;
  font-size: 15px;
  color: var(--text-primary);
  cursor: pointer;
  transition: background 0.15s;
}
.drawer-nav-item:hover {
  background: rgba(25, 118, 210, 0.06);
}
.drawer-nav-item.active {
  background: var(--primary-light);
  color: var(--primary);
  font-weight: 600;
  border-left: 3px solid var(--primary);
  padding-left: 17px;
}
.drawer-nav-item .el-icon {
  font-size: 18px;
}
.drawer-section {
  border-top: 1px solid var(--border);
  padding: 8px 0;
}
.drawer-section-label {
  padding: 8px 20px 4px;
  font-size: 11px;
  color: var(--text-tertiary);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
.drawer-footer {
  padding: 16px 20px;
  color: var(--text-tertiary);
  font-size: 11px;
  text-align: center;
}

/* ===========================
   Responsive — Mobile
   =========================== */
@media (max-width: 767px) {
  .header-inner {
    padding: 0 10px;
    gap: 8px;
  }
  .brand {
    flex: 1;
    min-width: 0;
  }
  .brand-text {
    max-width: 160px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 14px;
  }
  .user-area {
    margin-left: 0;
    gap: 4px;
  }
  .locale-trigger {
    padding: 4px 6px;
  }
  .user-trigger {
    padding: 4px 8px;
  }
  .theme-toggle {
    padding: 6px;
  }
  .footer {
    flex-direction: column;
    align-items: flex-start;
    padding: 10px 12px;
  }
  .footer-copy {
    font-size: 10px;
  }
}
</style>
