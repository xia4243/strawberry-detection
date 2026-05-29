<script setup lang="ts">
import { ref, computed, onBeforeUnmount, onMounted, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { VideoCamera, VideoPause, VideoPlay, Refresh } from '@element-plus/icons-vue'
import { api, type Detection } from '@/api'
import { markStart, markEnd } from '@/composables/usePerformance'

const { t } = useI18n()

// --- refs ---
const video = ref<HTMLVideoElement | null>(null)
const overlay = ref<HTMLCanvasElement | null>(null)
const hiddenCanvas = ref<HTMLCanvasElement | null>(null)
const wrap = ref<HTMLDivElement | null>(null)

// --- state ---
const cameraOn = ref(false)
const inferenceActive = ref(true)
const intervalMs = ref(1000)
const conf = ref(0.25)
const iou = ref(0.45)

// Camera devices
const devices = ref<MediaDeviceInfo[]>([])
const selectedDeviceId = ref<string>('')
const facingMode = ref<'user' | 'environment'>('environment')

// Detection state
const currentDetections = ref<Detection[]>([])
const currentSummary = ref<Record<string, number>>({})
const totalDetectedCount = ref(0)
const inferenceFps = ref(0)
const latencyMs = ref(0)
const lastError = ref<string>('')

// Internals
let stream: MediaStream | null = null
let timerId: number | null = null
let inFlight = false
const recentLatencies: number[] = []

// Class -> color mapping (same as DetectionCanvas)
const colorMap: Record<string, string> = {
  FS: '#2196F3',
  TS: '#FF9800',
  MS: '#43A047',
  FDS: '#E53935',
}
function colorFor(name: string): string {
  return colorMap[name] || '#6b7280'
}

// --- API support detection ---
const browserSupported = computed(() => {
  return typeof navigator !== 'undefined'
    && !!navigator.mediaDevices
    && typeof navigator.mediaDevices.getUserMedia === 'function'
})

// --- Camera lifecycle ---
async function listDevices() {
  try {
    // First trigger a brief permission request so that labels are populated
    const all = await navigator.mediaDevices.enumerateDevices()
    devices.value = all.filter((d) => d.kind === 'videoinput')
    if (devices.value.length && !selectedDeviceId.value) {
      // Prefer back/environment-facing if label hints at it
      const back = devices.value.find((d) => /back|rear|environment/i.test(d.label))
      selectedDeviceId.value = back?.deviceId || devices.value[0].deviceId
    }
  } catch (e) {
    console.warn('enumerateDevices failed', e)
  }
}

async function start() {
  if (!browserSupported.value) {
    ElMessage.error(t('camera.browserNotSupported'))
    lastError.value = t('camera.browserNotSupported')
    return
  }
  try {
    const constraints: MediaStreamConstraints = {
      video: selectedDeviceId.value
        ? { deviceId: { exact: selectedDeviceId.value } }
        : { facingMode: facingMode.value },
      audio: false,
    }
    stream = await navigator.mediaDevices.getUserMedia(constraints)
    if (!video.value) {
      // Wait for next render in case <video> not yet mounted
      await nextTick()
    }
    if (video.value) {
      video.value.srcObject = stream
      await video.value.play().catch(() => { /* autoplay blocked but muted */ })
    }
    cameraOn.value = true
    lastError.value = ''
    ElMessage.success(t('camera.started'))

    // Now that we have permission, refresh device list to get labels
    listDevices()

    // Start inference loop
    scheduleInference()
  } catch (e: any) {
    const msg = e?.name === 'NotAllowedError'
      ? t('camera.permissionDenied')
      : e?.name === 'NotFoundError'
        ? t('camera.noCamera')
        : (e?.message || String(e))
    lastError.value = msg
    ElMessage.error(msg)
  }
}

function stop() {
  if (timerId !== null) {
    clearTimeout(timerId)
    timerId = null
  }
  if (stream) {
    stream.getTracks().forEach((t) => t.stop())
    stream = null
  }
  if (video.value) {
    video.value.srcObject = null
  }
  cameraOn.value = false
  currentDetections.value = []
  currentSummary.value = {}
  inferenceFps.value = 0
  latencyMs.value = 0
  ElMessage.info(t('camera.stopped'))
}

function togglePause() {
  inferenceActive.value = !inferenceActive.value
  if (inferenceActive.value && cameraOn.value) {
    scheduleInference()
  }
}

// --- Inference loop (self-rescheduling timer) ---
function scheduleInference() {
  if (timerId !== null) {
    clearTimeout(timerId)
  }
  timerId = window.setTimeout(runInference, intervalMs.value)
}

async function runInference() {
  if (!cameraOn.value || !inferenceActive.value) {
    return
  }
  if (inFlight) {
    // Skip this tick — previous still running
    scheduleInference()
    return
  }
  const v = video.value
  if (!v || !v.videoWidth || !v.videoHeight) {
    scheduleInference()
    return
  }

  try {
    inFlight = true
    // Render frame to hidden canvas
    let c = hiddenCanvas.value
    if (!c) {
      c = document.createElement('canvas')
      hiddenCanvas.value = c
    }
    c.width = v.videoWidth
    c.height = v.videoHeight
    const ctx = c.getContext('2d')!
    ctx.drawImage(v, 0, 0, c.width, c.height)

    const blob: Blob | null = await new Promise((resolve) => {
      c!.toBlob((b) => resolve(b), 'image/jpeg', 0.8)
    })
    if (!blob) {
      scheduleInference()
      return
    }

    const t0 = performance.now()
    markStart('camera.frameDetect')
    const result = await api.detectQuick(blob, conf.value, iou.value)
    markEnd('camera.frameDetect', { blobSize: blob.size })
    const lat = performance.now() - t0

    // Update stats
    latencyMs.value = Math.round(lat)
    recentLatencies.push(lat)
    if (recentLatencies.length > 5) recentLatencies.shift()
    const avg = recentLatencies.reduce((a, b) => a + b, 0) / recentLatencies.length
    // Real attainable FPS = 1000 / max(intervalMs, latency)
    const effectiveMs = Math.max(intervalMs.value, avg)
    inferenceFps.value = +(1000 / effectiveMs).toFixed(2)

    currentDetections.value = result.detections || []
    currentSummary.value = result.summary || {}
    totalDetectedCount.value += result.total || 0

    drawBboxes()
  } catch (e: any) {
    lastError.value = e?.message || String(e)
    // Do not spam ElMessage every frame; only console
    console.warn('[Camera] inference error', e)
  } finally {
    inFlight = false
    scheduleInference()
  }
}

// --- Overlay drawing ---
function drawBboxes() {
  markStart('camera.canvasPaint')
  const v = video.value
  const c = overlay.value
  if (!v || !c) { markEnd('camera.canvasPaint', { skipped: true }); return }
  // Align overlay canvas pixel buffer to displayed video size
  const rect = v.getBoundingClientRect()
  c.width = rect.width
  c.height = rect.height
  c.style.width = rect.width + 'px'
  c.style.height = rect.height + 'px'

  const ctx = c.getContext('2d')!
  ctx.clearRect(0, 0, c.width, c.height)

  if (!v.videoWidth || !v.videoHeight) { markEnd('camera.canvasPaint', { skipped: true }); return }
  const scaleX = c.width / v.videoWidth
  const scaleY = c.height / v.videoHeight

  ctx.lineWidth = 2
  ctx.font = 'bold 14px sans-serif'
  ctx.textBaseline = 'top'

  for (const d of currentDetections.value) {
    const [x1, y1, x2, y2] = d.bbox
    const sx = x1 * scaleX
    const sy = y1 * scaleY
    const sw = (x2 - x1) * scaleX
    const sh = (y2 - y1) * scaleY
    const color = colorFor(d.class_name)

    ctx.strokeStyle = color
    ctx.strokeRect(sx, sy, sw, sh)

    const label = `${d.class_name} ${(d.confidence * 100).toFixed(0)}%`
    const m = ctx.measureText(label)
    const pad = 4
    const lh = 18
    const lw = m.width + pad * 2
    ctx.fillStyle = color
    ctx.fillRect(sx, sy - lh, lw, lh)

    ctx.fillStyle = '#fff'
    ctx.fillText(label, sx + pad, sy - lh + 2)
  }
  markEnd('camera.canvasPaint', { boxCount: currentDetections.value.length })
}

// --- React to settings change ---
watch(intervalMs, () => {
  if (cameraOn.value && inferenceActive.value) {
    scheduleInference()
  }
})

watch(selectedDeviceId, async (val, oldVal) => {
  if (oldVal && val && cameraOn.value) {
    // Restart with new device
    stop()
    await nextTick()
    await start()
  }
})

// Redraw overlay on resize so bbox stays aligned
function onResize() {
  drawBboxes()
}

onMounted(async () => {
  // Try to populate device list (without permission, labels will be empty)
  if (browserSupported.value) {
    listDevices()
  }
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  stop()
  window.removeEventListener('resize', onResize)
})

const statClasses = computed(() => {
  return Object.entries(currentSummary.value).map(([name, count]) => ({
    name,
    count,
    color: colorFor(name),
  }))
})

const isLocalhost = computed(() => {
  if (typeof window === 'undefined') return true
  const h = window.location.hostname
  return h === 'localhost' || h === '127.0.0.1' || h === '::1'
})

const isHttps = computed(() => {
  if (typeof window === 'undefined') return true
  return window.location.protocol === 'https:'
})
</script>

<template>
  <div class="page">
    <el-page-header :icon="VideoCamera" @back="$router.push('/')">
      <template #content>
        <span class="title">{{ t('camera.title') }}</span>
      </template>
    </el-page-header>
    <p class="subtitle">{{ t('camera.subtitle') }}</p>

    <el-alert
      v-if="!browserSupported"
      :title="t('camera.browserNotSupported')"
      type="error"
      :closable="false"
      show-icon
      style="margin-bottom: 16px"
    />
    <el-alert
      v-else-if="!isHttps && !isLocalhost"
      :title="t('camera.tipHttps')"
      type="warning"
      :closable="false"
      show-icon
      style="margin-bottom: 16px"
    />

    <div class="layout">
      <!-- Left: video + overlay -->
      <div class="video-card card">
        <div ref="wrap" class="video-wrap">
          <video
            ref="video"
            autoplay
            muted
            playsinline
            @loadedmetadata="drawBboxes"
            @resize="drawBboxes"
          />
          <canvas ref="overlay" class="overlay" />
          <div v-if="!cameraOn" class="placeholder">
            <el-icon :size="48"><VideoCamera /></el-icon>
            <p>{{ t('camera.noFrame') }}</p>
          </div>
        </div>

        <div class="action-row">
          <el-button
            v-if="!cameraOn"
            type="primary"
            size="large"
            :icon="VideoCamera"
            :disabled="!browserSupported"
            @click="start"
          >
            {{ t('camera.startCamera') }}
          </el-button>
          <el-button
            v-else
            type="danger"
            size="large"
            :icon="VideoPause"
            @click="stop"
          >
            {{ t('camera.stopCamera') }}
          </el-button>

          <el-button
            v-if="cameraOn"
            :icon="inferenceActive ? VideoPause : VideoPlay"
            @click="togglePause"
          >
            {{ inferenceActive ? t('camera.pauseInference') : t('camera.resumeInference') }}
          </el-button>
        </div>
      </div>

      <!-- Right: controls + stats -->
      <div class="side-col">
        <div class="card">
          <h3 class="card-title">{{ t('camera.cameraSelect') }}</h3>
          <el-select
            v-model="selectedDeviceId"
            :disabled="!devices.length"
            style="width: 100%"
            :placeholder="t('camera.noCamera')"
          >
            <el-option
              v-for="d in devices"
              :key="d.deviceId"
              :label="d.label || `Camera ${d.deviceId.slice(0, 6)}`"
              :value="d.deviceId"
            />
          </el-select>
          <el-button
            text
            size="small"
            :icon="Refresh"
            style="margin-top: 8px"
            @click="listDevices"
          >
            {{ t('common.search') || 'Refresh' }}
          </el-button>
        </div>

        <div class="card">
          <h3 class="card-title">{{ t('camera.intervalLabel') }}</h3>
          <el-slider
            v-model="intervalMs"
            :min="500"
            :max="3000"
            :step="100"
            show-input
            :show-input-controls="false"
          />
          <h3 class="card-title" style="margin-top: 16px">{{ t('camera.confLabel') }}</h3>
          <el-slider
            v-model="conf"
            :min="0.05"
            :max="0.95"
            :step="0.05"
            show-input
            :show-input-controls="false"
          />
        </div>

        <div class="card stats-card">
          <h3 class="card-title">Stats</h3>
          <div class="stat-row">
            <span class="stat-label">{{ t('camera.statsFps') }}</span>
            <span class="stat-value">{{ inferenceFps }}</span>
          </div>
          <div class="stat-row">
            <span class="stat-label">{{ t('camera.statsLatency') }}</span>
            <span class="stat-value">{{ latencyMs }} ms</span>
          </div>
          <div class="stat-row">
            <span class="stat-label">{{ t('camera.statsCurrent') }}</span>
            <span class="stat-value">{{ currentDetections.length }}</span>
          </div>
          <div class="stat-row">
            <span class="stat-label">{{ t('camera.statsTotal') }}</span>
            <span class="stat-value">{{ totalDetectedCount }}</span>
          </div>

          <div class="class-grid">
            <transition-group name="bump">
              <div
                v-for="s in statClasses"
                :key="s.name"
                class="class-pill"
                :style="{ borderColor: s.color, color: s.color }"
              >
                <span class="dot" :style="{ background: s.color }" />
                <span class="cls-name">{{ s.name }}</span>
                <span class="cls-count">{{ s.count }}</span>
              </div>
            </transition-group>
          </div>
        </div>

        <el-alert
          v-if="lastError"
          :title="lastError"
          type="error"
          show-icon
          :closable="true"
          @close="lastError = ''"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.title {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary, #1a2027);
}
.subtitle {
  color: var(--text-secondary, #4a5560);
  margin: 8px 0 16px 0;
}

.layout {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(280px, 1fr);
  gap: 16px;
}
@media (max-width: 900px) {
  .layout {
    grid-template-columns: 1fr;
  }
}

.video-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.video-wrap {
  position: relative;
  background: #000;
  border-radius: 8px;
  overflow: hidden;
  aspect-ratio: 16 / 9;
  display: flex;
  align-items: center;
  justify-content: center;
}
.video-wrap video {
  width: 100%;
  height: 100%;
  object-fit: contain;
  background: #000;
  display: block;
}
.overlay {
  position: absolute;
  top: 0;
  left: 0;
  pointer-events: none;
}
.placeholder {
  position: absolute;
  inset: 0;
  color: rgba(255, 255, 255, 0.65);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.action-row {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.side-col {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.card-title {
  margin: 0 0 8px 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary, #1a2027);
}

.stats-card {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.stat-row {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  padding: 6px 0;
  border-bottom: 1px dashed var(--border, #e0e5ec);
}
.stat-row:last-of-type {
  border-bottom: none;
}
.stat-label {
  color: var(--text-secondary, #4a5560);
  font-size: 13px;
}
.stat-value {
  font-weight: 600;
  font-feature-settings: 'tnum';
  font-variant-numeric: tabular-nums;
  color: var(--text-primary, #1a2027);
}

.class-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 12px;
  min-height: 32px;
}
.class-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  border-radius: 14px;
  border: 1.5px solid currentColor;
  background: rgba(255, 255, 255, 0.5);
  font-size: 12px;
  font-weight: 600;
  transition: transform 200ms ease, box-shadow 200ms ease;
}
.class-pill .dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  display: inline-block;
}
.class-pill .cls-count {
  background: currentColor;
  color: #fff;
  border-radius: 8px;
  padding: 0 6px;
  min-width: 18px;
  text-align: center;
  font-size: 11px;
}
.class-pill .cls-count {
  -webkit-text-fill-color: #fff;
}

/* transition-group animation */
.bump-enter-active {
  transition: transform 280ms ease, opacity 280ms ease;
}
.bump-leave-active {
  transition: opacity 180ms ease;
}
.bump-enter-from {
  transform: scale(0.5);
  opacity: 0;
}
.bump-leave-to {
  opacity: 0;
}
</style>
