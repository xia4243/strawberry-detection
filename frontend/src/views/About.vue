<script setup lang="ts">
import { useI18n } from 'vue-i18n'

const { t } = useI18n()
</script>

<template>
  <div class="page about">
    <div class="card">
      <h2>🍓 {{ t('about.title') }}</h2>
      <p class="lead">
        {{ t('about.lead') }}
      </p>

      <h3>{{ t('about.techStack') }}</h3>
      <ul>
        <li><strong>Frontend</strong>: {{ t('about.techFrontend') }}</li>
        <li><strong>Backend</strong>: {{ t('about.techBackend') }}</li>
        <li><strong>AI Service</strong>: {{ t('about.techAi') }}</li>
        <li><strong>Infra</strong>: {{ t('about.techInfra') }}</li>
      </ul>

      <h3>{{ t('about.architecture') }}</h3>
      <pre class="arch">
┌──────────────┐    ┌──────────────┐    ┌──────────────┐
│  Vue Frontend│───▶│ Spring Boot  │───▶│ FastAPI + AI │
│ (port 5173)  │    │ (port 8080)  │    │ (port 8000)  │
└──────────────┘    └──────┬───────┘    └──────────────┘
                           ↓
                    ┌──────────────┐
                    │  MySQL / H2  │
                    └──────────────┘
      </pre>

      <h3>{{ t('about.features') }}</h3>
      <ul>
        <li>{{ t('about.feature1') }}</li>
        <li>{{ t('about.feature2') }}</li>
        <li>{{ t('about.feature3') }}</li>
        <li>{{ t('about.feature4') }}</li>
        <li>{{ t('about.feature5') }}</li>
      </ul>

      <h3>{{ t('about.modelTitle') }}</h3>
      <ul>
        <li>{{ t('about.modelBase') }}</li>
        <li>{{ t('about.modelDataset') }}</li>
        <li>{{ t('about.modelCustom') }}
          <ul>
            <li>{{ t('about.modelCa') }}</li>
            <li>{{ t('about.modelCdfa') }}</li>
            <li>{{ t('about.modelLoss') }}</li>
          </ul>
        </li>
        <li>{{ t('about.modelResult') }}</li>
      </ul>

      <h3>{{ t('about.applicationsTitle') }}</h3>
      <p>
        {{ t('about.applicationsLead') }}
      </p>
      <ul>
        <li>{{ t('about.app1') }}</li>
        <li>{{ t('about.app2') }}</li>
        <li>{{ t('about.app3') }}</li>
        <li>{{ t('about.app4') }}</li>
      </ul>

      <h3>{{ t('about.licenseTitle') }}</h3>
      <p>{{ t('about.licenseBody') }}</p>
    </div>
  </div>
</template>

<style scoped>
.about h2 {
  margin-top: 0;
  font-size: 24px;
}
.lead {
  font-size: 15px;
  color: var(--text-primary);
  line-height: 1.7;
}
.about h3 {
  margin: 24px 0 8px 0;
  font-size: 15px;
  color: var(--accent);
}
.about ul {
  line-height: 1.8;
}
.arch {
  background: #f3f4f6;
  padding: 16px;
  border-radius: 6px;
  font-size: 12px;
  overflow-x: auto;
}
</style>
