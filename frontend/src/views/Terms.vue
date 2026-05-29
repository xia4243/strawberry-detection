<script setup lang="ts">
import { useI18n } from 'vue-i18n'

const { t } = useI18n()
</script>

<template>
  <div class="page legal">
    <div class="card">
      <h2>{{ t('terms.title') }}</h2>
      <p class="subtitle">{{ t('terms.lastUpdated') }}</p>

      <h3>{{ t('terms.section1Title') }}</h3>
      <p>
        {{ t('terms.section1Body') }}
      </p>

      <h3>{{ t('terms.section2Title') }}</h3>
      <p>
        {{ t('terms.section2Body') }}
      </p>

      <h3>{{ t('terms.section3Title') }}</h3>
      <p>{{ t('terms.section3Body') }}</p>
      <ul>
        <li>{{ t('terms.section3Item1') }}</li>
        <li>{{ t('terms.section3Item2') }}</li>
        <li>{{ t('terms.section3Item3') }}</li>
        <li>{{ t('terms.section3Item4') }}</li>
        <li>{{ t('terms.section3Item5') }}</li>
        <li>{{ t('terms.section3Item6') }}</li>
        <li>{{ t('terms.section3Item7') }}</li>
        <li>{{ t('terms.section3Item8') }}</li>
      </ul>

      <h3>{{ t('terms.section4Title') }}</h3>
      <p>
        {{ t('terms.section4Body') }}
      </p>

      <h3>{{ t('terms.section5Title') }}</h3>
      <p>
        {{ t('terms.section5Body1') }}
      </p>
      <p>
        {{ t('terms.section5Body2') }}
      </p>

      <h3>{{ t('terms.section6Title') }}</h3>
      <p>
        {{ t('terms.section6Body1') }}
      </p>
      <p>
        {{ t('terms.section6Body2') }}
      </p>

      <h3>{{ t('terms.section7Title') }}</h3>
      <p>
        {{ t('terms.section7Body') }}
      </p>

      <h3>{{ t('terms.section8Title') }}</h3>
      <p>
        {{ t('terms.section8Body') }}
      </p>

      <p style="margin-top: 32px; text-align: right; color: var(--text-tertiary)">
        {{ t('terms.endNote') }}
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
