<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Download, Search, Document } from '@element-plus/icons-vue'
import { useI18n } from 'vue-i18n'
import { api, type DetectionResponse } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { formatDateJp } from '@/utils/format'

const { t } = useI18n()
const route = useRoute()
const auth = useAuthStore()

const loading = ref(false)
const records = ref<DetectionResponse[]>([])
const total = ref(0)
const page = ref(0)
const size = ref(12)

// 検索フィルタ
const filterFilename = ref('')
const filterClass = ref('')

const isMine = computed(() => route.query.mine === '1' && auth.isAuthenticated)

const filteredRecords = computed(() => {
  return records.value.filter((r) => {
    if (filterFilename.value &&
        !r.originalFilename.toLowerCase().includes(filterFilename.value.toLowerCase())) {
      return false
    }
    if (filterClass.value && !r.summary?.[filterClass.value]) {
      return false
    }
    return true
  })
})

async function load() {
  loading.value = true
  try {
    const data = isMine.value
      ? await api.myRecords(page.value, size.value)
      : await api.listRecords(page.value, size.value)
    records.value = data.content
    total.value = data.totalElements
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

async function remove(id: number) {
  try {
    await ElMessageBox.confirm(t('history.confirmDelete'), t('history.confirmTitle'), {
      confirmButtonText: t('history.deleteBtn'),
      cancelButtonText: t('history.cancelBtn'),
      type: 'warning',
    })
    await api.deleteRecord(id)
    ElMessage.success(t('history.deleteSuccess'))
    load()
  } catch {
    /* cancelled */
  }
}

async function exportCsv() {
  try {
    const blob = await api.exportCsv()
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `records-${new Date().toISOString().slice(0, 10)}.csv`
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success(t('history.csvSuccess'))
  } catch (e: any) {
    ElMessage.error(t('history.csvError', { msg: e.message }))
  }
}

function clearFilters() {
  filterFilename.value = ''
  filterClass.value = ''
}

function fmt(s: string) {
  return formatDateJp(s)
}

onMounted(load)
</script>

<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2>{{ isMine ? t('history.titleMine') : t('history.titleAll') }}</h2>
        <p v-if="isMine && auth.user" style="color: var(--text-secondary); margin: 0; font-size: 12px;">
          {{ t('history.mineSubtitle', { user: auth.user.username, count: total }) }}
        </p>
        <p v-else style="color: var(--text-secondary); margin: 0; font-size: 12px;">
          {{ t('history.allSubtitle', { count: total }) }}
        </p>
      </div>
      <div class="actions-bar">
        <el-button size="small" @click="exportCsv">
          <el-icon><Document /></el-icon>
          <span style="margin-left: 4px">{{ t('history.csvExport') }}</span>
        </el-button>
      </div>
    </div>

    <!-- 検索フィルタ -->
    <div class="card filter-bar">
      <el-icon><Search /></el-icon>
      <el-input
        v-model="filterFilename"
        :placeholder="t('history.searchPlaceholder')"
        size="small"
        clearable
        style="max-width: 280px; margin-left: 8px"
      />
      <el-select
        v-model="filterClass"
        :placeholder="t('history.classPlaceholder')"
        size="small"
        clearable
        style="width: 200px; margin-left: 8px"
      >
        <el-option :label="t('history.classAll')" value="" />
        <el-option :label="t('history.classMs')" value="MS" />
        <el-option :label="t('history.classFds')" value="FDS" />
        <el-option :label="t('history.classFs')" value="FS" />
        <el-option :label="t('history.classTs')" value="TS" />
      </el-select>
      <el-button size="small" link @click="clearFilters" v-if="filterFilename || filterClass">
        {{ t('history.clearBtn') }}
      </el-button>
      <span class="filter-stats">
        {{ t('history.filterStats', { shown: filteredRecords.length, total: records.length }) }}
      </span>
    </div>

    <div v-loading="loading" class="grid">
      <div v-for="r in filteredRecords" :key="r.id" class="card item">
        <img :src="r.imageUrl" :alt="r.originalFilename" class="thumb" />
        <div class="info">
          <div class="filename" :title="r.originalFilename">{{ r.originalFilename }}</div>
          <div class="meta">{{ fmt(r.createdAt) }}</div>
          <div class="tags">
            <el-tag size="small">{{ t('history.totalLabel', { count: r.total }) }}</el-tag>
            <el-tag
              v-for="(count, cls) in r.summary"
              :key="cls"
              size="small"
              type="info"
              style="margin-left: 4px"
            >
              {{ cls }}: {{ count }}
            </el-tag>
          </div>
          <div class="actions">
            <el-button text size="small" tag="a" :href="api.pdfUrl(r.id)" target="_blank">PDF</el-button>
            <el-button text size="small" @click="$router.push(`/share/${r.id}`)">{{ t('history.shareBtn') }}</el-button>
            <el-button text type="danger" size="small" @click="remove(r.id)">{{ t('history.deleteBtn') }}</el-button>
          </div>
        </div>
      </div>

      <div v-if="!loading && filteredRecords.length === 0" class="empty">
        <p v-if="records.length === 0">
          {{ t('history.emptyNoRecord') }}<router-link to="/detect">{{ t('history.emptyFirstDetect') }}</router-link>
        </p>
        <p v-else>
          {{ t('history.emptyNoMatch') }}
          <el-button text type="primary" @click="clearFilters">{{ t('history.clearFilters') }}</el-button>
        </p>
      </div>
    </div>

    <el-pagination
      v-if="total > size"
      v-model:current-page="page"
      :page-size="size"
      :total="total"
      :page-sizes="[12, 24, 48]"
      layout="prev, pager, next, sizes, total"
      @current-change="(p: number) => { page = p - 1; load() }"
      @size-change="(s: number) => { size = s; page = 0; load() }"
      style="margin-top: 16px; justify-content: center;"
    />
  </div>
</template>

<style scoped>
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
  flex-wrap: wrap;
  gap: 8px;
}
.actions-bar {
  display: flex;
  gap: 6px;
}
.filter-bar {
  display: flex;
  align-items: center;
  padding: 10px 14px !important;
  flex-wrap: wrap;
  gap: 4px;
}
.filter-stats {
  margin-left: auto;
  color: var(--text-tertiary);
  font-size: 12px;
}
.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 12px;
}
.item {
  padding: 10px !important;
  margin-bottom: 0 !important;
}
.thumb {
  width: 100%;
  aspect-ratio: 4 / 3;
  object-fit: cover;
  border-radius: 4px;
  background: #f3f4f6;
}
.info {
  margin-top: 6px;
}
.filename {
  font-weight: 500;
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.meta {
  color: var(--text-secondary);
  font-size: 11px;
  margin: 2px 0;
}
.tags {
  margin: 6px 0;
}
.actions {
  display: flex;
  justify-content: flex-end;
  gap: 0;
}
.empty {
  grid-column: 1 / -1;
  text-align: center;
  padding: 40px;
  color: var(--text-secondary);
}
</style>
