<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()
const { t } = useI18n()

const form = ref({ username: '', password: '' })
const loading = ref(false)

async function onSubmit() {
  if (!form.value.username || !form.value.password) {
    ElMessage.warning(t('login.warnRequired'))
    return
  }
  loading.value = true
  try {
    await auth.login(form.value.username, form.value.password)
    ElMessage.success(t('login.welcome', { name: auth.user?.username ?? '' }))
    router.push('/detect')
  } catch (e: any) {
    ElMessage.error(e.message || t('login.errorFailed'))
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-card card">
      <h2>🍓 {{ t('login.title') }}</h2>
      <p class="subtitle">{{ t('login.subtitle') }}</p>

      <el-form @submit.prevent="onSubmit" label-position="top">
        <el-form-item :label="t('login.username')">
          <el-input
            v-model="form.username"
            placeholder="username"
            autocomplete="username"
            @keyup.enter="onSubmit"
          />
        </el-form-item>
        <el-form-item :label="t('login.password')">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="password"
            show-password
            autocomplete="current-password"
            @keyup.enter="onSubmit"
          />
        </el-form-item>
        <el-button
          type="primary"
          @click="onSubmit"
          :loading="loading"
          style="width: 100%"
        >
          {{ t('login.submit') }}
        </el-button>
      </el-form>

      <div class="footer-link">
        {{ t('login.noAccount') }}
        <router-link to="/register">{{ t('login.registerLink') }}</router-link>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  min-height: calc(100vh - 120px);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
}
.auth-card {
  max-width: 420px;
  width: 100%;
}
h2 {
  margin: 0 0 4px 0;
}
.subtitle {
  color: var(--text-secondary);
  font-size: 13px;
  margin: 0 0 20px 0;
}
.footer-link {
  margin-top: 16px;
  text-align: center;
  font-size: 13px;
  color: var(--text-secondary);
}
</style>
