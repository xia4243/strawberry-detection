<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

const faqs = computed(() => [
  { q: t('faq.q1'), a: t('faq.a1') },
  { q: t('faq.q2'), a: t('faq.a2') },
  { q: t('faq.q3'), a: t('faq.a3') },
  { q: t('faq.q4'), a: t('faq.a4') },
  { q: t('faq.q5'), a: t('faq.a5') },
  { q: t('faq.q6'), a: t('faq.a6') },
  { q: t('faq.q7'), a: t('faq.a7') },
  { q: t('faq.q8'), a: t('faq.a8') },
])
</script>

<template>
  <div class="page">
    <h2>{{ t('faq.title') }}</h2>
    <p class="subtitle">{{ t('faq.subtitle') }}</p>

    <div class="card">
      <el-collapse>
        <el-collapse-item
          v-for="(faq, i) in faqs"
          :key="i"
          :title="`Q${i + 1}. ${faq.q}`"
          :name="i"
        >
          <div class="answer">{{ faq.a }}</div>
        </el-collapse-item>
      </el-collapse>
    </div>

    <div class="card contact">
      <h3>{{ t('faq.contactTitle') }}</h3>
      <p>
        {{ t('faq.contactBody') }}
      </p>
      <p>
        📩 <a href="mailto:support@example.com">support@example.com</a><br>
        🕒 {{ t('faq.contactHours') }}
      </p>
      <p style="font-size: 12px; color: var(--text-tertiary)">
        <router-link to="/terms">{{ t('faq.linkTerms') }}</router-link> ·
        <router-link to="/privacy">{{ t('faq.linkPrivacy') }}</router-link>
      </p>
    </div>
  </div>
</template>

<style scoped>
.answer {
  color: var(--text-secondary);
  line-height: 1.7;
  padding: 4px 0;
}
.contact h3 {
  margin-top: 0;
}
.contact p {
  margin: 8px 0;
}
</style>
