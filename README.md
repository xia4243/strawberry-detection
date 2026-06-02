# Strawberry Detection — Full-Stack AI Web Application

> Multi-stage strawberry ripeness detection powered by an improved YOLOv8 backbone, delivered as a production-style Vue 3 + Spring Boot 3 + FastAPI web application.

> [English](README.md) | [日本語](README.ja.md) | [简体中文](README.zh.md)

<p align="center">
  <!-- Replace with hosted GIF / hero image once available -->
  <img src="./docs/screenshots/hero.svg" alt="Strawberry Detection — Hero" width="820">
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

## Overview

**Strawberry Detection** is a full-stack web application that detects strawberries at four ripeness stages — Mature Stage (MS), Fully Developed Stage (FDS), Fruit Stage (FS), and Turning Stage (TS) — from user-uploaded images. It originated from an undergraduate research project on an improved YOLOv8 architecture (SYOLOv8 — Strawberry YOLOv8) and was rebuilt as a three-tier web service for portfolio and client-demo use.

The system is intentionally generic: the same Vue + Spring Boot + FastAPI + YOLO stack can be adapted to any single-domain object-detection task (defect inspection, retail shelf analysis, medical imaging, etc.) by swapping the model weights and class labels.

**Status:** Portfolio project, functional end-to-end. All APIs and screens work as a cohesive system; production hardening (load testing, secrets management, observability) is the natural next step.

---

## Features

- **Single-image detection** — upload a JPEG/PNG, get bounding boxes, class labels, and per-class summary in under two seconds (CPU inference).
- **Batch processing** — upload up to 50 images at once and download a consolidated PDF report.
- **Aggregated dashboard** — running counts across detections (per class, per day) with charts.
- **History & search** — paginated list of past detections, filterable, with one-click re-download of the annotated image.
- **Public share links** — generate a read-only `/share/:id` URL that does not require authentication.
- **PDF & CSV export** — single-record PDF, batch PDF, and UTF-8 BOM CSV (Excel-ready, Japanese-safe).
- **JWT authentication** — register / login / `me` endpoints with Spring Security + JJWT.
- **Admin panel** — global stats and user list for accounts with the `ADMIN` role.
- **OpenAPI / Swagger UI** — interactive API documentation in English and Japanese.
- **Multi-language UI** — `vue-i18n` powers the Japanese / English / Chinese front-end.
- **Docker Compose** — single command spins up the whole stack with MySQL.

---

## Demo

| View | Description |
| --- | --- |
| `/detect` | Single-image upload with live bbox overlay. |
| `/batch` | Multi-file upload (max 50) with progress and batch PDF report. |
| `/dashboard` | Aggregated KPIs and per-class distribution charts. |
| `/history` | Paginated past detections, CSV export. |
| `/share/:id` | Public read-only result page. |
| `/admin` | Admin-only global statistics and user list. |

Screenshots are tracked in [`docs/SCREENSHOTS.md`](./docs/SCREENSHOTS.md). Drop the actual PNGs into `docs/screenshots/` and the README will pick them up automatically.

```
![Detect Page](./docs/screenshots/detect.png)
![Batch Page](./docs/screenshots/batch.png)
![Dashboard](./docs/screenshots/dashboard.png)
```

---

## Architecture

```mermaid
flowchart LR
    User[User Browser]
    Front[Frontend<br/>Vue 3 + Vite + Element Plus<br/>:5173]
    Back[Backend<br/>Spring Boot 3.4 + JPA + Security<br/>:8080/api]
    AI[AI Service<br/>FastAPI + Ultralytics YOLOv8<br/>:8000]
    DB[(MySQL 8 / H2<br/>:3306)]
    FS[(Local Storage<br/>uploads/)]

    User -- HTTPS --> Front
    Front -- REST + JWT --> Back
    Back -- multipart/form-data --> AI
    Back -- JDBC --> DB
    Back -- read/write --> FS
    AI -- best.pt --> AI
```

**Request flow for a detection:**

```
Browser  ──(multipart upload)──▶  Spring Boot /v1/detect
                                       │
                                       ├─ store file in storage/uploads/
                                       ├─ proxy multipart to FastAPI /detect
                                       │      │
                                       │      └─ Ultralytics YOLOv8 inference (best.pt)
                                       │
                                       ├─ persist DetectionRecord (JPA)
                                       └─ return DetectionResponse JSON
```

Each tier owns a single concern: the frontend is purely presentational, Spring Boot handles persistence + auth + reporting, and FastAPI is a stateless model server.

---

## Tech Stack

### Frontend (`/frontend`)

| Library | Version |
| --- | --- |
| Vue | 3.5 |
| Vite | 6.0 |
| TypeScript | 5.7 |
| Element Plus | 2.9 |
| Pinia | 2.3 |
| Vue Router | 4.5 |
| vue-i18n | 10.0 |
| Axios | 1.7 |

### Backend (`/backend`)

| Library | Version |
| --- | --- |
| Spring Boot | 3.4.1 |
| Java | 17 |
| Spring Data JPA | bundled |
| Spring Security + JJWT | 0.12.6 |
| Spring WebFlux (used as HTTP client to FastAPI) | bundled |
| Springdoc OpenAPI | 2.7.0 |
| iText Core | 9.0.0 |
| MySQL Connector / H2 | runtime |
| Lombok | provided |

### AI Service (`/ai-service`)

| Library | Version |
| --- | --- |
| FastAPI | 0.115.6 |
| Uvicorn | 0.34.0 |
| Ultralytics | 8.3.55 |
| Pillow | 11.1.0 |
| OpenCV (headless) | 4.10.0 |
| NumPy | 1.26.4 |
| Pydantic | 2.10.4 |

### Infrastructure

- Docker Compose (`docker-compose.yml`)
- MySQL 8 (or H2 file-based for zero-config dev)
- Nginx (frontend production build)

---

## Getting Started

### Prerequisites

| Tool | Minimum | Notes |
| --- | --- | --- |
| Node.js | 18.x | 20.x recommended |
| Java | 17 | Tested with OpenJDK 17 |
| Python | 3.10 | 3.11 also works |
| Docker Desktop | latest | optional, for Compose path |
| Maven | bundled `mvnw` | no system Maven needed |

You will also need a YOLOv8 weights file at `ai-service/models/best.pt`. The repository does **not** ship the weights. See [AI Model Details](#ai-model-details) for what the bundled model expects.

### Quick Start — Docker Compose

```bash
# 1. drop your YOLO weights in place
cp /path/to/best.pt ai-service/models/best.pt

# 2. boot the whole stack
docker compose up -d

# 3. tail logs (optional)
docker compose logs -f
```

Then open:

- Frontend: <http://localhost:5173>
- Backend API: <http://localhost:8080/api/v1/health>
- AI Service: <http://localhost:8000/docs>
- Swagger UI: <http://localhost:8080/api/swagger-ui.html>
- MySQL: `localhost:3306` (user `appuser`, password `apppass`)

### Quick Start — Manual (recommended for development)

Three terminals, one per tier. Hot reload everywhere.

**Terminal 1 — AI Service**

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

**Terminal 2 — Backend**

```bash
cd backend
# Windows
mvnw.cmd spring-boot:run
# macOS / Linux
./mvnw spring-boot:run
```

By default this uses an embedded H2 database (`backend/data/strawberry.mv.db`). To use MySQL, edit `backend/src/main/resources/application.yml`.

**Terminal 3 — Frontend**

```bash
cd frontend
npm install
npm run dev
```

Browse to <http://localhost:5173> and upload an image to the **Detect** page.

### Smoke test with `curl`

```bash
# 1. health check
curl http://localhost:8080/api/v1/health

# 2. anonymous detection (no JWT required)
curl -F "file=@./sample.jpg" \
     -F "conf=0.25" -F "iou=0.45" \
     http://localhost:8080/api/v1/detect

# 3. register + login
curl -X POST http://localhost:8080/api/v1/auth/register \
     -H "Content-Type: application/json" \
     -d '{"username":"demo","password":"demo1234"}'

curl -X POST http://localhost:8080/api/v1/auth/login \
     -H "Content-Type: application/json" \
     -d '{"username":"demo","password":"demo1234"}'
# -> {"token":"...","user":{...}}

# 4. authenticated history
curl -H "Authorization: Bearer <token>" \
     http://localhost:8080/api/v1/me/records
```

---

## API Documentation

Interactive Swagger UI is mounted at `/api/swagger-ui.html` once the backend is running. All endpoints are versioned under `/v1`.

### Detection

| Method | Path | Auth | Description |
| --- | --- | --- | --- |
| GET | `/v1/health` | no | Backend + AI service health probe |
| POST | `/v1/detect` | optional | Single-image detection |
| POST | `/v1/detect/batch` | optional | Multi-image detection |
| GET | `/v1/records` | no | Paginated global history |
| GET | `/v1/me/records` | yes | Paginated history for the current user |
| GET | `/v1/records/{id}` | no | Single record detail |
| DELETE | `/v1/records/{id}` | no | Delete a record |
| GET | `/v1/share/{id}` | no | Public read-only share view |
| GET | `/v1/records/{id}/report.pdf` | no | Single-record PDF report |
| POST | `/v1/records/batch-report.pdf` | no | Batch PDF report (body: `{"ids":[...]}`) |
| GET | `/v1/records/{id}/annotated.png` | no | Re-render annotated PNG |
| GET | `/v1/records/export.csv` | optional | UTF-8 BOM CSV export |

### Authentication

| Method | Path | Description |
| --- | --- | --- |
| POST | `/v1/auth/register` | Create a new account, returns JWT |
| POST | `/v1/auth/login` | Username + password, returns JWT |
| GET | `/v1/auth/me` | Inspect the current JWT |

### Admin

| Method | Path | Description |
| --- | --- | --- |
| GET | `/v1/admin/stats` | Aggregate counters + recent records |
| GET | `/v1/admin/users` | List all users (ADMIN role only) |

### AI Service (internal)

The FastAPI service is normally only reachable inside the Docker network, but it can be hit directly during development:

| Method | Path | Description |
| --- | --- | --- |
| GET | `/health` | Lightweight readiness check |
| POST | `/detect` | Inference, returns JSON detections |
| POST | `/annotate` | Inference, returns annotated PNG |
| GET | `/docs` | FastAPI auto-generated docs |

---

## Project Structure

```
D:/Project/
├── frontend/                         # Vue 3 + Vite + Element Plus
│   ├── src/
│   │   ├── App.vue
│   │   ├── main.ts
│   │   ├── api/                      # axios client
│   │   ├── router/
│   │   ├── stores/                   # Pinia
│   │   ├── i18n/                     # ja / en / zh
│   │   ├── components/
│   │   │   └── DetectionCanvas.vue   # bbox overlay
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
│   ├── nginx.conf                    # production Nginx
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
│   │   │   ├── AiServiceClient.java  # calls FastAPI
│   │   │   ├── StorageService.java
│   │   │   ├── PdfReportService.java
│   │   │   └── AuthService.java
│   │   ├── entity/                   # JPA entities
│   │   ├── repository/
│   │   ├── dto/
│   │   ├── security/                 # JWT filter + service
│   │   └── config/                   # Security, CORS, OpenAPI, error handler
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── application-docker.yml
│   ├── pom.xml
│   └── Dockerfile
│
├── ai-service/                       # FastAPI + YOLOv8
│   ├── app/
│   │   ├── main.py                   # API surface
│   │   └── yolo_runner.py            # singleton model wrapper
│   ├── models/
│   │   └── best.pt                   # YOLOv8 weights (NOT committed)
│   ├── requirements.txt
│   └── Dockerfile
│
├── storage/uploads/                  # uploaded images (bind-mounted)
├── docs/
│   └── SCREENSHOTS.md                # screenshot guide
├── docker-compose.yml
├── QUICKSTART.md
└── README.md
```

---

## AI Model Details

### Architecture

The bundled checkpoint follows the SYOLOv8 (Strawberry-YOLOv8) lineage developed for the original undergraduate thesis. It builds on Ultralytics YOLOv8-s and adds:

- **Targeted data augmentation (DA).** Off-line Copy-Paste augmentation for the under-represented Fruit Stage (FS) class, combined with rotation / horizontal flip / Gaussian noise (σ=8) for the geometrically-augmentable Mature (MS) and Turning (TS) classes.
- **Coordinate Attention (CA).** From *Coordinate Attention for Efficient Mobile Network Design* (CVPR 2021). Injected into the backbone to preserve directional positional information that helps separate adjacent berries.
- **Color Differential Attention (CDfA).** A simplified two-branch attention module that approximates the local variance of the R/G channel ratio and uses it to weight P3 / P4 / P5 feature maps. The motivation is to amplify the redness gradient that distinguishes FS from TS, the most often confused pair.
- **CB-Focal Loss.** Class-Balanced Focal Loss (β=0.999, γ=1.5) tuned with λ=0.3 to keep convergence stable on the imbalanced four-class distribution.

### Dataset

| Property | Value |
| --- | --- |
| Total images | 646 (Kaggle 512 + GitHub firc-dataset 134) |
| Total annotations | 2,403 boxes |
| Classes | 4 (MS, FDS, FS, TS) |
| Split (Seed 20260509) | 8:1:1 (517 train / 65 val / 64 test) |
| Test-set boxes | 239 (MS 52 / FDS 124 / FS 32 / TS 31) |
| Annotation format | YOLO TXT |

The training set is expanded off-line to **900 images / 2,590 boxes** using the v4a augmentation pipeline (517 originals + 383 synthesised samples).

### Training

- Optimiser: AdamW (auto-selected by Ultralytics)
- Learning rate: 0.00125 (auto)
- Epochs: 100
- Batch size: 8
- Image size: 640
- Hardware: AMD Ryzen 7 8845HS CPU (no GPU)

```bash
yolo detect train \
     model=yolov8s.pt \
     data=configs/dataset_v3_final.yaml \
     name=v8_gen2_v3 \
     batch=8 epochs=100
```

### Performance (test set, n=64 images / 239 boxes)

Two evaluation rubrics are reported because they differ meaningfully on small test sets:

| Rubric | mAP@0.5 | Notes |
| --- | --- | --- |
| Ultralytics COCO 101-pt | **0.781** | Primary deployment metric |
| Pascal VOC 11-pt | 0.765 | Academic baseline |

Per-class breakdown under the final R1 configuration (CDfA simplified + CA + λ-CB-Focal):

| Class | mAP@0.5 (Ultralytics) | Boxes |
| --- | --- | --- |
| MS | 0.811 | 52 |
| FDS | 0.764 | 124 |
| FS | 0.738 | 32 |
| TS | 0.812 | 31 |

The end-to-end inference latency on CPU is roughly 600–1,200 ms per 640×640 image, comfortably under the two-second budget targeted for the web demo.

> The original `best.pt` is part of the thesis repository and is not redistributed here. To reproduce or use the model you must train your own checkpoint or be granted access to the thesis archive.

---

## Deployment

### Single-host Docker Compose

The included `docker-compose.yml` is suitable for a single VPS (4 GB RAM is enough for CPU inference). Behind a reverse proxy (Nginx / Caddy / Traefik) the stack becomes:

```
HTTPS → reverse proxy → frontend:80
                       → backend:8080/api
                       (private)→ ai-service:8000
                       (private)→ mysql:3306
```

### Split deployment

| Tier | Suggested host |
| --- | --- |
| Frontend (static build) | Vercel, Netlify, Cloudflare Pages |
| Backend (Spring Boot) | Railway, Render, Fly.io, EC2 |
| AI Service (FastAPI + YOLO) | Railway (CPU) or a GPU VPS for higher throughput |
| Database | PlanetScale, Neon (via PG variant), or managed MySQL |

Set `AI_SERVICE_URL`, `SPRING_DATASOURCE_*`, `JWT_SECRET`, and `UPLOAD_DIR` as environment variables. CORS allow-list lives in `application.yml`.

### Self-hosted

A minimal `systemd` setup uses three units (`ai-service.service`, `backend.service`, `nginx.service`). The frontend is built with `npm run build` and served as static files by Nginx — see `frontend/nginx.conf` for the SPA fallback rule.

---

## Roadmap

- [ ] Replace anonymous detection with rate-limited, per-IP quota
- [ ] Move uploads from local disk to S3-compatible storage
- [ ] Add OAuth2 social login (Google, GitHub)
- [ ] WebSocket progress events for the batch endpoint
- [ ] Integration tests with Testcontainers
- [ ] GitHub Actions CI (Maven + Vitest + pytest)
- [ ] GPU-aware AI service image (CUDA 12)
- [ ] PyTorch → ONNX → ONNX Runtime export for faster CPU inference
- [ ] Internationalisation completeness pass (currently ja > en > zh in coverage)

---

## Contributing

This is a personal portfolio repository, but bug reports and small PRs are welcome. For larger ideas (new model heads, alternative front-end framework, etc.) please open an issue first so we can discuss scope.

```bash
git clone https://github.com/xia4243/strawberry-detection.git
cd strawberry-detection
git checkout -b feature/your-idea
# make your changes, run all three smoke tests
git push origin feature/your-idea
```

---

## License

This project is released under the **MIT License**. See [`LICENSE`](./LICENSE) for the full text.

The YOLOv8 weights and any third-party dataset retain their original licenses — see the dataset and model documentation for details.

---

## Acknowledgments

- **Ultralytics YOLOv8** — <https://github.com/ultralytics/ultralytics>
- **Coordinate Attention** — Hou Q., Zhou D., Feng J. *Coordinate Attention for Efficient Mobile Network Design.* CVPR 2021.
- **Class-Balanced Loss** — Cui Y. et al. *Class-Balanced Loss Based on Effective Number of Samples.* CVPR 2019.
- **Focal Loss** — Lin T-Y. et al. *Focal Loss for Dense Object Detection.* ICCV 2017.
- **Kaggle strawberry-disease dataset** & **firc-dataset (GitHub)** for the training imagery.
- **Vue.js**, **Spring Boot**, **FastAPI**, and **Element Plus** communities.

---

## Author / Contact

**Full-Stack Engineer | Vue + Spring Boot + AI | JP N2 | Available for freelance projects**

I design and build small-to-mid sized web applications that combine modern front-ends with practical computer-vision back-ends. I work comfortably in Japanese (JLPT N2), English, and Chinese, and I am currently open to Japanese B2B engagements — PoC builds, MVP delivery, and integration work.

- GitHub: `https://github.com/xia4243`
- LinkedIn: `https://www.linkedin.com/in/xia4243`
- Email: `xia4243@example.com`

Feel free to reach out with a one-line description of your problem and an approximate timeline; I will reply within one business day.
