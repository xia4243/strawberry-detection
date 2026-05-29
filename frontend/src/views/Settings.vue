<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore, type ThemeMode } from '@/stores/theme'
import { formatDateJp } from '@/utils/format'
import { usePwa } from '@/composables/usePwa'

const router = useRouter()
const auth = useAuthStore()
const theme = useThemeStore()
const { t } = useI18n()

// PWA 状態
const { isPwa, canInstall, isInstalled, promptInstall } = usePwa()

async function onInstallPwa() {
  const result = await promptInstall()
  if (result === 'accepted') {
    ElMessage.success(t('settings.pwaInstallSuccess'))
  } else if (result === 'dismissed') {
    ElMessage.info(t('settings.pwaInstallCancelled'))
  } else {
    ElMessage.warning(t('settings.pwaInstallUnavailable'))
  }
}

// 用户默认偏好（存 localStorage）
// テーマ自体は theme store が独立して管理（strawberry_theme key）
const prefs = ref({
  defaultConf: 0.25,
  defaultIou: 0.45,
  notifyEmail: false,
  showJpClassName: true,
})

function loadPrefs() {
  const raw = localStorage.getItem('strawberry_prefs')
  if (raw) {
    try {
      const parsed = JSON.parse(raw)
      // 旧フォーマットの theme フィールドは捨てる（theme store が担当）
      delete parsed.theme
      prefs.value = { ...prefs.value, ...parsed }
    } catch {}
  }
}

function savePrefs() {
  localStorage.setItem('strawberry_prefs', JSON.stringify(prefs.value))
  ElMessage.success(t('settings.saved'))
}

function onThemeChange(next: ThemeMode) {
  theme.setTheme(next)
}

onMounted(loadPrefs)

function onLogout() {
  auth.logout()
  ElMessage.success(t('auth.logoutSuccess'))
  router.push('/login')
}
</script>

<template>
  <div class="page">
    <h2>{{ t('settings.title') }}</h2>
    <p class="subtitle">{{ t('settings.subtitle') }}</p>

    <!-- アカウント情報 -->
    <div class="card">
      <h3>{{ t('settings.accountInfo') }}</h3>
      <div v-if="auth.isAuthenticated && auth.user" class="account-info">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item :label="t('settings.username')">{{ auth.user.username }}</el-descriptions-item>
          <el-descriptions-item :label="t('settings.email')">{{ auth.user.email || t('settings.emailNotSet') }}</el-descriptions-item>
          <el-descriptions-item :label="t('settings.role')">{{ auth.user.role }}</el-descriptions-item>
          <el-descriptions-item :label="t('settings.registeredAt')">{{ formatDateJp(auth.user.createdAt) }}</el-descriptions-item>
          <el-descriptions-item :label="t('settings.lastLogin')">{{ formatDateJp(auth.user.lastLoginAt) }}</el-descriptions-item>
          <el-descriptions-item :label="t('settings.userId')">{{ auth.user.id }}</el-descriptions-item>
        </el-descriptions>
        <el-button @click="onLogout" type="danger" plain size="small" style="margin-top: 12px">
          {{ t('settings.logoutBtn') }}
        </el-button>
      </div>
      <div v-else class="not-logged-in">
        <p>{{ t('settings.loginRequired') }}</p>
        <router-link to="/login">
          <el-button type="primary" size="small">{{ t('settings.goLogin') }}</el-button>
        </router-link>
      </div>
    </div>

    <!-- 検出設定 -->
    <div class="card">
      <h3>{{ t('settings.detectParams') }}</h3>
      <p class="hint">
        {{ t('settings.detectParamsHint') }}
      </p>
      <el-form label-position="left" label-width="180px" size="small">
        <el-form-item :label="t('settings.confLabel')">
          <el-slider
            v-model="prefs.defaultConf"
            :min="0.05" :max="0.95" :step="0.05"
            show-input
            style="max-width: 460px"
          />
        </el-form-item>
        <el-form-item :label="t('settings.iouLabel')">
          <el-slider
            v-model="prefs.defaultIou"
            :min="0.1" :max="0.9" :step="0.05"
            show-input
            style="max-width: 460px"
          />
        </el-form-item>
      </el-form>
    </div>

    <!-- 表示設定 -->
    <div class="card">
      <h3>{{ t('settings.displaySection') }}</h3>
      <el-form label-position="left" label-width="180px" size="small">
        <el-form-item :label="t('settings.jpClassName')">
          <el-switch v-model="prefs.showJpClassName" />
          <span class="hint" style="margin-left: 8px">{{ t('settings.jpClassNameExample') }}</span>
        </el-form-item>
        <el-form-item :label="t('settings.emailNotify')">
          <el-switch v-model="prefs.notifyEmail" />
          <span class="hint" style="margin-left: 8px">{{ t('settings.emailNotifyHint') }}</span>
        </el-form-item>
        <el-form-item :label="t('settings.theme.label')">
          <el-radio-group :model-value="theme.mode" @update:model-value="onThemeChange">
            <el-radio value="light">{{ t('settings.theme.light') }}</el-radio>
            <el-radio value="dark">{{ t('settings.theme.dark') }}</el-radio>
            <el-radio value="system">{{ t('settings.theme.system') }}</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
    </div>

    <!-- 保存 -->
    <div class="card">
      <el-button type="primary" @click="savePrefs">{{ t('settings.saveBtn') }}</el-button>
    </div>

    <!-- PWA インストール -->
    <div class="card">
      <h3>📱 {{ t('settings.pwaTitle') }}</h3>
      <p class="hint" style="margin-bottom: 12px">
        {{ t('settings.pwaHint') }}
      </p>
      <div class="pwa-block">
        <div v-if="isPwa" class="pwa-status pwa-running">
          <el-icon><CircleCheck /></el-icon>
          <span>{{ t('settings.pwaRunning') }}</span>
        </div>
        <template v-else>
          <el-button v-if="canInstall" type="primary" @click="onInstallPwa">
            <el-icon style="margin-right: 4px"><Download /></el-icon>
            {{ t('settings.pwaInstall') }}
          </el-button>
          <div v-else-if="isInstalled" class="pwa-status pwa-installed">
            <el-icon><CircleCheck /></el-icon>
            <span>{{ t('settings.pwaInstalled') }}</span>
          </div>
          <div v-else class="pwa-status pwa-unavailable">
            <el-icon><InfoFilled /></el-icon>
            <div>
              <div>{{ t('settings.pwaUnavailable') }}</div>
              <div class="hint" style="margin-top: 4px">
                {{ t('settings.pwaTipIos') }}<br/>
                {{ t('settings.pwaTipAndroid') }}
              </div>
            </div>
          </div>
        </template>
      </div>
    </div>

    <!-- 関連 -->
    <div class="card">
      <h3>{{ t('settings.otherSection') }}</h3>
      <ul class="links">
        <li><router-link to="/faq">{{ t('settings.linkFaq') }}</router-link></li>
        <li><router-link to="/terms">{{ t('settings.linkTerms') }}</router-link></li>
        <li><router-link to="/privacy">{{ t('settings.linkPrivacy') }}</router-link></li>
        <li><router-link to="/about">{{ t('settings.linkAbout') }}</router-link></li>
      </ul>
    </div>
  </div>
</template>

<style scoped>
.hint {
  color: var(--text-tertiary);
  font-size: 12px;
}
.account-info {
  margin-top: 8px;
}
.not-logged-in {
  text-align: center;
  padding: 20px;
  color: var(--text-secondary);
}
.links {
  list-style: none;
  padding: 0;
  margin: 0;
}
.links li {
  padding: 6px 0;
}
.pwa-block {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.pwa-status {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 10px 12px;
  border-radius: 6px;
  font-size: 13px;
}
.pwa-running {
  background: var(--accent-light);
  color: var(--accent-dark);
}
.pwa-installed {
  background: var(--primary-light);
  color: var(--primary-dark);
}
.pwa-unavailable {
  background: #FFF8E1;
  color: #6B5500;
}
:root.dark .pwa-unavailable {
  background: rgba(255, 167, 38, 0.12);
  color: #FFCC80;
}
.pwa-status .el-icon {
  margin-top: 2px;
  font-size: 18px;
  flex-shrink: 0;
}
</style>
