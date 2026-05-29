# 🚀 Quickstart — 第一次跑起来

## 前置安装（一次性）

- **Node.js 18+**：https://nodejs.org
- **Java 17+**：`winget install Microsoft.OpenJDK.17`
- **Python 3.10+**：https://www.python.org
- **Docker Desktop**（推荐，用 docker-compose 一键跑）

## 第一次跑：3 种方式选一种

### ✅ 方式 A（推荐）：本地手动启动，最快看到效果

打开 **3 个终端**，分别跑：

#### 终端 1：AI 服务

```powershell
cd D:\Project\ai-service
python -m venv venv
.\venv\Scripts\Activate.ps1
pip install -r requirements.txt

# 把你毕设的 best.pt 复制过来
copy "D:\Z\strawberry detection YOLO\runs\detect\v8_gen2_v3\weights\best.pt" .\models\best.pt

# 启动
uvicorn app.main:app --reload --port 8000
```

打开 http://localhost:8000/docs 看 FastAPI 文档，能用网页就成功了。

#### 终端 2：后端 Spring Boot

```powershell
cd D:\Project\backend
.\mvnw.cmd spring-boot:run
```

（首次会下载依赖，3-5 分钟）。看到 `Started DetectionApplication` = 启动成功。

测试：浏览器打开 http://localhost:8080/api/v1/health 应该看到 JSON。

> 默认用 **H2 内嵌数据库**，零配置。数据存在 `backend/data/`。
> 想用 MySQL 改 `application.yml`（已有注释好的样板）。

#### 终端 3：前端 Vue

```powershell
cd D:\Project\frontend
npm install
npm run dev
```

打开 http://localhost:5173

---

### 方式 B：Docker Compose 一键启动（生产环境式）

```powershell
cd D:\Project

# 先把 best.pt 放进去
copy "D:\Z\strawberry detection YOLO\runs\detect\v8_gen2_v3\weights\best.pt" .\ai-service\models\best.pt

# 启动全套服务
docker-compose up -d

# 看日志
docker-compose logs -f
```

等 1-2 分钟（首次构建镜像），然后：
- 前端：http://localhost:5173
- 后端：http://localhost:8080/api/v1/health
- AI 服务：http://localhost:8000/docs
- MySQL：localhost:3306

---

### 方式 C：分阶段验证（**最稳，推荐第一次**）

如果方式 A 跑不通，按顺序单独验证：

#### Step 1：先只跑 AI 服务

```powershell
cd D:\Project\ai-service
.\venv\Scripts\Activate.ps1
uvicorn app.main:app --reload
```

测试：
```powershell
# 用 curl 上传图测
curl -F "file=@D:\Z\strawberry detection YOLO\analysis\samples\sample.jpg" http://localhost:8000/detect
```

应该返回检测 JSON。

#### Step 2：跑后端

确保 AI 服务还在跑，**新终端**：
```powershell
cd D:\Project\backend
.\mvnw.cmd spring-boot:run
```

测试：
```powershell
curl http://localhost:8080/api/v1/health
# 应该返回 {"status":"ok","backend":"ok","aiService":"ok"}
```

#### Step 3：跑前端

**新终端**：
```powershell
cd D:\Project\frontend
npm install
npm run dev
```

浏览器 http://localhost:5173 → 上传一张图 → 看到检测结果 = 完整链路通了 ✅

---

## 常见问题

### Q：AI 服务报错 "Model file not found"
A：把 `best.pt` 放到 `ai-service/models/best.pt`。或临时下载预训练的：
```powershell
cd D:\Project\ai-service\models
curl -L -o best.pt https://github.com/ultralytics/assets/releases/download/v8.3.0/yolov8n.pt
```
（注意：yolov8n.pt 检测的是 COCO 80 类，不是草莓，仅用于验证 pipeline）

### Q：Spring Boot 启动报 H2 错误
A：删除 `backend/data/` 整个文件夹，重新启动会自动创建。

### Q：前端 npm install 慢
A：用淘宝镜像：
```powershell
npm config set registry https://registry.npmmirror.com
```

### Q：CORS 错误
A：确保前端是从 `localhost:5173` 访问（Vite dev 默认端口）。如果改了端口，改 `backend/src/main/resources/application.yml` 的 `cors.allowed-origins`。

### Q：上传图后没反应
A：打开浏览器 F12 → Network，看请求：
- `/api/v1/detect` 返回 200 = 后端 OK
- 返回 503 = AI 服务挂了 → 看终端 1
- 返回 500 = 后端报错 → 看终端 2

### Q：检测结果全部是英文类名（不是 MS/FDS/FS/TS）
A：你的 `best.pt` 训练时用的类名和默认不同。改 `ai-service/app/yolo_runner.py` 的 `CLASS_NAMES_JP` 字典。

---

## 项目结构速查

```
D:\Project\
├── ai-service/             # Python FastAPI + YOLO
│   ├── app/
│   │   ├── main.py         # API 入口
│   │   └── yolo_runner.py  # 模型加载 + 推理
│   ├── models/best.pt      # ⚠️ 把毕设权重放这
│   ├── requirements.txt
│   └── Dockerfile
│
├── backend/                # Java Spring Boot
│   ├── src/main/java/com/strawberry/detection/
│   │   ├── DetectionApplication.java
│   │   ├── controller/DetectionController.java
│   │   ├── service/
│   │   │   ├── DetectionService.java
│   │   │   ├── AiServiceClient.java     # 调 FastAPI
│   │   │   └── StorageService.java      # 存图
│   │   ├── entity/DetectionRecord.java  # JPA 实体
│   │   ├── repository/
│   │   ├── dto/
│   │   └── config/
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── application-docker.yml
│   ├── pom.xml
│   └── Dockerfile
│
├── frontend/               # Vue 3 + Vite
│   ├── src/
│   │   ├── main.ts
│   │   ├── App.vue                      # 顶层布局 + 导航
│   │   ├── api/index.ts                 # API 客户端
│   │   ├── router/index.ts
│   │   ├── components/
│   │   │   └── DetectionCanvas.vue      # bbox 画布
│   │   ├── views/
│   │   │   ├── Detect.vue               # 上传 + 检测
│   │   │   ├── History.vue              # 历史
│   │   │   ├── Dashboard.vue            # 统计
│   │   │   └── About.vue
│   │   └── styles/main.css
│   ├── package.json
│   ├── vite.config.ts
│   ├── tsconfig.json
│   ├── index.html
│   └── Dockerfile
│
├── storage/uploads/        # 上传图存这里
├── docker-compose.yml      # 一键启动全部
├── .gitignore
├── README.md               # 项目介绍
└── QUICKSTART.md           # 本文件
```

---

## Next Steps（第一次跑通后）

1. **测试**：上传几张你毕设的草莓图，看检测效果
2. **截图**：保存几张漂亮的截图，**用作 portfolio 演示**
3. **录视频**：30 秒-2 分钟 demo，**用作 Anycrew / LinkedIn 上传**
4. **GitHub 上传**：
   ```powershell
   cd D:\Project
   git init
   git add .
   git commit -m "Initial commit: Full-stack strawberry detection (Vue + Spring Boot + FastAPI + YOLOv8)"
   # 然后到 GitHub 新建 repo，按提示 push
   ```
5. **部署在线 demo**：前端 → Vercel / 后端 → Railway / AI → 自己服务器

跑通后告诉我，下一步可以帮你：
- 写 README 的英文 / 日文版（给客户看）
- 写 LinkedIn 帖子文案（展示这个项目）
- 写 Qiita 日文教程文章（写完拿去发，引流）
