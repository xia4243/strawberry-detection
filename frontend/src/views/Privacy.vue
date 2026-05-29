<script setup lang="ts">
import { useI18n } from 'vue-i18n'

const { t } = useI18n()
</script>

<template>
  <div class="page legal">
    <div class="card">
      <h2>{{ t('privacy.title') }}</h2>
      <p class="subtitle">{{ t('privacy.lastUpdated') }}</p>

      <h3>{{ t('privacy.section1Title') }}</h3>
      <p>
        {{ t('privacy.section1Body') }}
      </p>
      <ul>
        <li>{{ t('privacy.section1Item1') }}</li>
        <li>{{ t('privacy.section1Item2') }}</li>
        <li>{{ t('privacy.section1Item3') }}</li>
        <li>{{ t('privacy.section1Item4') }}</li>
      </ul>

      <h3>{{ t('privacy.section2Title') }}</h3>
      <p>{{ t('privacy.section2Body') }}</p>
      <ul>
        <li>{{ t('privacy.section2Item1') }}</li>
        <li>{{ t('privacy.section2Item2') }}</li>
        <li>{{ t('privacy.section2Item3') }}</li>
        <li>{{ t('privacy.section2Item4') }}</li>
        <li>{{ t('privacy.section2Item5') }}</li>
      </ul>

      <h3>{{ t('privacy.section3Title') }}</h3>
      <p>
        {{ t('privacy.section3Body') }}
      </p>
      <ul>
        <li>{{ t('privacy.section3Item1') }}</li>
        <li>{{ t('privacy.section3Item2') }}</li>
        <li>{{ t('privacy.section3Item3') }}</li>
      </ul>

      <h3>{{ t('privacy.section4Title') }}</h3>
      <p>
        {{ t('privacy.section4Body1') }}
      </p>
      <p>
        {{ t('privacy.section4Body2') }}
      </p>

      <h3>{{ t('privacy.section5Title') }}</h3>
      <p>
        {{ t('privacy.section5Body') }}
      </p>

      <h3>{{ t('privacy.section6Title') }}</h3>
      <p>
        {{ t('privacy.section6Body') }}
      </p>

      <h3>{{ t('privacy.section7Title') }}</h3>
      <p>
        {{ t('privacy.section7Body') }}<br>
        📩 <a href="mailto:privacy@example.com">privacy@example.com</a>
      </p>

      <h3>{{ t('privacy.section8Title') }}</h3>
      <p>
        {{ t('privacy.section8Body') }}
      </p>

      <p style="margin-top: 32px; text-align: right; color: var(--text-tertiary)">
        {{ t('privacy.endNote') }}
      </p>
    </div>
  </div>
</template>

<style scoped>
.legal h2 { font-size: 22px; }
.legal h3 {
  font-size: 15px;
  margin-top: 24px;
  padding-bottom: 6px;
  border-bottom: 1px solid var(--border);
}
.legal p, .legal ul {
  color: var(--text-secondary);
  line-height: 1.8;
  font-size: 14px;
}
.legal ul li {
  margin: 4px 0;
}
</style>
