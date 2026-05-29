<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useI18n } from 'vue-i18n'
import axios from 'axios'
import { useAuthStore } from '@/stores/auth'
import { formatDateJp, formatNumberJp } from '@/utils/format'

const router = useRouter()
const auth = useAuthStore()
const { t } = useI18n()

const stats = ref<any>(null)
const users = ref<any[]>([])
const loading = ref(false)

const isAdmin = computed(() => auth.user?.role === 'ADMIN')
const currentUserId = computed(() => auth.user?.id)

const client = axios.create({ baseURL: '/api', timeout: 30_000 })
client.interceptors.request.use((c) => {
  const t = localStorage.getItem('strawberry_token')
  if (t && c.headers) c.headers.Authorization = `Bearer ${t}`
  return c
})

async function load() {
  if (!isAdmin.value) return
  loading.value = true
  try {
    const [s, u] = await Promise.all([
      client.get('/v1/admin/stats'),
      client.get('/v1/admin/users'),
    ])
    stats.value = s.data
    users.value = u.data
  } catch (e: any) {
    ElMessage.error(t('admin.fetchError', { msg: e.message }))
  } finally {
    loading.value = false
  }
}

// Helper: extract a useful error message regardless of axios shape.
function errMsg(e: any): string {
  return e?.response?.data?.message
      || e?.response?.data?.error
      || e?.message
      || 'unknown error'
}

async function toggleEnable(row: any) {
  const confirmKey = row.enabled ? 'admin.confirmDisable' : 'admin.confirmEnable'
  try {
    await ElMessageBox.confirm(t(confirmKey, { name: row.username }), { type: 'warning' })
  } catch { return }
  loading.value = true
  try {
    const path = row.enabled ? 'disable' : 'enable'
    const { data } = await client.post(`/v1/admin/users/${row.id}/${path}`)
    Object.assign(row, data) // updated UserInfo
    ElMessage.success(t('admin.actionSuccess'))
  } catch (e: any) {
    ElMessage.error(t('admin.actionFailed', { msg: errMsg(e) }))
  } finally {
    loading.value = false
  }
}

async function toggleRole(row: any) {
  const promote = row.role !== 'ADMIN'
  const confirmKey = promote ? 'admin.confirmPromote' : 'admin.confirmDemote'
  try {
    await ElMessageBox.confirm(t(confirmKey, { name: row.username }), { type: 'warning' })
  } catch { return }
  loading.value = true
  try {
    const newRole = promote ? 'ADMIN' : 'USER'
    const { data } = await client.post(`/v1/admin/users/${row.id}/role`, { role: newRole })
    Object.assign(row, data)
    ElMessage.success(t('admin.actionSuccess'))
  } catch (e: any) {
    ElMessage.error(t('admin.actionFailed', { msg: errMsg(e) }))
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  if (!isAdmin.value) {
    ElMessage.warning(t('admin.permissionRequired'))
    router.push('/detect')
    return
  }
  load()
})
</script>

<template>
  <div class="page" v-loading="loading">
    <h2>🛠 {{ t('admin.title') }}</h2>
    <p class="subtitle">{{ t('admin.subtitle') }}</p>

    <div v-if="!isAdmin" class="card">
      <p>{{ t('admin.noPermission') }}</p>
    </div>

    <template v-else-if="stats">
      <!-- 全局统计 -->
      <div class="stats-row">
        <div class="card stat">
          <div class="stat-label">{{ t('admin.statTotalUsers') }}</div>
          <div class="stat-value tabular">{{ formatNumberJp(stats.totalUsers) }}</div>
        </div>
        <div class="card stat">
          <div class="stat-label">{{ t('admin.statTotalRecords') }}</div>
          <div class="stat-value tabular">{{ formatNumberJp(stats.totalRecords) }}</div>
        </div>
        <div class="card stat">
          <div class="stat-label">{{ t('admin.statActiveUsers') }}</div>
          <div class="stat-value tabular">{{ users.filter(u => u.enabled).length }}</div>
        </div>
        <div class="card stat">
          <div class="stat-label">{{ t('admin.statAdmins') }}</div>
          <div class="stat-value tabular">{{ users.filter(u => u.role === 'ADMIN').length }}</div>
        </div>
      </div>

      <!-- ユーザー一覧 -->
      <div class="card">
        <h3>{{ t('admin.userListTitle') }}</h3>
        <div class="table-scroll">
          <el-table :data="users" stripe size="small">
            <el-table-column prop="id" :label="t('admin.colId')" width="60" />
            <el-table-column prop="username" :label="t('admin.colUsername')" min-width="120" />
            <el-table-column prop="email" :label="t('admin.colEmail')" min-width="180" />
            <el-table-column prop="role" :label="t('admin.colRole')" width="100">
              <template #default="{ row }">
                <el-tag :type="row.role === 'ADMIN' ? 'danger' : 'info'" size="small">
                  {{ row.role }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column :label="t('admin.colStatus')" width="80">
              <template #default="{ row }">
                <el-tag :type="row.enabled ? 'success' : 'warning'" size="small">
                  {{ row.enabled ? t('admin.statusEnabled') : t('admin.statusDisabled') }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column :label="t('admin.colCreated')" width="160">
              <template #default="{ row }">
                {{ formatDateJp(row.createdAt) }}
              </template>
            </el-table-column>
            <el-table-column :label="t('admin.colLastLogin')" width="160">
              <template #default="{ row }">
                {{ formatDateJp(row.lastLoginAt) || '-' }}
              </template>
            </el-table-column>
            <!-- 操作列 / Actions column - new in v3.1 (user management) -->
            <el-table-column :label="t('admin.colActions')" width="260" fixed="right">
              <template #default="{ row }">
                <div class="actions-cell">
                  <!-- 自分自身は無効化/降格できない (backend 同様にガード) -->
                  <el-button
                    size="small"
                    :type="row.enabled ? 'warning' : 'success'"
                    :disabled="row.id === currentUserId"
                    @click="toggleEnable(row)"
                  >
                    {{ row.enabled ? t('admin.disable') : t('admin.enable') }}
                  </el-button>
                  <el-button
                    size="small"
                    type="primary"
                    :disabled="row.id === currentUserId"
                    @click="toggleRole(row)"
                  >
                    {{ row.role === 'ADMIN' ? t('admin.demoteToUser') : t('admin.promoteToAdmin') }}
                  </el-button>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>

      <!-- 最近の検出 -->
      <div class="card">
        <h3>{{ t('admin.recentTitle') }}</h3>
        <div class="table-scroll">
          <el-table :data="stats.recentRecords" stripe size="small">
            <el-table-column prop="id" :label="t('admin.colId')" width="60" />
            <el-table-column prop="originalFilename" :label="t('admin.colFilename')" min-width="200" />
            <el-table-column :label="t('admin.colUserId')" width="100">
              <template #default="{ row }">
                {{ row.userId ?? t('admin.anonymous') }}
              </template>
            </el-table-column>
            <el-table-column prop="totalDetections" :label="t('admin.colDetections')" width="80" />
            <el-table-column :label="t('admin.colDatetime')" width="160">
              <template #default="{ row }">
                {{ formatDateJp(row.createdAt) }}
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.stats-row {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 10px;
  margin-bottom: 14px;
}
.stat {
  text-align: center;
}
.stat-label {
  color: var(--text-secondary);
  font-size: 12px;
}
.stat-value {
  font-size: 26px;
  font-weight: 600;
  color: var(--primary);
  margin-top: 4px;
}
.actions-cell {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
</style>
