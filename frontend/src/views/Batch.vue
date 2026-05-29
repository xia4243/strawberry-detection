<script setup lang="ts">
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { UploadFilled, Download, Share } from '@element-plus/icons-vue'
import { useI18n } from 'vue-i18n'
import { api, type DetectionResponse } from '@/api'
import { markStart, markEnd } from '@/composables/usePerformance'

const { t } = useI18n()

// テンプレート内から呼ぶブラウザ globals
const URL = window.URL
function openInNewTab(url: string) {
  window.open(url, '_blank')
}

const files = ref<File[]>([])
const uploading = ref(false)
const results = ref<DetectionResponse[]>([])
const errors = ref<{ filename: string; error: string }[]>([])
const conf = ref(0.25)
const iou = ref(0.45)

const dragOver = ref(false)

function onDrop(e: DragEvent) {
  e.preventDefault()
  dragOver.value = false
  if (!e.dataTransfer) return
  const dropped = Array.from(e.dataTransfer.files).filter((f) =>
    f.type.startsWith('image/')
  )
  files.value = [...files.value, ...dropped].slice(0, 50)
}

function onPickFiles(e: Event) {
  const input = e.target as HTMLInputElement
  if (input.files) {
    files.value = Array.from(input.files).filter((f) =>
      f.type.startsWith('image/')
    ).slice(0, 50)
  }
}

function removeFile(idx: number) {
  files.value.splice(idx, 1)
}

function clearAll() {
  files.value = []
  results.value = []
  errors.value = []
}

async function runBatch() {
  if (files.value.length === 0) {
    ElMessage.warning(t('batch.warnSelectImages'))
    return
  }
  uploading.value = true
  results.value = []
  errors.value = []
  try {
    markStart('batch.upload')
    const r = await api.detectBatch(files.value, conf.value, iou.value)
    markEnd('batch.upload', { fileCount: files.value.length })
    results.value = r.results
    errors.value = r.errors
    ElMessage.success(t('batch.successBatch', { ok: r.succeeded, ng: r.failed }))
  } catch (e: any) {
    markEnd('batch.upload', { error: true, fileCount: files.value.length })
    ElMessage.error(t('batch.errorBatch', { msg: e.message }))
  } finally {
    uploading.value = false
  }
}

const totalDetections = computed(() =>
  results.value.reduce((s, r) => s + (r.total || 0), 0)
)
const aggregateSummary = computed(() => {
  const s: Record<string, number> = {}
  for (const r of results.value) {
    for (const [k, v] of Object.entries(r.summary || {})) {
      s[k] = (s[k] || 0) + v
    }
  }
  return s
})

async function downloadBatchPdf() {
  if (results.value.length === 0) {
    ElMessage.warning(t('batch.warnRunFirst'))
    return
  }
  try {
    const ids = results.value.map((r) => r.id)
    const blob = await api.batchPdf(ids)
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `batch-report-${Date.now()}.pdf`
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success(t('batch.pdfDownloading'))
  } catch (e: any) {
    ElMessage.error(t('batch.errorPdf', { msg: e.message }))
  }
}
</script>

<template>
  <div class="page">
    <h2>{{ t('batch.title') }}</h2>
    <p class="subtitle">{{ t('batch.subtitle') }}</p>

    <!-- パラメータ -->
    <div class="card">
      <el-form :inline="true" label-position="top">
        <el-form-item :label="t('batch.confThreshold')">
          <el-slider v-model="conf" :min="0.05" :max="0.95" :step="0.05" show-input style="width: 280px" />
        </el-form-item>
        <el-form-item :label="t('batch.iouThreshold')">
          <el-slider v-model="iou" :min="0.1" :max="0.9" :step="0.05" show-input style="width: 280px" />
        </el-form-item>
      </el-form>
    </div>

    <!-- ドロップ + ファイル一覧 -->
    <div class="card">
      <div
        class="drop-zone"
        :class="{ active: dragOver }"
        @drop="onDrop"
        @dragover.prevent="dragOver = true"
        @dragleave.prevent="dragOver = false"
      >
        <el-icon class="drop-icon"><UploadFilled /></el-icon>
        <div class="drop-text">
          {{ t('batch.dropHere') }}
          <label class="upload-label">
            <input type="file" multiple accept="image/*" @change="onPickFiles" hidden />
            <em>{{ t('batch.selectFiles') }}</em>
          </label>
        </div>
        <div class="upload-tip">{{ t('batch.selectedCount', { count: files.length }) }}</div>
      </div>

      <div v-if="files.length > 0" class="file-grid">
        <div v-for="(f, i) in files" :key="i" class="file-tile">
          <img :src="URL.createObjectURL(f)" alt="" />
          <div class="file-name">{{ f.name }}</div>
          <el-button size="small" text type="danger" @click="removeFile(i)">×</el-button>
        </div>
      </div>

      <div class="actions">
        <el-button :disabled="files.length === 0" @click="clearAll">{{ t('batch.clearBtn') }}</el-button>
        <el-button
          type="primary"
          @click="runBatch"
          :loading="uploading"
          :disabled="files.length === 0"
        >
          {{ uploading ? t('batch.processingBtn', { count: files.length }) : t('batch.detectBtn', { count: files.length }) }}
        </el-button>
      </div>
    </div>

    <!-- 結果 -->
    <div v-if="results.length > 0" class="card">
      <div class="result-header">
        <div>
          <h3 style="margin: 0">{{ t('batch.resultTitle') }}</h3>
          <div style="margin-top: 6px">
            <el-tag>{{ t('batch.imagesCount', { count: results.length }) }}</el-tag>
            <el-tag type="success" style="margin-left: 6px">{{ t('batch.detectionsCount', { count: totalDetections }) }}</el-tag>
            <el-tag
              v-for="(c, cls) in aggregateSummary"
              :key="cls"
              type="info"
              style="margin-left: 6px"
            >
              {{ cls }}: {{ c }}
            </el-tag>
          </div>
        </div>
        <el-button type="primary" @click="downloadBatchPdf">
          <el-icon><Download /></el-icon>
          <span style="margin-left: 4px">{{ t('batch.pdfReportBtn') }}</span>
        </el-button>
      </div>

      <div class="table-scroll">
        <el-table :data="results" stripe size="small">
          <el-table-column prop="id" :label="t('batch.colId')" width="60" />
          <el-table-column :label="t('batch.colThumb')" width="80">
            <template #default="{ row }">
              <img :src="row.imageUrl" style="width: 60px; height: 45px; object-fit: cover; border-radius: 4px;" />
            </template>
          </el-table-column>
          <el-table-column prop="originalFilename" :label="t('batch.colFilename')" min-width="180" />
          <el-table-column prop="total" :label="t('batch.colTotal')" width="80" />
          <el-table-column :label="t('batch.colSummary')" width="240">
            <template #default="{ row }">
              <el-tag
                v-for="(c, cls) in row.summary"
                :key="cls"
                size="small"
                style="margin-right: 4px"
              >
                {{ cls }}:{{ c }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column :label="t('batch.colActions')" width="280">
            <template #default="{ row }">
              <el-button size="small" tag="a" :href="api.pdfUrl(row.id)" target="_blank">
                <el-icon><Download /></el-icon> PDF
              </el-button>
              <el-button size="small" tag="a" :href="api.annotatedUrl(row.id)" target="_blank">
                {{ t('batch.annotatedBtn') }}
              </el-button>
              <el-button
                size="small"
                @click="openInNewTab(`/share/${row.id}`)"
              >
                <el-icon><Share /></el-icon> {{ t('batch.shareBtn') }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <!-- エラー -->
    <div v-if="errors.length > 0" class="card error-card">
      <h3>{{ t('batch.errorsTitle', { count: errors.length }) }}</h3>
      <ul>
        <li v-for="(e, i) in errors" :key="i">
          <strong>{{ e.filename }}</strong>: {{ e.error }}
        </li>
      </ul>
    </div>
  </div>
</template>

<style scoped>
.title { margin: 0 0 4px 0; }
.subtitle { color: var(--text-secondary); margin: 0 0 24px 0; }

.drop-zone {
  border: 2px dashed #ccc;
  border-radius: 10px;
  padding: 36px;
  text-align: center;
  transition: all 0.2s;
  cursor: pointer;
}
.drop-zone.active {
  border-color: var(--accent);
  background: rgba(229, 62, 62, 0.04);
}
.drop-icon {
  font-size: 56px;
  color: var(--accent);
}
.drop-text { margin-top: 8px; font-size: 14px; }
.upload-label em { color: var(--accent); cursor: pointer; font-style: normal; }
.upload-tip { color: var(--text-secondary); font-size: 12px; margin-top: 6px; }

.file-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(120px, 1fr));
  gap: 12px;
  margin-top: 16px;
}
.file-tile {
  position: relative;
  background: #f5f5f5;
  border-radius: 6px;
  padding: 8px;
}
.file-tile img {
  width: 100%;
  aspect-ratio: 4/3;
  object-fit: cover;
  border-radius: 4px;
}
.file-name {
  font-size: 11px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  margin-top: 4px;
}

/* モバイル: タイル小さく、ドロップゾーン浅く */
@media (max-width: 767px) {
  .file-grid {
    grid-template-columns: repeat(auto-fill, minmax(90px, 1fr));
    gap: 8px;
  }
  .drop-zone {
    padding: 20px 12px;
  }
  .drop-icon {
    font-size: 40px;
  }
  .actions {
    flex-direction: column-reverse;
  }
  .actions .el-button {
    width: 100%;
  }
}

.actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 16px;
}

.result-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 16px;
  flex-wrap: wrap;
  gap: 12px;
}

.error-card {
  background: #fef2f2;
  border-color: #fecaca;
}
.error-card ul {
  font-size: 13px;
}
</style>
