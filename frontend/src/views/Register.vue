<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()
const { t } = useI18n()

const form = ref({ username: '', email: '', password: '', password2: '' })
const loading = ref(false)

async function onSubmit() {
  if (!form.value.username || !form.value.password) {
    ElMessage.warning(t('register.warnRequired'))
    return
  }
  if (form.value.username.length < 3) {
    ElMessage.warning(t('register.warnUsernameLen'))
    return
  }
  if (form.value.password.length < 6) {
    ElMessage.warning(t('register.warnPasswordLen'))
    return
  }
  if (form.value.password !== form.value.password2) {
    ElMessage.warning(t('register.warnPasswordMismatch'))
    return
  }

  loading.value = true
  try {
    await auth.register(form.value.username, form.value.email, form.value.password)
    ElMessage.success(t('register.success'))
    router.push('/detect')
  } catch (e: any) {
    ElMessage.error(e.message || t('register.errorFailed'))
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-card card">
      <h2>🍓 {{ t('register.title') }}</h2>
      <p class="subtitle">{{ t('register.subtitle') }}</p>

      <el-form @submit.prevent="onSubmit" label-position="top">
        <el-form-item :label="t('register.username')">
          <el-input v-model="form.username" placeholder="username" />
        </el-form-item>
        <el-form-item :label="t('register.email')">
          <el-input v-model="form.email" placeholder="email@example.com" />
        </el-form-item>
        <el-form-item :label="t('register.password')">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            autocomplete="new-password"
          />
        </el-form-item>
        <el-form-item :label="t('register.passwordConfirm')">
          <el-input
            v-model="form.password2"
            type="password"
            show-password
            autocomplete="new-password"
            @keyup.enter="onSubmit"
          />
        </el-form-item>
        <el-button
          type="primary"
          @click="onSubmit"
          :loading="loading"
          style="width: 100%"
        >
          {{ t('register.submit') }}
        </el-button>
      </el-form>

      <div class="footer-link">
        {{ t('register.hasAccount') }}
        <router-link to="/login">{{ t('register.loginLink') }}</router-link>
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
