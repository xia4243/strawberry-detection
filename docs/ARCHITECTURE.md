# Architecture / アーキテクチャ

> 技术架构详解 · 给 B2B 客户演示 / 给开发者上手 / 给 reviewer 评估的一份完整设计文档
> Comprehensive technical architecture for client demos, developer onboarding, and reviewer assessment.

---

## 1. 概览 / Overview

**Strawberry Detection** 是一个**三层分离**的 AI 检测全栈应用：

```mermaid
graph LR
    Browser[Browser / PWA]
    NG[Nginx<br/>:80/:443]
    BE[Spring Boot<br/>:8080/api]
    AI[FastAPI + YOLOv8<br/>:8000]
    DB[(MySQL 8 / H2)]
    FS[(Local FS<br/>uploads/)]

    Browser -- HTTPS --> NG
    NG -- static SPA --> Browser
    NG -- /api/* proxy --> BE
    BE -- REST multipart --> AI
    BE -- JDBC --> DB
    BE -- read/write --> FS
```

**分离的目的**：
- 每层独立可扩展（AI 推理慢就横向 scale FastAPI；用户多就 scale Spring Boot；前端是静态 CDN 化）
- 每层独立技术选型（前端 TS、业务 Java、AI Python，各取所长）
- 每层独立 deploy（Vercel + Railway + 自有 GPU 主机的组合可行）

---

## 2. 各层职责 / Layer Responsibilities

### 2.1 Frontend Tier — Vue 3 + Vite + Element Plus

| 职责 | 说明 |
|---|---|
| UI 渲染 | 所有用户可见界面 |
| 表单 / 输入验证 | 前端先验证，减少无效后端调用 |
| 状态管理 | Pinia (auth / theme) |
| 路由 | vue-router 4 (SPA, history mode) |
| 国际化 | vue-i18n 10 (ja/zh/en) |
| 离线 / PWA | vite-plugin-pwa + Workbox |
| 通信 | axios with JWT interceptor |

**不做**：业务逻辑（一律走后端）、数据持久化（一律走后端）、模型推理（一律走 AI 层）

### 2.2 Backend Tier — Spring Boot 3 + JPA

| 职责 | 说明 |
|---|---|
| 用户认证 | JWT (Spring Security + JJWT 0.12) |
| 业务逻辑 | DetectionService / AuthService |
| 数据持久化 | DetectionRecord / User entities |
| 文件存储 | 上传图片落本地（生产可换 S3） |
| AI 服务编排 | WebClient → FastAPI |
| 报告生成 | iText 9 → PDF |
| API 文档 | springdoc-openapi 2.7 |
| 跨域 / 安全 | CORS + CSRF (disable for stateless JWT) |

### 2.3 AI Tier — FastAPI + Ultralytics YOLOv8

| 职责 | 说明 |
|---|---|
| 模型加载 | 进程启动时 lazy load `best.pt` |
| 推理 | `/detect` (返回 JSON) + `/annotate` (返回 PNG) + `/detect/quick`（不持久化版本，Backend 调用）|
| 无状态 | 不存任何数据，重启零代价 |
| 可扩展 | 模型热切换、多模型路由（未来）|

---

## 3. 数据流 / Data Flow

### 3.1 单图检测（认证）

```
User clicks "Upload"
  → frontend FormData (file, conf, iou)
  → POST /api/v1/detect (Authorization: Bearer <JWT>)
  → Backend:
      ├─ Spring Security → JwtAuthFilter → extract userId
      ├─ StorageService.store(file) → save to ./storage/uploads/2026-05-28/uuid.jpg
      ├─ AiServiceClient.detect(bytes) → POST FastAPI /detect (multipart)
      │   → AI:
      │      ├─ YoloRunner.detect() → YOLOv8 inference
      │      └─ return JSON {detections, summary, image_size, total}
      ├─ JPA save DetectionRecord (with userId)
      └─ return DetectionResponse DTO to frontend
  → Frontend:
      ├─ render bboxes on Canvas
      └─ ElMessage success
```

### 3.2 实时摄像头（无认证、无持久化）

```
Browser navigator.mediaDevices.getUserMedia
  → <video> element shows live feed
  → setInterval every 1000ms:
      canvas.toBlob() → POST /api/v1/detect/quick
        → Backend: 直接 forward 到 FastAPI（不存盘、不写库）
        → return JSON
      → overlay canvas redraws bboxes
      → 更新 FPS / latency stats
```

### 3.3 PDF 报告生成

```
User clicks "PDF" button
  → GET /api/v1/records/:id/report.pdf
  → Backend:
      ├─ Read DetectionRecord + image bytes from storage
      ├─ iText: build A4 PDF
      │   ├─ Header (title + timestamp)
      │   ├─ Metadata table (ID, filename, size, threshold)
      │   ├─ Summary table (per-class counts)
      │   ├─ Embedded original image
      │   └─ Detections table (top 20)
      └─ stream bytes as application/pdf
```

---

## 4. 认证 / Authentication

### JWT 流程

```
Register/Login
  → Backend creates / verifies user
  → Generates JWT (HS384 signed)
     payload: { sub: username, userId, role, iat, exp }
  → Returns { token, tokenType, expiresInSec, user }

Subsequent requests
  → Frontend axios interceptor: Authorization: Bearer <token>
  → Backend JwtAuthFilter:
     ├─ extract token from header
     ├─ verify signature + not expired
     ├─ lookup User by username
     └─ set SecurityContext authentication
  → @PreAuthorize / role check on controller
```

### 角色

- `USER` — 一般用户。可上传、看自己历史、用 PDF/CSV
- `ADMIN` — 管理员。可访问 `/v1/admin/*` 端点 + Admin 画面

### 第一个用户自动 ADMIN

`AdminBootstrap` (CommandLineRunner) 在启动时检查：
- 如果**没有任何 ADMIN**，把最早的用户（id 最小）升为 ADMIN
- 防止部署后 admin 画面无人可访问

---

## 5. 部署拓扑 / Deployment Topology

### 开发期（本地）

```
┌─────────────────────────────────────┐
│  Local Machine                       │
│  ├─ npm run dev    (Vite :5173)     │
│  ├─ mvnw boot:run  (Spring :8080)   │
│  ├─ uvicorn        (FastAPI :8000)  │
│  └─ H2 file        (./data/*.mv.db) │
└─────────────────────────────────────┘
```

### 生产期（单机 Docker Compose）

```
┌─────────────────────────────────────────┐
│  Single Server (e.g., Hetzner CPX21)     │
│                                          │
│  ┌─────────────────────────────────┐    │
│  │  Docker Compose Network         │    │
│  │  ┌──────┐  ┌──────┐  ┌──────┐   │    │
│  │  │ FE   │  │ BE   │  │  AI  │   │    │
│  │  │ :80  │  │ :8080│  │ :8000│   │    │
│  │  └──────┘  └──────┘  └──────┘   │    │
│  │     ↓        ↓ ↓                │    │
│  │           ┌───────┐             │    │
│  │           │ MySQL │             │    │
│  │           └───────┘             │    │
│  └─────────────────────────────────┘    │
└─────────────────────────────────────────┘
       ↑
   HTTPS via Caddy / Nginx reverse proxy
```

### 云原生（按服务拆分）

```
Vercel / Netlify  ←  Frontend (static)
Railway / Render  ←  Backend Spring Boot
RunPod / Vast.ai  ←  AI service (GPU-enabled)
PlanetScale / Aiven  ←  MySQL
S3 / R2  ←  File storage
```

---

## 6. 安全 / Security

| 层 | 措施 |
|---|---|
| **传输** | HTTPS（生产必须）/ HSTS / TLS 1.2+ |
| **认证** | JWT HS384 / Bearer 头 / 7 日过期 |
| **密码** | BCrypt cost 10 / **绝不明文存储** |
| **CORS** | 显式 allowed-origins 列表（逗号分隔字符串）|
| **响应 DTO** | 不返回 passwordHash（用 UserInfo DTO 屏蔽）|
| **输入验证** | Spring Validation + Vue 表单 |
| **CSRF** | 显式 disable（无 cookie / stateless） |
| **上传大小** | 20 MB / 单文件，50 张 / 批量 |
| **未来** | rate limiting (bucket4j) / WAF (Cloudflare) |

---

## 7. 监控 / Observability

- **Spring Boot Actuator** 已启用 `/actuator/health`
- **AI 健康检查** `GET /health` 返回 `{status, model_loaded}`
- **前端实时显示** API + AI 健康标签（顶栏右上）
- **未来**: Prometheus metrics + Grafana dashboard

---

## 8. 扩展性 / Scalability

### 水平扩展点

| 组件 | 扩展方法 |
|---|---|
| Backend (Spring) | 多副本 + LB（无状态 JWT 已是天然友好）|
| AI Service | 多副本 + LB（**每副本独占 GPU**） |
| MySQL | Primary-Replica 读写分离 |
| Storage | S3 + CDN（替换本地文件系统）|
| Frontend | CDN 静态分发 |

### 垂直瓶颈

- **YOLO 推理是 CPU 瓶颈**（CPU 单 frame 80-200ms / GPU < 20ms）
- 给客户做生产部署时，**GPU 主机或推理服务器**是首选

---

## 9. 已知限制 / Known Limitations

1. **H2 file mode**：仅 dev 用。生产必须迁 MySQL。
2. **本地文件存储**：单机 OK，多副本必须换 S3 / 共享卷。
3. **AI 串行**：单 FastAPI 实例同时一个推理。并发用户多时需要副本。
4. **无 rate limiting**：恶意刷可拖垮服务。
5. **CPU YOLO**：实时摄像头限 1 FPS 左右。GPU 可到 30 FPS。
6. **Mobile PWA SW**：iOS 16+ 支持但有 cookie 限制。

---

## 10. 后续路线图 / Roadmap

- [ ] Rate limiting (bucket4j)
- [ ] Prometheus + Grafana
- [ ] S3 / MinIO storage backend
- [ ] Redis for token blacklist (logout)
- [ ] Kubernetes Helm chart
- [ ] GPU 推理 sidecar
- [ ] WebSocket 真双向流（替换轮询）
- [ ] 模型 A/B test 路由
- [ ] 多语言全 view 覆盖
- [ ] E2E test (Playwright)
- [ ] Sentry 错误追踪

---

## 关于这份文档 / About This Document

这份 ARCHITECTURE.md 是给：

1. **客户演示** — 展示项目的工程严谨度
2. **新开发者** — 5 分钟读懂项目结构
3. **代码评审** — 知道每个设计决策的理由
4. **未来的自己** — 6 个月后回来知道为什么这样写

最后更新：2026-05-28
