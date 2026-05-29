<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Download, CopyDocument } from '@element-plus/icons-vue'
import { api, type DetectionResponse } from '@/api'
import DetectionCanvas from '@/components/DetectionCanvas.vue'
import { formatDateJp } from '@/utils/format'

const route = useRoute()
const id = ref<number>(Number(route.params.id))
const record = ref<DetectionResponse | null>(null)
const loading = ref(false)
const error = ref<string>('')

async function load() {
  loading.value = true
  error.value = ''
  try {
    record.value = await api.share(id.value)
  } catch (e: any) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

function copyShareLink() {
  navigator.clipboard.writeText(window.location.href).then(() => {
    ElMessage.success('共有リンクをコピーしました')
  })
}

onMounted(load)
</script>

<template>
  <div class="page" v-loading="loading">
    <div v-if="error" class="card error">
      <h3>読み込みエラー</h3>
      <p>{{ error }}</p>
    </div>

    <div v-else-if="record" class="card">
      <div class="header">
        <div>
          <h2 style="margin: 0">🍓 検出結果（共有）</h2>
          <div style="margin-top: 8px; color: var(--text-secondary); font-size: 13px">
            {{ record.originalFilename }} · ID #{{ record.id }} ·
            {{ formatDateJp(record.createdAt) }}
          </div>
        </div>
        <div class="actions">
          <el-button size="small" @click="copyShareLink">
            <el-icon><CopyDocument /></el-icon>
            <span style="margin-left: 4px">リンクをコピー</span>
          </el-button>
          <el-button size="small" tag="a" :href="api.pdfUrl(record.id)" target="_blank">
            <el-icon><Download /></el-icon>
            <span style="margin-left: 4px">PDF</span>
          </el-button>
          <el-button size="small" tag="a" :href="api.annotatedUrl(record.id)" target="_blank">
            標注図
          </el-button>
        </div>
      </div>

      <div class="stats">
        <el-tag>合計 {{ record.total }} 個</el-tag>
        <el-tag v-for="(count, cls) in record.summary" :key="cls" type="info" style="margin-left: 6px">
          {{ cls }}: {{ count }}
        </el-tag>
      </div>

      <div style="margin-top: 16px">
        <DetectionCanvas
          :image-url="record.imageUrl"
          :image-width="record.image_size[0]"
          :image-height="record.image_size[1]"
          :detections="record.detections"
        />
      </div>

      <div class="footer-note">
        <p>
          🍓 Strawberry Detection System ·
          YOLOv8 ベースの 4 段階熟度自動検出 ·
          <router-link to="/detect">あなたも試す</router-link>
        </p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
}
.actions {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.stats {
  margin-bottom: 16px;
}
.error {
  border-color: #fecaca;
  background: #fef2f2;
}
.footer-note {
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid var(--border);
  text-align: center;
  color: var(--text-secondary);
  font-size: 13px;
}
</style>
