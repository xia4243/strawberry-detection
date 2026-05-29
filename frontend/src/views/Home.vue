<script setup lang="ts">
import { computed, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import {
  Camera,
  Cpu,
  Monitor,
  Check,
  Right,
  Upload,
  Aim,
  Document,
  Download,
  Promotion,
  Message,
  ArrowRight,
  Star,
  TrendCharts,
  CircleCheckFilled,
} from '@element-plus/icons-vue'
import { api } from '@/api'

const router = useRouter()
const { t } = useI18n()

/**
 * 静的フォールバック値（/api/v1/admin/stats が無いか失敗時）
 * これらは authoritative_metrics の数値、実験結果から）
 */
const stats = ref({
  classes: 4,
  mAP: '0.78',
  patterns: '90+',
  languages: 3,
})

// バックエンドに stats があれば取りに行く（fallback 必須）
onMounted(async () => {
  try {
    const h = await api.health()
    // health の戻り型は限定的なので、追加情報があれば反映する想定（無くても問題なし）
    void h
  } catch {
    // 静的値のままで OK
  }
})

function goDetect() {
  router.push('/detect')
}
function goDemo() {
  router.push('/share/99')
}
function goRegister() {
  router.push('/register')
}
function goFaq() {
  router.push('/faq')
}
function goAbout() {
  router.push('/about')
}
function openContactMail() {
  window.location.href = 'mailto:contact@strawberry-detect.example.jp?subject=お問い合わせ'
}

/**
 * 4 段階クラスの定義（Dashboard.vue と同じ色基調）
 * 既存パレットに合わせる：FS 青 / TS 橙 / MS 緑 / FDS 赤
 */
const classes = computed(() => [
  {
    code: 'MS',
    name: t('home.classMsName'),
    color: '#10b981',
    desc: t('home.classMsDesc'),
  },
  {
    code: 'FDS',
    name: t('home.classFdsName'),
    color: '#dc2626',
    desc: t('home.classFdsDesc'),
  },
  {
    code: 'FS',
    name: t('home.classFsName'),
    color: '#3b82f6',
    desc: t('home.classFsDesc'),
  },
  {
    code: 'TS',
    name: t('home.classTsName'),
    color: '#f59e0b',
    desc: t('home.classTsDesc'),
  },
])

const features = computed(() => [
  {
    icon: 'TrendCharts',
    title: t('home.feature1Title'),
    badge: t('home.feature1Badge'),
    desc: t('home.feature1Desc'),
  },
  {
    icon: 'Cpu',
    title: t('home.feature2Title'),
    badge: t('home.feature2Badge'),
    desc: t('home.feature2Desc'),
  },
  {
    icon: 'Monitor',
    title: t('home.feature3Title'),
    badge: t('home.feature3Badge'),
    desc: t('home.feature3Desc'),
  },
])

const usecases = computed(() => [
  {
    emoji: '🌱',
    title: t('home.usecase1Title'),
    subtitle: t('home.usecase1Subtitle'),
    desc: t('home.usecase1Desc'),
    link: '/detect',
  },
  {
    emoji: '🏭',
    title: t('home.usecase2Title'),
    subtitle: t('home.usecase2Subtitle'),
    desc: t('home.usecase2Desc'),
    link: '/batch',
  },
  {
    emoji: '🛒',
    title: t('home.usecase3Title'),
    subtitle: t('home.usecase3Subtitle'),
    desc: t('home.usecase3Desc'),
    link: '/dashboard',
  },
])

const steps = computed(() => [
  { num: 1, icon: 'Upload', title: t('home.step1Title'), desc: t('home.step1Desc') },
  { num: 2, icon: 'Aim', title: t('home.step2Title'), desc: t('home.step2Desc') },
  { num: 3, icon: 'Document', title: t('home.step3Title'), desc: t('home.step3Desc') },
  { num: 4, icon: 'Download', title: t('home.step4Title'), desc: t('home.step4Desc') },
])

const plans = computed(() => [
  {
    name: t('home.planFreeName'),
    price: t('home.planFreePrice'),
    unit: t('home.planFreeUnit'),
    desc: t('home.planFreeDesc'),
    features: [
      t('home.planFreeFeature1'),
      t('home.planFreeFeature2'),
      t('home.planFreeFeature3'),
      t('home.planFreeFeature4'),
      t('home.planFreeFeature5'),
    ],
    cta: t('home.planFreeCta'),
    action: goRegister,
    type: 'default',
    popular: false,
  },
  {
    name: t('home.planStandardName'),
    price: t('home.planStandardPrice'),
    unit: t('home.planStandardUnit'),
    desc: t('home.planStandardDesc'),
    features: [
      t('home.planStandardFeature1'),
      t('home.planStandardFeature2'),
      t('home.planStandardFeature3'),
      t('home.planStandardFeature4'),
      t('home.planStandardFeature5'),
      t('home.planStandardFeature6'),
    ],
    cta: t('home.planStandardCta'),
    action: goRegister,
    type: 'primary',
    popular: true,
  },
  {
    name: t('home.planEnterpriseName'),
    price: t('home.planEnterprisePrice'),
    unit: t('home.planEnterpriseUnit'),
    desc: t('home.planEnterpriseDesc'),
    features: [
      t('home.planEnterpriseFeature1'),
      t('home.planEnterpriseFeature2'),
      t('home.planEnterpriseFeature3'),
      t('home.planEnterpriseFeature4'),
      t('home.planEnterpriseFeature5'),
      t('home.planEnterpriseFeature6'),
    ],
    cta: t('home.planEnterpriseCta'),
    action: () => { window.location.href = 'mailto:sales@strawberry-detect.example.jp?subject=Enterprise%20お問い合わせ' },
    type: 'default',
    popular: false,
  },
])

const trustItems = computed(() => [
  t('home.trustItem1'),
  t('home.trustItem2'),
  t('home.trustItem3'),
  t('home.trustItem4'),
  t('home.trustItem5'),
  t('home.trustItem6'),
])
</script>

<template>
  <div class="home">
    <!-- ========== Hero ========== -->
    <section class="hero">
      <div class="hero-inner">
        <div class="hero-left">
          <div class="hero-tag">
            <el-icon><Star /></el-icon>
            <span>{{ t('home.heroTag') }}</span>
          </div>
          <h1 class="hero-title">
            {{ t('home.heroTitleLine1') }}<br />
            <span class="accent">{{ t('home.heroTitleLine2') }}</span>
          </h1>
          <p class="hero-subtitle">
            {{ t('home.heroSubtitle') }}
          </p>
          <div class="hero-cta">
            <el-button type="primary" size="large" @click="goDetect">
              <el-icon><Camera /></el-icon>
              <span>&nbsp;{{ t('home.heroCtaTry') }}</span>
            </el-button>
            <el-button size="large" @click="goDemo">
              <el-icon><Promotion /></el-icon>
              <span>&nbsp;{{ t('home.heroCtaDemo') }}</span>
            </el-button>
          </div>
          <div class="trust-band">
            <span v-for="item in trustItems" :key="item" class="trust-chip">
              <el-icon><CircleCheckFilled /></el-icon>
              {{ item }}
            </span>
          </div>
        </div>

        <!-- 右側：草莓検出ビジュアル mockup（純 SVG） -->
        <div class="hero-right">
          <div class="mockup-frame">
            <div class="mockup-bar">
              <span class="dot dot-r"></span>
              <span class="dot dot-y"></span>
              <span class="dot dot-g"></span>
              <span class="mockup-url">{{ t('home.mockupUrl') }}</span>
            </div>
            <svg class="mockup-svg" viewBox="0 0 480 320" xmlns="http://www.w3.org/2000/svg">
              <!-- 背景圃場グラデーション -->
              <defs>
                <linearGradient id="bg" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stop-color="#e8f5e9" />
                  <stop offset="100%" stop-color="#c8e6c9" />
                </linearGradient>
                <radialGradient id="straw1" cx="0.5" cy="0.4" r="0.6">
                  <stop offset="0%" stop-color="#ff6b6b" />
                  <stop offset="100%" stop-color="#c62828" />
                </radialGradient>
                <radialGradient id="straw2" cx="0.5" cy="0.4" r="0.6">
                  <stop offset="0%" stop-color="#ffb74d" />
                  <stop offset="100%" stop-color="#f57c00" />
                </radialGradient>
                <radialGradient id="straw3" cx="0.5" cy="0.4" r="0.6">
                  <stop offset="0%" stop-color="#81c784" />
                  <stop offset="100%" stop-color="#2e7d32" />
                </radialGradient>
              </defs>
              <rect width="480" height="320" fill="url(#bg)" />

              <!-- 葉 -->
              <ellipse cx="80" cy="280" rx="60" ry="14" fill="#388e3c" opacity="0.4" />
              <ellipse cx="260" cy="290" rx="80" ry="16" fill="#388e3c" opacity="0.4" />
              <ellipse cx="400" cy="285" rx="50" ry="12" fill="#388e3c" opacity="0.4" />

              <!-- 草莓 1 (FDS = 完全成熟・赤) -->
              <ellipse cx="120" cy="160" rx="48" ry="58" fill="url(#straw1)" />
              <polygon points="120,100 100,90 108,108 118,98 128,108 140,90" fill="#43a047" />
              <!-- 種 -->
              <circle cx="105" cy="160" r="2" fill="#ffeb3b" />
              <circle cx="125" cy="150" r="2" fill="#ffeb3b" />
              <circle cx="140" cy="170" r="2" fill="#ffeb3b" />
              <circle cx="115" cy="185" r="2" fill="#ffeb3b" />
              <circle cx="130" cy="200" r="2" fill="#ffeb3b" />

              <!-- 草莓 2 (TS = 転色・橙) -->
              <ellipse cx="260" cy="180" rx="42" ry="50" fill="url(#straw2)" />
              <polygon points="260,128 244,118 252,134 260,124 270,134 280,118" fill="#43a047" />
              <circle cx="248" cy="180" r="1.8" fill="#fff59d" />
              <circle cx="270" cy="170" r="1.8" fill="#fff59d" />
              <circle cx="265" cy="195" r="1.8" fill="#fff59d" />

              <!-- 草莓 3 (MS = 成熟・緑寄り) -->
              <ellipse cx="380" cy="170" rx="38" ry="46" fill="url(#straw3)" />
              <polygon points="380,124 366,116 374,130 380,120 388,130 398,116" fill="#43a047" />
              <circle cx="370" cy="170" r="1.6" fill="#f9fbe7" />
              <circle cx="388" cy="180" r="1.6" fill="#f9fbe7" />

              <!-- BBox: FDS -->
              <rect x="68" y="98" width="104" height="124" fill="none" stroke="#dc2626" stroke-width="2.5" />
              <rect x="68" y="80" width="104" height="18" fill="#dc2626" />
              <text x="76" y="94" fill="white" font-size="11" font-weight="700" font-family="monospace">FDS 0.94</text>

              <!-- BBox: TS -->
              <rect x="216" y="128" width="88" height="108" fill="none" stroke="#f59e0b" stroke-width="2.5" />
              <rect x="216" y="110" width="88" height="18" fill="#f59e0b" />
              <text x="224" y="124" fill="white" font-size="11" font-weight="700" font-family="monospace">TS 0.88</text>

              <!-- BBox: MS -->
              <rect x="340" y="120" width="80" height="100" fill="none" stroke="#10b981" stroke-width="2.5" />
              <rect x="340" y="102" width="80" height="18" fill="#10b981" />
              <text x="348" y="116" fill="white" font-size="11" font-weight="700" font-family="monospace">MS 0.91</text>

              <!-- 推論情報バー（下） -->
              <rect x="0" y="296" width="480" height="24" fill="#1A2027" opacity="0.85" />
              <text x="10" y="312" fill="#81c784" font-size="11" font-family="monospace">● inference: 86 ms</text>
              <text x="160" y="312" fill="#90caf9" font-size="11" font-family="monospace">conf=0.25</text>
              <text x="240" y="312" fill="#90caf9" font-size="11" font-family="monospace">iou=0.45</text>
              <text x="320" y="312" fill="#ffcc80" font-size="11" font-family="monospace">3 detections</text>
            </svg>
          </div>
        </div>
      </div>
    </section>

    <!-- ========== 3 つの特長 ========== -->
    <section class="section">
      <div class="section-inner">
        <div class="section-head">
          <div class="eyebrow">{{ t('home.featuresEyebrow') }}</div>
          <h2 class="section-title">{{ t('home.featuresTitle') }}</h2>
          <p class="section-lead">{{ t('home.featuresLead') }}</p>
        </div>
        <div class="features">
          <div class="card feature" v-for="f in features" :key="f.title">
            <div class="feature-head">
              <el-icon class="feature-icon"><component :is="f.icon" /></el-icon>
              <span class="feature-badge">{{ f.badge }}</span>
            </div>
            <h3>{{ f.title }}</h3>
            <p>{{ f.desc }}</p>
          </div>
        </div>
      </div>
    </section>

    <!-- ========== ユースケース ========== -->
    <section class="section section-alt">
      <div class="section-inner">
        <div class="section-head">
          <div class="eyebrow">{{ t('home.usecasesEyebrow') }}</div>
          <h2 class="section-title">{{ t('home.usecasesTitle') }}</h2>
          <p class="section-lead">{{ t('home.usecasesLead') }}</p>
        </div>
        <div class="usecases">
          <div class="card usecase" v-for="u in usecases" :key="u.title">
            <div class="usecase-emoji">{{ u.emoji }}</div>
            <h3>{{ u.title }}</h3>
            <div class="usecase-sub">{{ u.subtitle }}</div>
            <p>{{ u.desc }}</p>
            <a class="usecase-link" @click="router.push(u.link)">
              {{ t('home.usecaseLinkMore') }} <el-icon><Right /></el-icon>
            </a>
          </div>
        </div>
      </div>
    </section>

    <!-- ========== 4 クラス ========== -->
    <section class="section">
      <div class="section-inner">
        <div class="section-head">
          <div class="eyebrow">{{ t('home.classesEyebrow') }}</div>
          <h2 class="section-title">{{ t('home.classesTitle') }}</h2>
          <p class="section-lead">
            {{ t('home.classesLead') }}
          </p>
        </div>
        <div class="classes">
          <div class="card class-card" v-for="c in classes" :key="c.code">
            <div class="class-badge" :style="{ background: c.color }">
              {{ c.code }}
            </div>
            <h3>{{ c.name }}</h3>
            <div class="class-code">{{ c.code }}</div>
            <p>{{ c.desc }}</p>
          </div>
        </div>
      </div>
    </section>

    <!-- ========== 4 ステップ ========== -->
    <section class="section section-alt">
      <div class="section-inner">
        <div class="section-head">
          <div class="eyebrow">{{ t('home.stepsEyebrow') }}</div>
          <h2 class="section-title">{{ t('home.stepsTitle') }}</h2>
          <p class="section-lead">{{ t('home.stepsLead') }}</p>
        </div>
        <div class="steps">
          <div class="step" v-for="(s, i) in steps" :key="s.num">
            <div class="step-circle">
              <el-icon><component :is="s.icon" /></el-icon>
            </div>
            <div class="step-num">STEP {{ s.num }}</div>
            <h3>{{ s.title }}</h3>
            <p>{{ s.desc }}</p>
            <div class="step-arrow" v-if="i < steps.length - 1">
              <el-icon><ArrowRight /></el-icon>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- ========== 数字で見る ========== -->
    <section class="section section-dark">
      <div class="section-inner">
        <div class="section-head">
          <div class="eyebrow eyebrow-light">{{ t('home.statsEyebrow') }}</div>
          <h2 class="section-title section-title-light">{{ t('home.statsTitle') }}</h2>
          <p class="section-lead section-lead-light">
            {{ t('home.statsLead') }}
          </p>
        </div>
        <div class="stats-grid">
          <div class="stat-block">
            <div class="stat-number tabular">{{ stats.classes }}</div>
            <div class="stat-label">{{ t('home.statClassesLabel') }}</div>
          </div>
          <div class="stat-block">
            <div class="stat-number tabular">{{ stats.mAP }}</div>
            <div class="stat-label">{{ t('home.statMapLabel') }}</div>
          </div>
          <div class="stat-block">
            <div class="stat-number tabular">{{ stats.patterns }}</div>
            <div class="stat-label">{{ t('home.statPatternsLabel') }}</div>
          </div>
          <div class="stat-block">
            <div class="stat-number tabular">{{ stats.languages }}</div>
            <div class="stat-label">{{ t('home.statLanguagesLabel') }}</div>
          </div>
        </div>
      </div>
    </section>

    <!-- ========== 料金 ========== -->
    <section class="section">
      <div class="section-inner">
        <div class="section-head">
          <div class="eyebrow">{{ t('home.pricingEyebrow') }}</div>
          <h2 class="section-title">{{ t('home.pricingTitle') }}</h2>
          <p class="section-lead">{{ t('home.pricingLead') }}</p>
        </div>
        <div class="plans">
          <div
            class="card plan"
            :class="{ 'plan-popular': p.popular }"
            v-for="p in plans"
            :key="p.name"
          >
            <div class="plan-popular-flag" v-if="p.popular">{{ t('home.planPopular') }}</div>
            <div class="plan-name">{{ p.name }}</div>
            <div class="plan-desc">{{ p.desc }}</div>
            <div class="plan-price">
              <span class="plan-price-num">{{ p.price }}</span>
              <span class="plan-price-unit">{{ p.unit }}</span>
            </div>
            <ul class="plan-features">
              <li v-for="(feat, idx) in p.features" :key="idx">
                <el-icon class="plan-check"><Check /></el-icon>
                <span>{{ feat }}</span>
              </li>
            </ul>
            <el-button
              :type="p.type === 'primary' ? 'primary' : 'default'"
              :plain="p.type !== 'primary'"
              class="plan-cta"
              @click="p.action"
            >
              {{ p.cta }}
            </el-button>
          </div>
        </div>
        <p class="plan-note">
          {{ t('home.planNote') }}
        </p>
      </div>
    </section>

    <!-- ========== FAQ プレビュー ========== -->
    <section class="section section-alt">
      <div class="section-inner">
        <div class="section-head">
          <div class="eyebrow">{{ t('home.faqEyebrow') }}</div>
          <h2 class="section-title">{{ t('home.faqTitle') }}</h2>
        </div>
        <div class="faq-list">
          <div class="card faq-item">
            <h3>{{ t('home.faqQ1') }}</h3>
            <p>{{ t('home.faqA1') }}</p>
          </div>
          <div class="card faq-item">
            <h3>{{ t('home.faqQ2') }}</h3>
            <p>{{ t('home.faqA2') }}</p>
          </div>
          <div class="card faq-item">
            <h3>{{ t('home.faqQ3') }}</h3>
            <p>{{ t('home.faqA3') }}</p>
          </div>
          <div class="card faq-item">
            <h3>{{ t('home.faqQ4') }}</h3>
            <p>{{ t('home.faqA4') }}</p>
          </div>
        </div>
        <div class="faq-more">
          <el-button @click="goFaq">
            {{ t('home.faqMore') }} <el-icon><Right /></el-icon>
          </el-button>
        </div>
      </div>
    </section>

    <!-- ========== CTA 大区块 ========== -->
    <section class="section cta-big">
      <div class="section-inner cta-inner">
        <h2 class="cta-title">{{ t('home.ctaTitle') }}</h2>
        <p class="cta-sub">
          {{ t('home.ctaSubtitle1') }}<br />
          {{ t('home.ctaSubtitle2') }}
        </p>
        <div class="cta-buttons">
          <el-button type="primary" size="large" @click="goRegister">
            <el-icon><Camera /></el-icon>
            <span>&nbsp;{{ t('home.ctaSignup') }}</span>
          </el-button>
          <el-button
            size="large"
            @click="openContactMail"
          >
            <el-icon><Message /></el-icon>
            <span>&nbsp;{{ t('home.ctaContact') }}</span>
          </el-button>
        </div>
      </div>
    </section>

    <!-- ========== 運営情報 ========== -->
    <section class="company">
      <div class="section-inner">
        <div class="company-grid">
          <div class="company-block">
            <div class="company-label">{{ t('home.companyLabel1') }}</div>
            <div class="company-value">{{ t('home.companyValue1') }}</div>
            <div class="company-sub">{{ t('home.companySub1') }}</div>
          </div>
          <div class="company-block">
            <div class="company-label">{{ t('home.companyLabel2') }}</div>
            <div class="company-value">{{ t('home.companyValue2') }}</div>
            <div class="company-sub">{{ t('home.companySub2') }}</div>
          </div>
          <div class="company-block">
            <div class="company-label">{{ t('home.companyLabel3') }}</div>
            <div class="company-value">{{ t('home.companyValue3') }}</div>
            <div class="company-sub">{{ t('home.companySub3') }}</div>
          </div>
          <div class="company-block">
            <div class="company-label">{{ t('home.companyLabel4') }}</div>
            <div class="company-value">{{ t('home.companyValue4') }}</div>
            <div class="company-sub">{{ t('home.companySub4') }}</div>
          </div>
        </div>
        <div class="company-foot">
          <a @click="goAbout">{{ t('home.footAbout') }}</a>
          <span class="sep">·</span>
          <router-link to="/terms">{{ t('home.footTerms') }}</router-link>
          <span class="sep">·</span>
          <router-link to="/privacy">{{ t('home.footPrivacy') }}</router-link>
          <span class="sep">·</span>
          <router-link to="/notices">{{ t('home.footNotices') }}</router-link>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.home {
  width: 100%;
}

/* ============= 共通：セクションフレーム ============= */
.section {
  padding: 64px 20px;
  background: var(--bg-card);
}
.section-alt {
  background: var(--bg-primary);
}
.section-dark {
  background: linear-gradient(135deg, #1A2027 0%, #2c3e50 100%);
}
.section-inner {
  max-width: 1200px;
  margin: 0 auto;
}
.section-head {
  text-align: center;
  margin-bottom: 40px;
}
.eyebrow {
  font-size: 12px;
  font-weight: 700;
  color: var(--primary);
  letter-spacing: 0.15em;
  margin-bottom: 8px;
}
.eyebrow-light {
  color: #90caf9;
}
.section-title {
  font-size: 28px;
  font-weight: 700;
  color: var(--text-primary);
  margin: 0 0 12px 0;
  letter-spacing: -0.01em;
}
.section-title-light {
  color: #fff;
}
.section-lead {
  font-size: 14px;
  color: var(--text-secondary);
  margin: 0;
  max-width: 640px;
  margin: 0 auto;
}
.section-lead-light {
  color: rgba(255, 255, 255, 0.75);
}

/* ============= Hero ============= */
.hero {
  background: linear-gradient(135deg, #f5f7fa 0%, #e3f2fd 50%, #f5f7fa 100%);
  padding: 64px 20px 80px;
  border-bottom: 1px solid var(--border);
  position: relative;
  overflow: hidden;
}
.hero::before {
  content: '';
  position: absolute;
  top: -100px;
  right: -100px;
  width: 400px;
  height: 400px;
  background: radial-gradient(circle, rgba(25, 118, 210, 0.08) 0%, transparent 70%);
  border-radius: 50%;
  pointer-events: none;
}
.hero-inner {
  max-width: 1200px;
  margin: 0 auto;
  display: grid;
  grid-template-columns: 1.1fr 1fr;
  gap: 48px;
  align-items: center;
}
.hero-tag {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  background: rgba(25, 118, 210, 0.08);
  color: var(--primary);
  font-size: 12px;
  font-weight: 600;
  padding: 6px 12px;
  border-radius: 999px;
  margin-bottom: 18px;
  border: 1px solid rgba(25, 118, 210, 0.18);
}
.hero-title {
  font-size: 40px;
  font-weight: 800;
  line-height: 1.25;
  color: var(--text-primary);
  margin: 0 0 18px 0;
  letter-spacing: -0.015em;
}
.hero-title .accent {
  color: var(--primary);
}
.hero-subtitle {
  font-size: 16px;
  color: var(--text-secondary);
  line-height: 1.7;
  margin: 0 0 28px 0;
  max-width: 540px;
}
.hero-cta {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 32px;
}
.hero-cta :deep(.el-button) {
  padding: 14px 28px;
  font-size: 14px;
  font-weight: 600;
}
.trust-band {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.trust-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  background: rgba(255, 255, 255, 0.7);
  border: 1px solid var(--border);
  color: var(--text-secondary);
  font-size: 11px;
  padding: 4px 10px;
  border-radius: 4px;
  font-weight: 500;
}
.trust-chip :deep(.el-icon) {
  color: var(--accent);
  font-size: 12px;
}

/* mockup */
.mockup-frame {
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 20px 50px rgba(0, 0, 0, 0.12), 0 4px 12px rgba(0, 0, 0, 0.05);
  overflow: hidden;
  border: 1px solid var(--border);
  transform: rotate(-1deg);
  transition: transform 0.3s;
}
.mockup-frame:hover {
  transform: rotate(0deg) translateY(-4px);
}
.mockup-bar {
  background: #f3f5f8;
  border-bottom: 1px solid var(--border);
  padding: 8px 12px;
  display: flex;
  align-items: center;
  gap: 6px;
}
.dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}
.dot-r { background: #ff5f57; }
.dot-y { background: #ffbd2e; }
.dot-g { background: #28c940; }
.mockup-url {
  margin-left: 10px;
  font-size: 11px;
  color: var(--text-tertiary);
  font-family: monospace;
}
.mockup-svg {
  display: block;
  width: 100%;
  height: auto;
}

/* ============= Features ============= */
.features {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}
.feature {
  padding: 24px 20px;
  border-radius: 8px;
  transition: transform 0.2s, box-shadow 0.2s;
}
.feature:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}
.feature-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}
.feature-icon {
  font-size: 32px;
  color: var(--primary);
  background: var(--primary-light);
  padding: 10px;
  border-radius: 8px;
}
.feature-badge {
  background: var(--accent-light);
  color: var(--accent-dark);
  font-size: 11px;
  font-weight: 700;
  padding: 4px 10px;
  border-radius: 4px;
  letter-spacing: 0.02em;
}
.feature h3 {
  font-size: 17px;
  margin: 0 0 8px 0;
  color: var(--text-primary);
}
.feature p {
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.7;
  margin: 0;
}

/* ============= Use Cases ============= */
.usecases {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}
.usecase {
  padding: 28px 22px;
  border-radius: 8px;
  text-align: center;
  transition: transform 0.2s, box-shadow 0.2s;
  background: #fff;
}
.usecase:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}
.usecase-emoji {
  font-size: 48px;
  margin-bottom: 12px;
  line-height: 1;
}
.usecase h3 {
  font-size: 18px;
  color: var(--text-primary);
  margin: 0 0 4px 0;
}
.usecase-sub {
  font-size: 12px;
  color: var(--primary);
  font-weight: 600;
  margin-bottom: 12px;
}
.usecase p {
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.7;
  margin: 0 0 14px 0;
  min-height: 70px;
}
.usecase-link {
  color: var(--primary);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.usecase-link:hover {
  color: var(--primary-dark);
  text-decoration: underline;
}

/* ============= Classes ============= */
.classes {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}
.class-card {
  text-align: center;
  padding: 24px 16px;
  border-radius: 8px;
  transition: transform 0.2s, box-shadow 0.2s;
}
.class-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}
.class-badge {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  margin: 0 auto 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: 800;
  font-size: 16px;
  letter-spacing: 0.05em;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
}
.class-card h3 {
  font-size: 16px;
  color: var(--text-primary);
  margin: 0 0 2px 0;
}
.class-code {
  font-size: 11px;
  color: var(--text-tertiary);
  font-family: monospace;
  letter-spacing: 0.1em;
  margin-bottom: 10px;
}
.class-card p {
  font-size: 12px;
  color: var(--text-secondary);
  line-height: 1.65;
  margin: 0;
}

/* ============= Steps ============= */
.steps {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  position: relative;
}
.step {
  text-align: center;
  padding: 8px 12px;
  position: relative;
}
.step-circle {
  width: 64px;
  height: 64px;
  margin: 0 auto 12px;
  background: #fff;
  border: 2px solid var(--primary);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--primary);
  font-size: 24px;
  box-shadow: 0 4px 14px rgba(25, 118, 210, 0.15);
}
.step-num {
  font-size: 11px;
  font-weight: 700;
  color: var(--primary);
  letter-spacing: 0.1em;
  margin-bottom: 4px;
}
.step h3 {
  font-size: 15px;
  margin: 0 0 6px 0;
  color: var(--text-primary);
}
.step p {
  font-size: 12px;
  color: var(--text-secondary);
  line-height: 1.65;
  margin: 0;
}
.step-arrow {
  position: absolute;
  top: 24px;
  right: -16px;
  color: var(--primary);
  opacity: 0.45;
  font-size: 22px;
}

/* ============= Stats (dark) ============= */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 24px;
}
.stat-block {
  text-align: center;
  padding: 16px;
}
.stat-number {
  font-size: 48px;
  font-weight: 800;
  color: #90caf9;
  margin-bottom: 8px;
  line-height: 1;
  letter-spacing: -0.02em;
}
.stat-label {
  color: rgba(255, 255, 255, 0.75);
  font-size: 13px;
  font-weight: 500;
}

/* ============= Plans ============= */
.plans {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
  align-items: stretch;
}
.plan {
  padding: 28px 24px;
  border-radius: 10px;
  border: 1px solid var(--border);
  position: relative;
  display: flex;
  flex-direction: column;
  transition: transform 0.2s, box-shadow 0.2s;
}
.plan:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}
.plan-popular {
  border: 2px solid var(--primary);
  box-shadow: 0 8px 24px rgba(25, 118, 210, 0.12);
}
.plan-popular-flag {
  position: absolute;
  top: -10px;
  right: 20px;
  background: var(--primary);
  color: white;
  font-size: 11px;
  font-weight: 700;
  padding: 4px 12px;
  border-radius: 999px;
}
.plan-name {
  font-size: 14px;
  font-weight: 700;
  color: var(--primary);
  letter-spacing: 0.05em;
  margin-bottom: 4px;
}
.plan-desc {
  font-size: 12px;
  color: var(--text-tertiary);
  margin-bottom: 16px;
}
.plan-price {
  margin-bottom: 22px;
  display: flex;
  align-items: baseline;
  gap: 6px;
  flex-wrap: wrap;
}
.plan-price-num {
  font-size: 32px;
  font-weight: 800;
  color: var(--text-primary);
  letter-spacing: -0.02em;
}
.plan-price-unit {
  font-size: 12px;
  color: var(--text-tertiary);
}
.plan-features {
  list-style: none;
  padding: 0;
  margin: 0 0 22px 0;
  flex: 1;
}
.plan-features li {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.6;
  margin-bottom: 10px;
}
.plan-check {
  color: var(--accent);
  font-size: 14px;
  margin-top: 3px;
  flex-shrink: 0;
}
.plan-cta {
  width: 100%;
}
.plan-note {
  font-size: 11px;
  color: var(--text-tertiary);
  margin-top: 20px;
  text-align: center;
}

/* ============= FAQ ============= */
.faq-list {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  margin-bottom: 24px;
}
.faq-item {
  padding: 18px 20px;
}
.faq-item h3 {
  font-size: 14px;
  color: var(--text-primary);
  margin: 0 0 8px 0;
  font-weight: 700;
}
.faq-item p {
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.7;
  margin: 0;
}
.faq-more {
  text-align: center;
}

/* ============= CTA Big ============= */
.cta-big {
  background: linear-gradient(135deg, var(--primary) 0%, var(--primary-dark) 100%);
  text-align: center;
}
.cta-inner {
  padding: 24px 0;
}
.cta-title {
  font-size: 32px;
  font-weight: 800;
  color: #fff;
  margin: 0 0 14px 0;
  letter-spacing: -0.01em;
}
.cta-sub {
  color: rgba(255, 255, 255, 0.85);
  font-size: 15px;
  line-height: 1.7;
  margin: 0 0 28px 0;
}
.cta-buttons {
  display: flex;
  gap: 12px;
  justify-content: center;
  flex-wrap: wrap;
}
.cta-buttons :deep(.el-button--default) {
  background: transparent;
  border-color: rgba(255, 255, 255, 0.6);
  color: #fff;
}
.cta-buttons :deep(.el-button--default:hover) {
  background: rgba(255, 255, 255, 0.1);
  border-color: #fff;
  color: #fff;
}
.cta-buttons :deep(.el-button) {
  padding: 14px 28px;
  font-size: 14px;
  font-weight: 600;
}

/* ============= Company info ============= */
.company {
  background: var(--bg-card);
  border-top: 1px solid var(--border);
  padding: 40px 20px 24px;
}
.company-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 24px;
  margin-bottom: 24px;
}
.company-block {
  font-size: 13px;
}
.company-label {
  font-size: 11px;
  color: var(--text-tertiary);
  text-transform: uppercase;
  letter-spacing: 0.1em;
  margin-bottom: 4px;
  font-weight: 600;
}
.company-value {
  color: var(--text-primary);
  font-weight: 600;
  margin-bottom: 2px;
}
.company-sub {
  color: var(--text-tertiary);
  font-size: 11px;
  line-height: 1.6;
}
.company-foot {
  display: flex;
  justify-content: center;
  gap: 8px;
  font-size: 12px;
  padding-top: 20px;
  border-top: 1px solid var(--border);
}
.company-foot a {
  color: var(--text-secondary);
  cursor: pointer;
}
.company-foot a:hover {
  color: var(--primary);
}
.sep {
  color: var(--text-tertiary);
}

/* ============= レスポンシブ ============= */
@media (max-width: 960px) {
  .hero-inner {
    grid-template-columns: 1fr;
    gap: 32px;
  }
  .hero-title {
    font-size: 30px;
  }
  .features,
  .usecases,
  .plans {
    grid-template-columns: 1fr;
  }
  .classes {
    grid-template-columns: repeat(2, 1fr);
  }
  .steps {
    grid-template-columns: repeat(2, 1fr);
    gap: 24px;
  }
  .step-arrow {
    display: none;
  }
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 16px;
  }
  .stat-number {
    font-size: 36px;
  }
  .company-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .faq-list {
    grid-template-columns: 1fr;
  }
  .cta-title {
    font-size: 24px;
  }
  .section {
    padding: 48px 16px;
  }
  .hero {
    padding: 48px 16px;
  }
}

@media (max-width: 540px) {
  .hero-title {
    font-size: 26px;
  }
  .hero-subtitle {
    font-size: 14px;
  }
  .section-title {
    font-size: 22px;
  }
  .company-grid {
    grid-template-columns: 1fr;
  }
  .trust-band {
    gap: 6px;
  }
  .trust-chip {
    font-size: 10px;
    padding: 3px 8px;
  }
}
</style>
