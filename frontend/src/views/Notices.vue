<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'

const { t, tm, rt } = useI18n()

// 系统お知らせ（静态，i18n 化；items 在 messages 中维护，5 条新闻）
const notices = computed(() => {
  const items = tm('notices.items') as Record<string, { date: string; title: string; body: string }>
  return Object.values(items).map((n) => ({
    date: rt(n.date),
    title: rt(n.title),
    body: rt(n.body),
  }))
})

onMounted(() => {
  // マークすべてとして既読
  localStorage.setItem('strawberry_notice_read', new Date().toISOString())
})
</script>

<template>
  <div class="page">
    <h2>📢 {{ t('notices.title') }}</h2>
    <p class="subtitle">{{ t('notices.subtitle') }}</p>

    <div class="card" v-for="(n, i) in notices" :key="i">
      <div class="notice-header">
        <span class="notice-date">{{ n.date }}</span>
        <h3 class="notice-title">{{ n.title }}</h3>
      </div>
      <p class="notice-body">{{ n.body }}</p>
    </div>
  </div>
</template>

<style scoped>
.notice-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}
.notice-date {
  background: var(--primary-light);
  color: var(--primary-dark);
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 4px;
  font-variant-numeric: tabular-nums;
}
.notice-title {
  margin: 0;
  font-size: 14px;
}
.notice-body {
  color: var(--text-secondary);
  font-size: 13px;
  margin: 0;
  line-height: 1.7;
}
</style>
