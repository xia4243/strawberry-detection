<script setup lang="ts">
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { UploadFilled, Download, Share, CopyDocument } from '@element-plus/icons-vue'
import type { UploadProps } from 'element-plus'
import { useI18n } from 'vue-i18n'
import { api, type DetectionResponse } from '@/api'
import DetectionCanvas from '@/components/DetectionCanvas.vue'
import { markStart, markEnd } from '@/composables/usePerformance'

const { t } = useI18n()

const uploading = ref(false)
const result = ref<DetectionResponse | null>(null)
const conf = ref(0.25)
const iou = ref(0.45)
const previewUrl = ref<string>('')

const handleFileChange: UploadProps['onChange'] = async (uploadFile) => {
  const file = uploadFile.raw
  if (!file) return
  if (!file.type.startsWith('image/')) {
    ElMessage.warning(t('detect.warnImageOnly'))
    return
  }
  if (file.size > 20 * 1024 * 1024) {
    ElMessage.warning(t('detect.warnFileSize'))
    return
  }

  previewUrl.value = URL.createObjectURL(file)
  uploading.value = true
  result.value = null

  try {
    markStart('detect.singleUpload')
    const res = await api.detect(file, conf.value, iou.value)
    markEnd('detect.singleUpload', { fileSize: file.size, fileName: file.name })
    // 后端返回 imageUrl 是 /api/uploads/...，需要直接用（vite proxy 处理）
    result.value = res
    ElMessage.success(t('detect.successDetect', { count: res.total }))
  } catch (e: any) {
    markEnd('detect.singleUpload', { error: true })
    ElMessage.error(t('detect.errorDetect', { msg: e.message }))
  } finally {
    uploading.value = false
  }
}

function reset() {
  result.value = null
  previewUrl.value = ''
}

const classFilter = ref<string>('')   // 空 = 全部
const filteredDetections = computed(() => {
  if (!result.value) return []
  if (!classFilter.value) return result.value.detections
  return result.value.detections.filter((d) => d.class_name === classFilter.value)
})

function copyShareLink() {
  if (!result.value) return
  const url = `${window.location.origin}/share/${result.value.id}`
  navigator.clipboard.writeText(url).then(() => {
    ElMessage.success(t('detect.shareCopied', { url }))
  })
}
</script>

<template>
  <div class="page">
    <h2 class="title">{{ t('detect.title') }}</h2>
    <p class="subtitle">{{ t('detect.subtitle') }}</p>

    <!-- パラメータ -->
    <div class="card">
      <el-form :inline="true" label-position="top">
        <el-form-item :label="t('detect.confThreshold')">
          <el-slider v-model="conf" :min="0.05" :max="0.95" :step="0.05" show-input style="width: 320px" />
        </el-form-item>
        <el-form-item :label="t('detect.iouThreshold')">
          <el-slider v-model="iou" :min="0.1" :max="0.9" :step="0.05" show-input style="width: 320px" />
        </el-form-item>
      </el-form>
    </div>

    <!-- アップロード -->
    <div v-if="!result" class="card">
      <el-upload
        drag
        :auto-upload="false"
        :show-file-list="false"
        accept="image/*"
        :on-change="handleFileChange"
      >
        <el-icon class="upload-icon"><UploadFilled /></el-icon>
        <div class="upload-text">
          {{ t('detect.dropHere') }} <em>{{ t('detect.clickToSelect') }}</em>
        </div>
        <template #tip>
          <div class="upload-tip">{{ t('detect.fileLimit') }}</div>
        </template>
      </el-upload>

      <div v-if="uploading" class="loading">
        <el-icon class="is-loading"><Loading /></el-icon>
        {{ t('detect.detecting') }}
      </div>
    </div>

    <!-- 結果 -->
    <div v-if="result" class="card">
      <div class="result-header">
        <div>
          <h3 style="margin: 0 0 4px 0;">{{ result.originalFilename }}</h3>
          <el-tag>{{ t('result.totalLabel') }} {{ result.total }} {{ t('result.objects') }}</el-tag>
          <el-tag
            v-for="(count, cls) in result.summary"
            :key="cls"
            :type="classFilter === cls ? 'success' : 'info'"
            effect="plain"
            style="margin-left: 6px; cursor: pointer"
            @click="classFilter = classFilter === String(cls) ? '' : String(cls)"
          >
            {{ cls }}: {{ count }}
          </el-tag>
          <el-tag
            v-if="classFilter"
            type="warning"
            style="margin-left: 6px; cursor: pointer"
            @click="classFilter = ''"
          >
            {{ t('detect.filterClear') }}
          </el-tag>
        </div>
        <div class="action-bar">
          <el-button size="small" tag="a" :href="api.pdfUrl(result.id)" target="_blank">
            <el-icon><Download /></el-icon>
            <span style="margin-left: 4px">PDF</span>
          </el-button>
          <el-button size="small" tag="a" :href="api.annotatedUrl(result.id)" target="_blank">
            {{ t('detect.annotatedPng') }}
          </el-button>
          <el-button size="small" @click="copyShareLink">
            <el-icon><Share /></el-icon>
            <span style="margin-left: 4px">{{ t('detect.shareBtn') }}</span>
          </el-button>
          <el-button size="small" @click="reset">{{ t('detect.tryAnother') }}</el-button>
        </div>
      </div>

      <DetectionCanvas
        :image-url="previewUrl || result.imageUrl"
        :image-width="result.image_size[0]"
        :image-height="result.image_size[1]"
        :detections="filteredDetections"
      />

      <!-- 詳細リスト -->
      <el-collapse style="margin-top: 16px">
        <el-collapse-item :title="t('detect.detailsTitle')">
          <div class="table-scroll">
            <el-table :data="result.detections" stripe size="small">
              <el-table-column type="index" :label="t('detect.colIndex')" width="50" />
              <el-table-column prop="class_name" :label="t('detect.colClass')" width="100">
                <template #default="{ row }">
                  <el-tag size="small">{{ row.class_name }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="class_name_jp" :label="t('detect.colClassJp')" min-width="100" />
              <el-table-column prop="confidence" :label="t('detect.colConfidence')" width="100">
                <template #default="{ row }">
                  {{ (row.confidence * 100).toFixed(1) }}%
                </template>
              </el-table-column>
              <el-table-column :label="t('detect.colBbox')" min-width="180">
                <template #default="{ row }">
                  <code>{{ row.bbox.map((v: number) => v.toFixed(0)).join(', ') }}</code>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-collapse-item>
      </el-collapse>
    </div>
  </div>
</template>

<style scoped>
.title {
  margin: 0 0 4px 0;
  font-size: 24px;
}
.subtitle {
  color: var(--text-secondary);
  margin: 0 0 24px 0;
}
.upload-icon {
  font-size: 64px;
  color: var(--accent);
}
.upload-text {
  font-size: 15px;
  color: var(--text-primary);
  margin-top: 8px;
}
.upload-text em {
  color: var(--accent);
  font-style: normal;
}
.upload-tip {
  color: var(--text-secondary);
  font-size: 12px;
  margin-top: 6px;
}
.loading {
  margin-top: 16px;
  text-align: center;
  color: var(--text-secondary);
}
.result-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 16px;
  flex-wrap: wrap;
  gap: 12px;
}
.action-bar {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
</style>
