import axios, { AxiosInstance } from 'axios'

/**
 * 后端 API 客户端。
 * dev: vite proxy 把 /api 转给 Spring Boot
 * prod: 部署时 nginx / 后端同域处理
 */
const client: AxiosInstance = axios.create({
  baseURL: '/api',
  timeout: 60_000,
})

// 请求拦截：自动注入 JWT
client.interceptors.request.use((config) => {
  const token = localStorage.getItem('strawberry_token')
  if (token && config.headers) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 全局错误拦截
client.interceptors.response.use(
  (resp) => resp,
  (err) => {
    const msg = err?.response?.data?.message || err.message || 'Network error'
    console.error('[API error]', msg, err?.response?.data)
    return Promise.reject(new Error(msg))
  }
)

// ---------- 类型定义 ----------

export interface Detection {
  class_id: number
  class_name: string
  class_name_jp: string
  confidence: number
  bbox: [number, number, number, number]
}

export interface DetectionResponse {
  id: number
  imageUrl: string
  originalFilename: string
  image_size: [number, number]
  total: number
  summary: Record<string, number>
  detections: Detection[]
  createdAt: string
}

export interface PageResponse<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

export interface HealthResponse {
  status: string
  backend: string
  aiService: string
}

// ---------- API ----------

export const api = {
  health(): Promise<HealthResponse> {
    return client.get<HealthResponse>('/v1/health').then((r) => r.data)
  },

  detect(file: File, conf = 0.25, iou = 0.45): Promise<DetectionResponse> {
    const form = new FormData()
    form.append('file', file)
    form.append('conf', String(conf))
    form.append('iou', String(iou))
    return client
      .post<DetectionResponse>('/v1/detect', form, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      .then((r) => r.data)
  },

  /**
   * 轻量实时检测 — 不持久化、不写库，仅转发到 AI 服务。
   * 配合 Camera.vue 每 1 秒抓一帧的场景使用。
   */
  detectQuick(blob: Blob, conf = 0.25, iou = 0.45): Promise<{
    image_size: [number, number]
    total: number
    summary: Record<string, number>
    detections: Detection[]
  }> {
    const form = new FormData()
    form.append('file', blob, 'frame.jpg')
    form.append('conf', String(conf))
    form.append('iou', String(iou))
    return client
      .post('/v1/detect/quick', form, {
        headers: { 'Content-Type': 'multipart/form-data' },
        timeout: 15_000,
      })
      .then((r) => r.data)
  },

  detectBatch(files: File[], conf = 0.25, iou = 0.45): Promise<{
    succeeded: number
    failed: number
    results: DetectionResponse[]
    errors: { filename: string; error: string }[]
  }> {
    const form = new FormData()
    files.forEach((f) => form.append('files', f))
    form.append('conf', String(conf))
    form.append('iou', String(iou))
    return client
      .post('/v1/detect/batch', form, {
        headers: { 'Content-Type': 'multipart/form-data' },
        timeout: 600_000,
      })
      .then((r) => r.data)
  },

  share(id: number): Promise<DetectionResponse> {
    return client.get<DetectionResponse>(`/v1/share/${id}`).then((r) => r.data)
  },

  pdfUrl(id: number): string {
    return `/api/v1/records/${id}/report.pdf`
  },

  annotatedUrl(id: number): string {
    return `/api/v1/records/${id}/annotated.png`
  },

  async batchPdf(ids: number[]): Promise<Blob> {
    const resp = await client.post(
      '/v1/records/batch-report.pdf',
      { ids },
      { responseType: 'blob' }
    )
    return resp.data
  },

  listRecords(page = 0, size = 20): Promise<PageResponse<DetectionResponse>> {
    return client
      .get<PageResponse<DetectionResponse>>('/v1/records', { params: { page, size } })
      .then((r) => r.data)
  },

  myRecords(page = 0, size = 20): Promise<PageResponse<DetectionResponse>> {
    return client
      .get<PageResponse<DetectionResponse>>('/v1/me/records', { params: { page, size } })
      .then((r) => r.data)
  },

  getRecord(id: number): Promise<DetectionResponse> {
    return client.get<DetectionResponse>(`/v1/records/${id}`).then((r) => r.data)
  },

  deleteRecord(id: number): Promise<void> {
    return client.delete(`/v1/records/${id}`).then(() => undefined)
  },

  async exportCsv(): Promise<Blob> {
    const resp = await client.get('/v1/records/export.csv', {
      responseType: 'blob',
    })
    return resp.data
  },
}
