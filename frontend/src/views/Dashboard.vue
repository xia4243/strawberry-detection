<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { api, type DetectionResponse } from '@/api'

const { t } = useI18n()

const records = ref<DetectionResponse[]>([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await api.listRecords(0, 200)
    records.value = data.content
  } finally {
    loading.value = false
  }
}

const totalImages = computed(() => records.value.length)
const totalDetections = computed(() =>
  records.value.reduce((sum, r) => sum + (r.total || 0), 0)
)
const classDistribution = computed(() => {
  const dist: Record<string, number> = {}
  for (const r of records.value) {
    for (const [cls, count] of Object.entries(r.summary || {})) {
      dist[cls] = (dist[cls] || 0) + count
    }
  }
  return Object.entries(dist).sort((a, b) => b[1] - a[1])
})

const recentActivity = computed(() => {
  // 按日聚合最近 7 天
  const map: Record<string, number> = {}
  const now = new Date()
  for (let i = 6; i >= 0; i--) {
    const d = new Date(now)
    d.setDate(d.getDate() - i)
    map[d.toISOString().slice(0, 10)] = 0
  }
  for (const r of records.value) {
    const k = r.createdAt.slice(0, 10)
    if (k in map) {
      map[k] += r.total || 0
    }
  }
  return Object.entries(map)
})

const classColors: Record<string, string> = {
  MS: '#10b981',
  FDS: '#dc2626',
  FS: '#3b82f6',
  TS: '#f59e0b',
}

onMounted(load)
</script>

<template>
  <div class="page" v-loading="loading">
    <h2>{{ t('dashboard.title') }}</h2>

    <!-- 数字卡 -->
    <div class="stats">
      <div class="card stat">
        <div class="stat-label">{{ t('dashboard.statImages') }}</div>
        <div class="stat-value">{{ totalImages }}</div>
      </div>
      <div class="card stat">
        <div class="stat-label">{{ t('dashboard.statDetections') }}</div>
        <div class="stat-value">{{ totalDetections }}</div>
      </div>
      <div class="card stat">
        <div class="stat-label">{{ t('dashboard.statAvgPerImage') }}</div>
        <div class="stat-value">
          {{ totalImages ? (totalDetections / totalImages).toFixed(1) : '0' }}
        </div>
      </div>
      <div class="card stat">
        <div class="stat-label">{{ t('dashboard.statClasses') }}</div>
        <div class="stat-value">{{ classDistribution.length }}</div>
      </div>
    </div>

    <!-- 分布 -->
    <div class="card">
      <h3>{{ t('dashboard.classDistTitle') }}</h3>
      <div v-if="classDistribution.length === 0" class="empty">{{ t('dashboard.noData') }}</div>
      <div v-else class="dist-bars">
        <div v-for="([cls, count]) in classDistribution" :key="cls" class="dist-row">
          <div class="dist-label">
            <span class="dot" :style="{ background: classColors[cls] || '#6b7280' }" />
            <strong>{{ cls }}</strong>
          </div>
          <div class="dist-bar">
            <div
              class="dist-fill"
              :style="{
                width: ((count / totalDetections) * 100) + '%',
                background: classColors[cls] || '#6b7280',
              }"
            />
          </div>
          <div class="dist-count">{{ count }}</div>
        </div>
      </div>
    </div>

    <!-- 7日活动 -->
    <div class="card">
      <h3>{{ t('dashboard.activityTitle') }}</h3>
      <div class="activity">
        <div v-for="([date, count]) in recentActivity" :key="date" class="activity-item">
          <div class="activity-bar-wrap">
            <div
              class="activity-bar"
              :style="{
                height: Math.max(4, count * 4) + 'px',
              }"
            />
          </div>
          <div class="activity-date">{{ date.slice(5) }}</div>
          <div class="activity-count">{{ count }}</div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 16px;
  margin: 16px 0;
}
.stat {
  text-align: center;
}
.stat-label {
  color: var(--text-secondary);
  font-size: 13px;
  margin-bottom: 6px;
}
.stat-value {
  font-size: 32px;
  font-weight: 700;
  color: var(--accent);
}
h3 {
  margin: 0 0 12px 0;
  font-size: 15px;
}
.dist-bars {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.dist-row {
  display: grid;
  grid-template-columns: 100px 1fr 60px;
  align-items: center;
  gap: 12px;
}
.dist-label {
  display: flex;
  align-items: center;
  gap: 6px;
}
.dot {
  width: 12px;
  height: 12px;
  border-radius: 3px;
}
.dist-bar {
  background: #f3f4f6;
  border-radius: 4px;
  height: 16px;
  overflow: hidden;
}
.dist-fill {
  height: 100%;
  transition: width 0.3s;
}
.dist-count {
  font-variant-numeric: tabular-nums;
  text-align: right;
  font-weight: 500;
}
.activity {
  display: flex;
  gap: 8px;
  align-items: flex-end;
  height: 120px;
}
.activity-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-end;
  gap: 4px;
}
.activity-bar-wrap {
  height: 80px;
  display: flex;
  align-items: flex-end;
  width: 100%;
}
.activity-bar {
  width: 100%;
  background: var(--accent);
  border-radius: 4px 4px 0 0;
  min-height: 4px;
}
.activity-date {
  font-size: 11px;
  color: var(--text-secondary);
}
.activity-count {
  font-size: 12px;
  font-weight: 500;
}
.empty {
  color: var(--text-secondary);
  text-align: center;
  padding: 24px;
}
</style>
