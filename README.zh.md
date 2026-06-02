# 草莓检测 — 全栈 AI Web 应用

> 基于改进版 YOLOv8 的草莓四阶段成熟度自动检测系统，采用 Vue 3 + Spring Boot 3 + FastAPI 的生产级三层架构。

> [English](README.md) | [日本語](README.ja.md) | [简体中文](README.zh.md)

<p align="center">
  <img src="./docs/screenshots/hero.svg" alt="草莓检测 Hero" width="820">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/license-MIT-blue.svg" alt="License: MIT">
  <img src="https://img.shields.io/badge/Vue-3.5-42b883.svg" alt="Vue 3.5">
  <img src="https://img.shields.io/badge/Spring%20Boot-3.4-6db33f.svg" alt="Spring Boot 3.4">
  <img src="https://img.shields.io/badge/Python-3.10%2B-3776ab.svg" alt="Python 3.10+">
  <img src="https://img.shields.io/badge/YOLOv8-Ultralytics-ff6f61.svg" alt="YOLOv8">
  <img src="https://img.shields.io/badge/status-portfolio-orange.svg" alt="Status: Portfolio">
</p>

---

## 项目简介

**Strawberry Detection** 是一个全栈 Web 应用,能够从用户上传的图片中检测草莓的四个成熟阶段 —— Mature Stage (MS)、Fully Developed Stage (FDS)、Fruit Stage (FS)、Turning Stage (TS)。项目源自一项本科毕业研究中提出的改进型 YOLOv8 网络 (SYOLOv8 — Strawberry YOLOv8),为了用作作品集和客户演示,将其重构为面向 Web 的三层服务。

整体架构与领域解耦,只要替换 `ai-service/models/best.pt` 与类别标签,同一套 Vue + Spring Boot + FastAPI + YOLO 技术栈即可适配任意单一领域的物体检测任务(工业品质检、零售货架分析、医学影像等)。

**当前状态:** 作品集项目,端到端功能已全部跑通,作为一个完整系统协同运行。面向生产的强化(压测、密钥管理、可观测性)是下一步的自然延伸。

---

## 主要特性

- **单图检测** —— 上传 JPEG/PNG,2 秒内(CPU 推理)返回边界框、类别标签和每类计数。
- **批量处理** —— 一次最多上传 50 张图片,并下载合并的 PDF 报告。
- **统计看板** —— 按类别/按日期的检测数量图表化展示。
- **历史与检索** —— 历史检测记录分页展示,支持一键重新下载带框标注图。
- **公开分享链接** —— 一键生成无需登录的只读 `/share/:id` 链接。
- **PDF 与 CSV 导出** —— 单条 PDF、批量 PDF,以及 UTF-8 BOM 编码的 CSV(Excel 兼容、日文友好)。
- **JWT 身份认证** —— 基于 Spring Security + JJWT 提供注册 / 登录 / 个人信息接口。
- **管理员后台** —— 拥有 `ADMIN` 角色的账号可访问全局统计与用户列表。
- **OpenAPI / Swagger UI** —— 中日英三语并存的交互式 API 文档。
- **多语言界面** —— 通过 `vue-i18n` 支持简体中文 / 日文 / 英文切换。
- **Docker Compose** —— 一条命令启动包含 MySQL 在内的整套服务。

---

## 演示

| 路由 | 说明 |
| --- | --- |
| `/detect` | 单图上传,实时叠加 bbox |
| `/batch` | 多文件上传(最多 50 张),含进度与批量 PDF |
| `/dashboard` | 关键指标与类别分布图 |
| `/history` | 历史检测分页与 CSV 导出 |
| `/share/:id` | 公开只读结果页 |
| `/admin` | 管理员专属的全局统计与用户列表 |

截图清单见 [`docs/SCREENSHOTS.md`](./docs/SCREENSHOTS.md)。将 PNG 放入 `docs/screenshots/` 即可被本 README 引用。

```
![检测页](./docs/screenshots/detect.png)
![批量页](./docs/screenshots/batch.png)
![看板](./docs/screenshots/dashboard.png)
```

---

## 系统架构

```mermaid
flowchart LR
    User[用户浏览器]
    Front[前端<br/>Vue 3 + Vite + Element Plus<br/>:5173]
    Back[后端<br/>Spring Boot 3.4 + JPA + Security<br/>:8080/api]
    AI[AI 服务<br/>FastAPI + Ultralytics YOLOv8<br/>:8000]
    DB[(MySQL 8 / H2<br/>:3306)]
    FS[(本地存储<br/>uploads/)]

    User -- HTTPS --> Front
    Front -- REST + JWT --> Back
    Back -- multipart/form-data --> AI
    Back -- JDBC --> DB
    Back -- 读写 --> FS
    AI -- best.pt --> AI
```

**单次检测的请求流转:**

```
浏览器  ──(multipart 上传)──▶  Spring Boot /v1/detect
                                    │
                                    ├─ 落盘到 storage/uploads/
                                    ├─ 转发 multipart 给 FastAPI /detect
                                    │      │
                                    │      └─ Ultralytics YOLOv8 推理 (best.pt)
                                    │
                                    ├─ 通过 JPA 持久化 DetectionRecord
                                    └─ 返回 DetectionResponse(JSON)
```

每一层职责单一:前端只负责呈现,Spring Boot 负责持久化 / 鉴权 / 报告,FastAPI 是无状态的推理服务。

---

## 技术栈

### 前端 (`/frontend`)

| 库 | 版本 |
| --- | --- |
| Vue | 3.5 |
| Vite | 6.0 |
| TypeScript | 5.7 |
| Element Plus | 2.9 |
| Pinia | 2.3 |
| Vue Router | 4.5 |
| vue-i18n | 10.0 |
| Axios | 1.7 |

### 后端 (`/backend`)

| 库 | 版本 |
| --- | --- |
| Spring Boot | 3.4.1 |
| Java | 17 |
| Spring Data JPA | 内置 |
| Spring Security + JJWT | 0.12.6 |
| Spring WebFlux(用作调 FastAPI 的 HTTP 客户端) | 内置 |
| Springdoc OpenAPI | 2.7.0 |
| iText Core | 9.0.0 |
| MySQL Connector / H2 | runtime |
| Lombok | provided |

### AI 服务 (`/ai-service`)

| 库 | 版本 |
| --- | --- |
| FastAPI | 0.115.6 |
| Uvicorn | 0.34.0 |
| Ultralytics | 8.3.55 |
| Pillow | 11.1.0 |
| OpenCV (headless) | 4.10.0 |
| NumPy | 1.26.4 |
| Pydantic | 2.10.4 |

### 基础设施

- Docker Compose(`docker-compose.yml`)
- MySQL 8(或零配置开发用的 H2 文件库)
- Nginx(生产环境前端静态资源)

---

## 快速上手

### 前置条件

| 工具 | 最低版本 | 备注 |
| --- | --- | --- |
| Node.js | 18.x | 推荐 20.x |
| Java | 17 | 已用 OpenJDK 17 测试 |
| Python | 3.10 | 3.11 也可 |
| Docker Desktop | 最新 | 仅 Compose 路径需要 |
| Maven | 内置 `mvnw` | 系统无需另装 |

此外需将 YOLOv8 权重文件放在 `ai-service/models/best.pt`。仓库**不包含**权重,详见 [AI 模型说明](#ai-模型说明)。

### Docker Compose 一键启动

```bash
# 1. 放置 YOLO 权重
cp /path/to/best.pt ai-service/models/best.pt

# 2. 启动整套服务
docker compose up -d

# 3. 跟踪日志(可选)
docker compose logs -f
```

启动完成后访问:

- 前端: <http://localhost:5173>
- 后端 API: <http://localhost:8080/api/v1/health>
- AI 服务: <http://localhost:8000/docs>
- Swagger UI: <http://localhost:8080/api/swagger-ui.html>
- MySQL: `localhost:3306`(用户 `appuser`,密码 `apppass`)

### 手动启动(推荐开发模式)

三个终端,每层一个,均带热重载。

**终端 1 —— AI 服务**

```bash
cd ai-service
python -m venv venv
# Windows
venv\Scripts\activate
# macOS / Linux
source venv/bin/activate

pip install -r requirements.txt
cp /path/to/best.pt models/best.pt

uvicorn app.main:app --reload --port 8000
```

**终端 2 —— 后端**

```bash
cd backend
# Windows
mvnw.cmd spring-boot:run
# macOS / Linux
./mvnw spring-boot:run
```

默认使用 H2 嵌入式数据库(`backend/data/strawberry.mv.db`)。如需切到 MySQL,编辑 `backend/src/main/resources/application.yml`。

**终端 3 —— 前端**

```bash
cd frontend
npm install
npm run dev
```

打开 <http://localhost:5173>,在 **Detect** 页上传图片即可。

### 用 `curl` 做冒烟测试

```bash
# 1. 健康检查
curl http://localhost:8080/api/v1/health

# 2. 匿名检测(无需 JWT)
curl -F "file=@./sample.jpg" \
     -F "conf=0.25" -F "iou=0.45" \
     http://localhost:8080/api/v1/detect

# 3. 注册 + 登录
curl -X POST http://localhost:8080/api/v1/auth/register \
     -H "Content-Type: application/json" \
     -d '{"username":"demo","password":"demo1234"}'

curl -X POST http://localhost:8080/api/v1/auth/login \
     -H "Content-Type: application/json" \
     -d '{"username":"demo","password":"demo1234"}'
# -> {"token":"...","user":{...}}

# 4. 鉴权后查询自己的历史
curl -H "Authorization: Bearer <token>" \
     http://localhost:8080/api/v1/me/records
```

---

## API 文档

后端启动后,Swagger UI 挂载在 `/api/swagger-ui.html`。所有接口统一以 `/v1` 作版本前缀。

### 检测相关

| 方法 | 路径 | 鉴权 | 描述 |
| --- | --- | --- | --- |
| GET | `/v1/health` | 无 | 后端 + AI 服务健康检查 |
| POST | `/v1/detect` | 可选 | 单图检测 |
| POST | `/v1/detect/batch` | 可选 | 多图检测 |
| GET | `/v1/records` | 无 | 全局历史分页 |
| GET | `/v1/me/records` | 必填 | 当前用户的历史 |
| GET | `/v1/records/{id}` | 无 | 单条记录详情 |
| DELETE | `/v1/records/{id}` | 无 | 删除一条记录 |
| GET | `/v1/share/{id}` | 无 | 公开只读分享 |
| GET | `/v1/records/{id}/report.pdf` | 无 | 单条 PDF 报告 |
| POST | `/v1/records/batch-report.pdf` | 无 | 批量 PDF(请求体 `{"ids":[...]}`) |
| GET | `/v1/records/{id}/annotated.png` | 无 | 重新生成标注 PNG |
| GET | `/v1/records/export.csv` | 可选 | UTF-8 BOM CSV 导出 |

### 鉴权相关

| 方法 | 路径 | 描述 |
| --- | --- | --- |
| POST | `/v1/auth/register` | 新建账号并返回 JWT |
| POST | `/v1/auth/login` | 用户名 + 密码登录,返回 JWT |
| GET | `/v1/auth/me` | 查看当前 JWT 信息 |

### 管理员相关

| 方法 | 路径 | 描述 |
| --- | --- | --- |
| GET | `/v1/admin/stats` | 全局统计与最近记录 |
| GET | `/v1/admin/users` | 用户列表(仅 ADMIN 可访问) |

### AI 服务(内部)

通常只在 Docker 内网访问,但开发时可直连。

| 方法 | 路径 | 描述 |
| --- | --- | --- |
| GET | `/health` | 轻量就绪检查 |
| POST | `/detect` | 推理,返回 JSON |
| POST | `/annotate` | 推理,返回带框 PNG |
| GET | `/docs` | FastAPI 自动文档 |

---

## 项目目录

```
D:/Project/
├── frontend/                         # Vue 3 + Vite + Element Plus
│   ├── src/
│   │   ├── App.vue
│   │   ├── main.ts
│   │   ├── api/                      # axios 客户端
│   │   ├── router/
│   │   ├── stores/                   # Pinia
│   │   ├── i18n/                     # ja / en / zh
│   │   ├── components/
│   │   │   └── DetectionCanvas.vue
│   │   ├── views/
│   │   │   ├── Detect.vue
│   │   │   ├── Batch.vue
│   │   │   ├── Dashboard.vue
│   │   │   ├── History.vue
│   │   │   ├── Share.vue
│   │   │   ├── Admin.vue
│   │   │   ├── Login.vue
│   │   │   ├── Register.vue
│   │   │   ├── Settings.vue
│   │   │   ├── Notices.vue
│   │   │   ├── Faq.vue
│   │   │   ├── Terms.vue
│   │   │   ├── Privacy.vue
│   │   │   └── About.vue
│   │   ├── styles/
│   │   └── utils/
│   ├── public/
│   ├── index.html
│   ├── nginx.conf                    # 生产 Nginx
│   ├── package.json
│   ├── vite.config.ts
│   ├── tsconfig.json
│   └── Dockerfile
│
├── backend/                          # Spring Boot 3.4
│   ├── src/main/java/com/strawberry/detection/
│   │   ├── DetectionApplication.java
│   │   ├── controller/
│   │   │   ├── DetectionController.java
│   │   │   ├── AuthController.java
│   │   │   └── AdminController.java
│   │   ├── service/
│   │   │   ├── DetectionService.java
│   │   │   ├── AiServiceClient.java
│   │   │   ├── StorageService.java
│   │   │   ├── PdfReportService.java
│   │   │   └── AuthService.java
│   │   ├── entity/
│   │   ├── repository/
│   │   ├── dto/
│   │   ├── security/
│   │   └── config/
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── application-docker.yml
│   ├── pom.xml
│   └── Dockerfile
│
├── ai-service/                       # FastAPI + YOLOv8
│   ├── app/
│   │   ├── main.py
│   │   └── yolo_runner.py
│   ├── models/
│   │   └── best.pt
│   ├── requirements.txt
│   └── Dockerfile
│
├── storage/uploads/
├── docs/
│   └── SCREENSHOTS.md
├── docker-compose.yml
├── QUICKSTART.md
└── README.md
```

---

## AI 模型说明

### 网络结构

预期搭配的权重沿用毕业研究中的 SYOLOv8(Strawberry-YOLOv8)体系,以 Ultralytics YOLOv8-s 为骨架,叠加四个模块:

- **目标定向数据增强 (DA)。** 对样本稀少的 Fruit Stage (FS) 使用离线 Copy-Paste 扩充;对几何上易扩充的 Mature (MS) 与 Turning (TS) 采用旋转、水平翻转、高斯噪声(σ=8)组合。
- **Coordinate Attention (CA)。** 出自 CVPR 2021 *Coordinate Attention for Efficient Mobile Network Design*,注入主干以保留方向相关的位置信息,帮助分辨相邻草莓。
- **Color Differential Attention (CDfA)。** 简化的双分支结构,以 R/G 通道比的局部方差作为色差代理,经 1×1 卷积升维并 Sigmoid 后注入 P3 / P4 / P5,放大 FS 与 TS 之间的红度梯度。
- **CB-Focal Loss。** Class-Balanced Focal Loss(β=0.999,γ=1.5),配合 λ=0.3 平衡四类不均衡,收敛更稳。

### 数据集

| 项目 | 数值 |
| --- | --- |
| 图片数 | 646(Kaggle 512 + GitHub firc-dataset 134) |
| 标注总数 | 2,403 框 |
| 类别数 | 4(MS / FDS / FS / TS) |
| 划分(Seed 20260509) | 8:1:1(训练 517 / 验证 65 / 测试 64) |
| 测试集框数 | 239(MS 52 / FDS 124 / FS 32 / TS 31) |
| 标注格式 | YOLO TXT |

训练集通过 v4a 增强流水线在离线扩充到 **900 张 / 2,590 框**(原图 517 + 合成 383)。

### 训练参数

- Optimizer: AdamW(Ultralytics auto)
- Learning rate: 0.00125(auto)
- Epochs: 100
- Batch size: 8
- 图像尺寸: 640
- 硬件: AMD Ryzen 7 8845HS CPU(无 GPU)

```bash
yolo detect train \
     model=yolov8s.pt \
     data=configs/dataset_v3_final.yaml \
     name=v8_gen2_v3 \
     batch=8 epochs=100
```

### 性能(测试集 64 张 / 239 框)

由于测试集规模较小,两套口径数值有差异,这里都列出来:

| 评估口径 | mAP@0.5 | 备注 |
| --- | --- | --- |
| Ultralytics COCO 101 点 | **0.781** | 部署侧主指标 |
| Pascal VOC 11 点 | 0.765 | 学术对照 |

最终 R1 配置(简化 CDfA + CA + λ-CB-Focal)分类别 mAP@0.5(Ultralytics 口径):

| 类别 | mAP@0.5 | 框数 |
| --- | --- | --- |
| MS | 0.811 | 52 |
| FDS | 0.764 | 124 |
| FS | 0.738 | 32 |
| TS | 0.812 | 31 |

640×640 单张图片的 CPU 端到端推理耗时约 600〜1,200 ms,稳定低于本演示 2 秒的目标预算。

> 原始 `best.pt` 归属毕业研究仓库,本仓库不附带。若需复现或使用,请自行训练或联系作者获取访问权限。

---

## 部署

### 单机 Docker Compose

附带的 `docker-compose.yml` 适用于单台 VPS(CPU 推理 4 GB 内存即可)。配合反向代理(Nginx / Caddy / Traefik)的拓扑:

```
HTTPS → 反向代理 → frontend:80
                  → backend:8080/api
                  (内网)→ ai-service:8000
                  (内网)→ mysql:3306
```

### 分离部署

| 层 | 推荐宿主 |
| --- | --- |
| 前端(静态构建) | Vercel / Netlify / Cloudflare Pages |
| 后端(Spring Boot) | Railway / Render / Fly.io / EC2 |
| AI 服务(FastAPI + YOLO) | Railway(CPU)或 GPU VPS |
| 数据库 | PlanetScale / Neon(PG 系) / 托管 MySQL |

通过环境变量设置 `AI_SERVICE_URL`、`SPRING_DATASOURCE_*`、`JWT_SECRET`、`UPLOAD_DIR`。CORS 白名单在 `application.yml` 中维护。

### 自建运维

最简 `systemd` 方案由 `ai-service.service`、`backend.service`、`nginx.service` 三个 unit 组成。前端用 `npm run build` 出包后由 Nginx 静态托管,SPA fallback 规则见 `frontend/nginx.conf`。

---

## Roadmap

- [ ] 将匿名检测改为按 IP 限流
- [ ] 上传文件从本地磁盘改为 S3 兼容对象存储
- [ ] 增加 OAuth2 社交登录(Google / GitHub)
- [ ] 给批量接口加 WebSocket 进度推送
- [ ] 引入 Testcontainers 做集成测试
- [ ] 配置 GitHub Actions CI(Maven + Vitest + pytest)
- [ ] 提供 GPU 版 AI 服务镜像(CUDA 12)
- [ ] PyTorch → ONNX → ONNX Runtime 加速 CPU 推理
- [ ] 国际化全量统一(当前 ja > en > zh)

---

## 贡献

这是个人作品集仓库,但欢迎 Bug 报告与小型 PR。新模型头部、前端框架替换等较大改动请先开 Issue 沟通范围。

```bash
git clone https://github.com/xia4243/strawberry-detection.git
cd strawberry-detection
git checkout -b feature/your-idea
# 改完跑三层冒烟测试
git push origin feature/your-idea
```

---

## 许可证

本项目以 **MIT License** 发布,完整文本见 [`LICENSE`](./LICENSE)。

YOLOv8 权重与第三方数据集各自保留原许可证,详见对应说明。

---

## 致谢

- **Ultralytics YOLOv8** — <https://github.com/ultralytics/ultralytics>
- **Coordinate Attention** — Hou Q., Zhou D., Feng J. *Coordinate Attention for Efficient Mobile Network Design.* CVPR 2021.
- **Class-Balanced Loss** — Cui Y. 等. *Class-Balanced Loss Based on Effective Number of Samples.* CVPR 2019.
- **Focal Loss** — Lin T-Y. 等. *Focal Loss for Dense Object Detection.* ICCV 2017.
- **Kaggle strawberry-disease 数据集**、**firc-dataset (GitHub)** —— 训练影像来源。
- **Vue.js**、**Spring Boot**、**FastAPI**、**Element Plus** 各社区。

---

## 联系作者

**全栈工程师 | Vue + Spring Boot + AI | 日语 N2 | 承接日本 B2B 项目**

擅长把现代前端与实用的计算机视觉后端结合,做中小规模 Web 应用的设计与实现。能用日语(JLPT N2)、英语、中文沟通,目前主要承接日本市场的 B2B 案件 —— PoC 验证、MVP 交付、既有系统对接均可。

- GitHub: `https://github.com/xia4243`
- LinkedIn: `https://www.linkedin.com/in/xia4243`
- 邮箱: `xia4243@example.com`

来信请用一句话描述项目背景与大致时间窗口,我会在 1 个工作日内回复。
