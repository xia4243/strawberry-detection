<!--
  Metrics.vue — フロントエンド性能メトリクス (Admin only)

  表示内容:
    1. ナビゲーション系（DNS / TCP / TTFB / DOM Complete 等）
    2. ラベル別集計（P50 / P95 / max / count）
    3. 直近 100 件の生データ（タイムライン）
    4. 直近 50 件のエラーログ（GlobalErrorHandler 由来）

  Access:
    - /metrics に Admin のみアクセス可（Admin.vue と同じ RBAC パターン）

  Data:
    - usePerformance() + getErrorLog() の inMemory 状態を直接参照
    - 「サーバーには送らない」(プライバシー / シンプルさ)
-->
<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { usePerformance } from '@/composables/usePerformance'
import { getErrorLog, clearErrorLog, type CapturedError } from '@/composables/useErrorHandler'

const router = useRouter()
const auth = useAuthStore()
const perf = usePerformance()

const isAdmin = computed(() => auth.user?.role === 'ADMIN')

// ---- inline i18n ----
type Lang = 'ja' | 'zh' | 'en'
const STRINGS: Record<Lang, Record<string, string>> = {
  ja: {
    title: 'フロントエンド性能メトリクス',
    subtitle: 'ブラウザ計測値・直近 100 件 / メモリ内のみ保持',
    permissionRequired: '管理者権限が必要です',
    noPermission: 'このページを表示する権限がありません。',
    refresh: '更新',
    clear: 'クリア',
    autoRefresh: '自動更新',
    navTitle: 'ナビゲーション計測',
    navHint: 'ページ初回ロード時のブラウザ計測値',
    dns: 'DNS',
    tcp: 'TCP',
    ttfb: 'TTFB',
    download: 'Download',
    domInteractive: 'DOM Interactive',
    domComplete: 'DOM Complete',
    loadEvent: 'Load Event',
    summaryTitle: 'ラベル別集計',
    summaryHint: 'ラベル毎の P50/P95/最大値',
    colLabel: 'ラベル',
    colCount: '回数',
    colP50: 'P50 (ms)',
    colP95: 'P95 (ms)',
    colMax: 'Max (ms)',
    colMin: 'Min (ms)',
    colAvg: '平均 (ms)',
    timelineTitle: '計測タイムライン（直近 100 件）',
    colTime: '時刻',
    colDuration: '所要 (ms)',
    colMeta: 'Meta',
    errorTitle: 'エラーログ（直近 50 件）',
    colSource: 'ソース',
    colMessage: 'メッセージ',
    colComponent: 'コンポーネント',
    noData: 'まだデータがありません。検出を実行すると記録されます。',
    noErrors: 'エラーはありません。',
    cleared: 'クリアしました',
  },
  zh: {
    title: '前端性能指标',
    subtitle: '浏览器测量值,仅保留内存中最近 100 条',
    permissionRequired: '需要管理员权限',
    noPermission: '您没有权限查看此页面。',
    refresh: '刷新',
    clear: '清空',
    autoRefresh: '自动刷新',
    navTitle: '导航测量',
    navHint: '页面首次加载时的浏览器测量值',
    dns: 'DNS',
    tcp: 'TCP',
    ttfb: 'TTFB',
    download: '下载',
    domInteractive: 'DOM 可交互',
    domComplete: 'DOM 完成',
    loadEvent: 'Load 事件',
    summaryTitle: '按标签汇总',
    summaryHint: '每个标签的 P50/P95/最大值',
    colLabel: '标签',
    colCount: '次数',
    colP50: 'P50 (ms)',
    colP95: 'P95 (ms)',
    colMax: '最大 (ms)',
    colMin: '最小 (ms)',
    colAvg: '平均 (ms)',
    timelineTitle: '测量时间线（最近 100 条）',
    colTime: '时间',
    colDuration: '耗时 (ms)',
    colMeta: '元数据',
    errorTitle: '错误日志（最近 50 条）',
    colSource: '来源',
    colMessage: '消息',
    colComponent: '组件',
    noData: '暂无数据。运行检测后会自动记录。',
    noErrors: '无错误。',
    cleared: '已清空',
  },
  en: {
    title: 'Frontend Performance Metrics',
    subtitle: 'Browser-side measurements, last 100 entries kept in memory',
    permissionRequired: 'Administrator permission required',
    noPermission: 'You do not have permission to view this page.',
    refresh: 'Refresh',
    clear: 'Clear',
    autoRefresh: 'Auto refresh',
    navTitle: 'Navigation Timing',
    navHint: 'Browser timing values from initial page load',
    dns: 'DNS',
    tcp: 'TCP',
    ttfb: 'TTFB',
    download: 'Download',
    domInteractive: 'DOM Interactive',
    domComplete: 'DOM Complete',
    loadEvent: 'Load Event',
    summaryTitle: 'Summary by Label',
    summaryHint: 'P50 / P95 / max per label',
    colLabel: 'Label',
    colCount: 'Count',
    colP50: 'P50 (ms)',
    colP95: 'P95 (ms)',
    colMax: 'Max (ms)',
    colMin: 'Min (ms)',
    colAvg: 'Avg (ms)',
    timelineTitle: 'Measurement Timeline (last 100)',
    colTime: 'Time',
    colDuration: 'Duration (ms)',
    colMeta: 'Meta',
    errorTitle: 'Error Log (last 50)',
    colSource: 'Source',
    colMessage: 'Message',
    colComponent: 'Component',
    noData: 'No data yet. Run detections and they will be recorded here.',
    noErrors: 'No errors.',
    cleared: 'Cleared',
  },
}

function getLang(): Lang {
  const saved = localStorage.getItem('strawberry_locale') || ''
  if (saved.startsWith('zh')) return 'zh'
  if (saved.startsWith('en')) return 'en'
  if (saved.startsWith('ja')) return 'ja'
  return 'ja'
}
const t = computed(() => STRINGS[getLang()])

// ---- data ----
const navTiming = ref<Record<string, number> | null>(null)
const summaryRows = ref(perf.getSummary())
const entries = ref([...perf.getMetrics()].reverse())   // 最新が先頭
const errorRows = ref<readonly CapturedError[]>([...getErrorLog()].reverse())
const autoRefresh = ref(true)
let refreshTimer: ReturnType<typeof setInterval> | null = null

function refresh() {
  summaryRows.value = perf.getSummary()
  entries.value = [...perf.getMetrics()].reverse()
  errorRows.value = [...getErrorLog()].reverse()
}

function clearAll() {
  perf.clearMetrics()
  clearErrorLog()
  refresh()
  ElMessage.success(t.value.cleared)
}

function formatTime(ts: number): string {
  return new Date(ts).toLocaleTimeString()
}

function formatMs(ms: number): string {
  return ms.toFixed(1)
}

function metaPreview(meta?: Record<string, unknown>): string {
  if (!meta) return ''
  try {
    return JSON.stringify(meta).slice(0, 60)
  } catch {
    return ''
  }
}

function sourceColor(source: CapturedError['source']): 'danger' | 'warning' | 'info' {
  if (source === 'vue') return 'danger'
  if (source === 'promise' || source === 'window') return 'warning'
  return 'info'
}

onMounted(() => {
  if (!isAdmin.value) {
    ElMessage.warning(t.value.permissionRequired)
    router.push('/detect')
    return
  }
  navTiming.value = perf.captureNavigationTiming()
  refresh()
  refreshTimer = setInterval(() => {
    if (autoRefresh.value) refresh()
  }, 2000)
})

onUnmounted(() => {
  if (refreshTimer) clearInterval(refreshTimer)
})
</script>

<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">{{ t.title }}</h2>
        <p class="page-subtitle">{{ t.subtitle }}</p>
      </div>
      <div class="page-actions" v-if="isAdmin">
        <el-switch v-model="autoRefresh" :active-text="t.autoRefresh" />
        <el-button @click="refresh">{{ t.refresh }}</el-button>
        <el-button type="danger" plain @click="clearAll">{{ t.clear }}</el-button>
      </div>
    </div>

    <div v-if="!isAdmin" class="card">
      <p>{{ t.noPermission }}</p>
    </div>

    <template v-else>
      <!-- Navigation timing -->
      <div class="card">
        <h3>{{ t.navTitle }}</h3>
        <p class="card-hint">{{ t.navHint }}</p>
        <div v-if="navTiming" class="stat-grid">
          <div class="stat-cell">
            <div class="stat-label">{{ t.dns }}</div>
            <div class="stat-value tabular">{{ formatMs(navTiming.dnsMs) }} ms</div>
          </div>
          <div class="stat-cell">
            <div class="stat-label">{{ t.tcp }}</div>
            <div class="stat-value tabular">{{ formatMs(navTiming.tcpMs) }} ms</div>
          </div>
          <div class="stat-cell">
            <div class="stat-label">{{ t.ttfb }}</div>
            <div class="stat-value tabular">{{ formatMs(navTiming.ttfbMs) }} ms</div>
          </div>
          <div class="stat-cell">
            <div class="stat-label">{{ t.download }}</div>
            <div class="stat-value tabular">{{ formatMs(navTiming.downloadMs) }} ms</div>
          </div>
          <div class="stat-cell">
            <div class="stat-label">{{ t.domInteractive }}</div>
            <div class="stat-value tabular">{{ formatMs(navTiming.domInteractiveMs) }} ms</div>
          </div>
          <div class="stat-cell">
            <div class="stat-label">{{ t.domComplete }}</div>
            <div class="stat-value tabular">{{ formatMs(navTiming.domCompleteMs) }} ms</div>
          </div>
          <div class="stat-cell">
            <div class="stat-label">{{ t.loadEvent }}</div>
            <div class="stat-value tabular">{{ formatMs(navTiming.loadEventMs) }} ms</div>
          </div>
        </div>
        <p v-else class="empty">{{ t.noData }}</p>
      </div>

      <!-- Summary table -->
      <div class="card">
        <h3>{{ t.summaryTitle }}</h3>
        <p class="card-hint">{{ t.summaryHint }}</p>
        <el-table :data="summaryRows" stripe size="small" v-if="summaryRows.length">
          <el-table-column prop="label" :label="t.colLabel" min-width="200" />
          <el-table-column prop="count" :label="t.colCount" width="80" align="right" />
          <el-table-column :label="t.colP50" width="100" align="right">
            <template #default="{ row }">{{ formatMs(row.p50) }}</template>
          </el-table-column>
          <el-table-column :label="t.colP95" width="100" align="right">
            <template #default="{ row }">{{ formatMs(row.p95) }}</template>
          </el-table-column>
          <el-table-column :label="t.colMax" width="100" align="right">
            <template #default="{ row }">{{ formatMs(row.max) }}</template>
          </el-table-column>
          <el-table-column :label="t.colMin" width="100" align="right">
            <template #default="{ row }">{{ formatMs(row.min) }}</template>
          </el-table-column>
          <el-table-column :label="t.colAvg" width="100" align="right">
            <template #default="{ row }">{{ formatMs(row.avg) }}</template>
          </el-table-column>
        </el-table>
        <p v-else class="empty">{{ t.noData }}</p>
      </div>

      <!-- Timeline -->
      <div class="card">
        <h3>{{ t.timelineTitle }}</h3>
        <el-table :data="entries" stripe size="small" max-height="400" v-if="entries.length">
          <el-table-column :label="t.colTime" width="120">
            <template #default="{ row }">{{ formatTime(row.ts) }}</template>
          </el-table-column>
          <el-table-column prop="label" :label="t.colLabel" min-width="200" />
          <el-table-column :label="t.colDuration" width="120" align="right">
            <template #default="{ row }">
              <span :class="{ 'long-op': row.durationMs > 1000 }">
                {{ formatMs(row.durationMs) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column :label="t.colMeta" min-width="200">
            <template #default="{ row }">
              <code class="meta-preview">{{ metaPreview(row.meta) }}</code>
            </template>
          </el-table-column>
        </el-table>
        <p v-else class="empty">{{ t.noData }}</p>
      </div>

      <!-- Errors -->
      <div class="card">
        <h3>{{ t.errorTitle }}</h3>
        <el-table :data="errorRows" stripe size="small" max-height="300" v-if="errorRows.length">
          <el-table-column :label="t.colTime" width="120">
            <template #default="{ row }">{{ formatTime(row.ts) }}</template>
          </el-table-column>
          <el-table-column :label="t.colSource" width="100">
            <template #default="{ row }">
              <el-tag :type="sourceColor(row.source)" size="small">{{ row.source }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="componentName" :label="t.colComponent" width="160" />
          <el-table-column prop="message" :label="t.colMessage" min-width="280" show-overflow-tooltip />
        </el-table>
        <p v-else class="empty">{{ t.noErrors }}</p>
      </div>
    </template>
  </div>
</template>

<style scoped>
.page {
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.page-title {
  font-size: 22px;
  font-weight: 700;
  margin: 0 0 4px;
  color: var(--text-primary);
}

.page-subtitle {
  font-size: 13px;
  color: var(--text-tertiary);
  margin: 0;
}

.page-actions {
  display: flex;
  gap: 8px;
  align-items: center;
  flex-wrap: wrap;
}

.card {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 18px 20px;
  margin-bottom: 16px;
  box-shadow: var(--shadow-sm);
}

.card h3 {
  margin: 0 0 4px;
  font-size: 16px;
  color: var(--text-primary);
}

.card-hint {
  font-size: 12px;
  color: var(--text-tertiary);
  margin: 0 0 14px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
  gap: 12px;
}
.stat-cell {
  padding: 10px 12px;
  background: var(--bg-primary, #fafafa);
  border-radius: 6px;
  border: 1px solid var(--border);
}
.stat-label {
  font-size: 11px;
  color: var(--text-tertiary);
  margin-bottom: 4px;
}
.stat-value {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}
.tabular {
  font-variant-numeric: tabular-nums;
}

.empty {
  color: var(--text-tertiary);
  font-size: 13px;
  text-align: center;
  padding: 20px 0;
  margin: 0;
}

.meta-preview {
  font-family: 'SFMono-Regular', 'Consolas', monospace;
  font-size: 11px;
  color: var(--text-secondary);
}

.long-op {
  color: #f56c6c;
  font-weight: 600;
}

@media (max-width: 768px) {
  .page-header {
    flex-direction: column;
    align-items: stretch;
  }
  .page-actions {
    justify-content: flex-end;
  }
}
</style>
