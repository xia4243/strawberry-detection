<script setup lang="ts">
import { ref, watch, onMounted, computed } from 'vue'
import type { Detection } from '@/api'

const props = defineProps<{
  imageUrl: string
  imageWidth: number
  imageHeight: number
  detections: Detection[]
}>()

const canvasRef = ref<HTMLCanvasElement | null>(null)
const containerRef = ref<HTMLDivElement | null>(null)

// 类别 → 颜色（成熟度从青→红渐变，符合直觉）
const colorMap: Record<string, string> = {
  FS: '#2196F3',    // 青：結実期（最早）
  TS: '#FF9800',    // 橙：転色期（中）
  MS: '#43A047',    // 绿：成熟期（佳）
  FDS: '#E53935',   // 红：完全成熟期（晚）
}

function colorFor(name: string): string {
  return colorMap[name] || '#6b7280'
}

async function draw() {
  const canvas = canvasRef.value
  const container = containerRef.value
  if (!canvas || !container || !props.imageUrl) return

  const img = new Image()
  img.crossOrigin = 'anonymous'
  img.onload = () => {
    const maxW = container.clientWidth
    const scale = Math.min(1, maxW / props.imageWidth)
    canvas.width = props.imageWidth * scale
    canvas.height = props.imageHeight * scale
    canvas.style.width = canvas.width + 'px'
    canvas.style.height = canvas.height + 'px'

    const ctx = canvas.getContext('2d')!
    ctx.clearRect(0, 0, canvas.width, canvas.height)
    ctx.drawImage(img, 0, 0, canvas.width, canvas.height)

    // 画 bboxes
    ctx.lineWidth = Math.max(2, 3 * scale)
    ctx.font = `bold ${Math.max(12, 14 * scale)}px sans-serif`
    ctx.textBaseline = 'top'

    for (const d of props.detections) {
      const [x1, y1, x2, y2] = d.bbox
      const sx = x1 * scale
      const sy = y1 * scale
      const sw = (x2 - x1) * scale
      const sh = (y2 - y1) * scale
      const color = colorFor(d.class_name)

      ctx.strokeStyle = color
      ctx.strokeRect(sx, sy, sw, sh)

      // 标签背景
      const label = `${d.class_name} ${(d.confidence * 100).toFixed(0)}%`
      const metrics = ctx.measureText(label)
      const padding = 4 * scale
      const labelH = Math.max(16, 18 * scale)
      const labelW = metrics.width + padding * 2
      ctx.fillStyle = color
      ctx.fillRect(sx, sy - labelH, labelW, labelH)

      // 标签文字
      ctx.fillStyle = '#fff'
      ctx.fillText(label, sx + padding, sy - labelH + padding / 2)
    }
  }
  img.onerror = () => {
    console.error('Failed to load image:', props.imageUrl)
  }
  img.src = props.imageUrl
}

onMounted(draw)
watch(() => [props.imageUrl, props.detections.length], draw)

// 响应窗口变化
onMounted(() => {
  window.addEventListener('resize', draw)
})

const detectionStats = computed(() => {
  const stats: Record<string, number> = {}
  for (const d of props.detections) {
    stats[d.class_name] = (stats[d.class_name] || 0) + 1
  }
  return Object.entries(stats).map(([name, count]) => ({
    name,
    count,
    color: colorFor(name),
  }))
})
</script>

<template>
  <div ref="containerRef" class="detection-canvas-wrap">
    <canvas ref="canvasRef" />
    <div v-if="detectionStats.length" class="legend">
      <div v-for="s in detectionStats" :key="s.name" class="legend-item">
        <span class="dot" :style="{ background: s.color }" />
        <span>{{ s.name }}: {{ s.count }}</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.detection-canvas-wrap {
  width: 100%;
}

canvas {
  display: block;
  max-width: 100%;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  background: #f5f5f5;
}

.legend {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-top: 12px;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: var(--text-primary);
}

.dot {
  width: 12px;
  height: 12px;
  border-radius: 3px;
  display: inline-block;
}
</style>
