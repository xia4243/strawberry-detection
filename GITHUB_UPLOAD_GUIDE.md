# 🚀 GitHub 上传完整教程（零基础友好）

> 这份教程教你把 `D:\Project` 上传到 GitHub。第一次做的话，跟着每一步走即可。
> 预计时间：15-30 分钟。

---

## 📋 上传前检查清单（**重要，先做完这 5 项**）

### ✅ 1. 改 LICENSE 里的名字
打开 `D:\Project\LICENSE`，把第 3 行的 `[YOUR NAME]` 改成你的真名或英文名。

### ✅ 2. 改 README 里的占位符
3 个 README（`README.md` / `README.ja.md` / `README.zh.md`）底部的 contact 部分有占位符：
- `yourname`（GitHub 用户名）
- `your-email@gmail.com`（邮箱）
- LinkedIn 链接

用编辑器全局替换（VSCode 按 Ctrl+Shift+H）。

### ✅ 3. 确认敏感文件不会上传（已配好，确认即可）
这些**不会**被上传（已在 `.gitignore`）：
- `ai-service/models/best.pt`（22 MB 模型，太大不传）
- `node_modules/` / `target/` / `venv/`（依赖，clone 后重新装）
- `backend/data/`（H2 数据库）
- `storage/`（上传的图片）
- `.env.prod`（生产密钥）

### ✅ 4. JWT secret（生产部署前必改）
`backend/src/main/resources/application.yml` 里有一个 dev 默认 JWT secret。
- **本地开发**：不用改，能直接跑
- **真上线**：一定要用环境变量 `JWT_SECRET` 覆盖（生成命令：`openssl rand -base64 64`）
- 这个 default 值会被传到 GitHub，但因为它只是 dev 占位，且生产用 env 覆盖，**对 portfolio 项目可接受**

### ✅ 5. 装好 Git
检查：终端跑 `git --version`
- 有版本号 → 已装，跳过
- 报错 → 去 https://git-scm.com/download/win 下载安装（一路 Next 即可）

---

## 🔧 第一步：初始化本地 Git 仓库

打开 PowerShell 或 Git Bash，**cd 到项目目录**：

```bash
cd D:/Project
```

初始化 + 第一次提交：

```bash
# 1. 初始化 git 仓库
git init

# 2. 设置你的身份（第一次用 git 必须设，全局只需设一次）
git config --global user.name "你的名字"
git config --global user.email "你的邮箱@example.com"

# 3. 查看哪些文件会被加入（确认没有 node_modules / best.pt / venv）
git status

# 4. 添加所有文件（.gitignore 里的会自动跳过）
git add .

# 5. 再次确认暂存了什么（应该看不到 node_modules / *.pt / target）
git status

# 6. 第一次提交
git commit -m "Initial commit: full-stack strawberry detection (Vue + Spring Boot + FastAPI + YOLOv8)"
```

**⚠️ 如果 `git status` 看到了 `node_modules` 或 `best.pt`**：说明 .gitignore 没生效。停下来，检查 `.gitignore` 文件在不在 `D:/Project/` 根目录，然后：
```bash
git rm -r --cached node_modules frontend/node_modules ai-service/venv 2>/dev/null
git add .
git status   # 再确认
```

---

## 🌐 第二步：在 GitHub 创建远程仓库

### 方式 A：网页创建（最简单，推荐第一次用）

1. 打开 https://github.com → 登录（没账号先注册）
2. 右上角 **+** → **New repository**
3. 填写：
   - **Repository name**: `strawberry-detection`（或你喜欢的名字）
   - **Description**: `Full-stack AI strawberry ripeness detection (Vue + Spring Boot + FastAPI + YOLOv8)`
   - **Public**（公开，作品集要公开）/ Private（私有）
   - **不要勾** "Add a README"（你本地已经有了）
   - **不要勾** "Add .gitignore"（你本地已经有了）
   - License 选 **None**（你本地已经有了）
4. 点 **Create repository**
5. 创建后页面会显示一段命令，类似：
   ```
   git remote add origin https://github.com/你的用户名/strawberry-detection.git
   git branch -M main
   git push -u origin main
   ```

### 方式 B：用 gh CLI（装了 GitHub CLI 的话）

```bash
# 装 gh: winget install GitHub.cli  然后 gh auth login
gh repo create strawberry-detection --public --source=. --description "Full-stack AI strawberry detection"
```

---

## 📤 第三步：推送到 GitHub

接着第二步页面给的命令（**把 URL 换成你自己的**）：

```bash
# 1. 关联远程仓库
git remote add origin https://github.com/你的用户名/strawberry-detection.git

# 2. 重命名主分支为 main
git branch -M main

# 3. 推送
git push -u origin main
```

### 推送时要登录

第一次 push 会弹出登录：
- **浏览器弹窗**：点 "Authorize" 授权（最简单）
- **要求输入密码**：GitHub 现在不能用密码，要用 **Personal Access Token**：
  1. GitHub → Settings → Developer settings → Personal access tokens → Tokens (classic)
  2. Generate new token → 勾选 `repo` 权限 → 生成
  3. 复制 token，push 时密码处粘贴这个 token（**不是你的 GitHub 密码**）

推送成功后，刷新 GitHub 仓库页面 → 看到你的代码 + README 自动渲染 ✅

---

## 🎨 第四步：让仓库更专业（可选但推荐）

### 1. 加 Topics（标签）
仓库页面 → About 右边齿轮 → Topics 加：
`vue` `spring-boot` `fastapi` `yolov8` `computer-vision` `full-stack` `i18n` `pwa` `java` `typescript`

### 2. 确认 README 正确渲染
GitHub 会自动显示 `README.md`。检查：
- mermaid 架构图是否渲染（GitHub 原生支持）
- badge 是否显示
- 三语切换链接是否能点

### 3. 加截图（让 README 更好看）
按 `docs/SCREENSHOTS.md` 的清单：
1. 浏览器打开各页面截图
2. 存到 `D:/Project/docs/screenshots/`（如 `detect.png` / `dashboard.png`）
3. 提交：
   ```bash
   git add docs/screenshots/
   git commit -m "docs: add screenshots"
   git push
   ```

### 4. GitHub Actions CI 自动跑
你已经有 `.github/workflows/` 3 个 CI。push 后：
- 仓库页面 → Actions 标签 → 看 CI 是否绿
- README 顶部可以加 CI badge

---

## 🔄 第五步：后续日常维护

每次改了代码要更新到 GitHub：

```bash
cd D:/Project

git add .                              # 暂存改动
git commit -m "feat: add xxx feature"  # 提交（写清楚改了啥）
git push                               # 推送
```

### Commit message 规范（让 commit 历史专业）
- `feat: xxx` — 新功能
- `fix: xxx` — 修 bug
- `docs: xxx` — 改文档
- `refactor: xxx` — 重构
- `test: xxx` — 加测试
- `chore: xxx` — 杂项（依赖更新等）

### 用分支开发新功能（进阶）
```bash
git checkout -b feature/websocket   # 建新分支
# ... 改代码 ...
git add . && git commit -m "feat: websocket streaming"
git push -u origin feature/websocket
# 然后在 GitHub 上发 Pull Request 合并到 main
```

---

## 🚢 第六步：免费部署上线（让别人能访问）

### 前端 → Vercel / Cloudflare Pages（免费）
1. https://vercel.com → 用 GitHub 登录
2. Import 你的仓库
3. **Root Directory** 选 `frontend`
4. Framework 自动识别 Vite
5. Deploy → 几分钟后得到 `https://你的项目.vercel.app`

### 后端 → Railway / Render（有免费额度）
1. https://railway.app → GitHub 登录
2. New Project → Deploy from GitHub repo
3. Root 选 `backend`
4. 加环境变量 `JWT_SECRET`（生产密钥）
5. Deploy

### AI 服务 → 需要点资源
- YOLO 推理吃 CPU/GPU，免费平台可能跑不动
- 选项：Railway（CPU，慢）/ RunPod（GPU，按量付费）/ 自己的服务器

### 数据库 → PlanetScale / Aiven（免费 MySQL）

> 💡 部署细节看 `docs/ARCHITECTURE.md` 的"部署拓扑"章节

---

## ❓ 常见问题

### Q: push 时报 "remote: Repository not found"
A: remote URL 错了。`git remote -v` 看当前 URL，`git remote set-url origin 正确的URL` 改。

### Q: push 被拒绝 "failed to push some refs"
A: 远程有你本地没有的提交。先 `git pull --rebase origin main` 再 push。

### Q: 不小心把 best.pt / node_modules 传上去了
A:
```bash
git rm -r --cached ai-service/models/best.pt node_modules
git commit -m "chore: remove large files from tracking"
git push
```
（确认 `.gitignore` 已包含它们）

### Q: 想删除整个远程仓库重来
A: GitHub 仓库 → Settings → 最底部 Danger Zone → Delete this repository

### Q: 想让别人 clone 后能跑
A: 他们需要：
1. `git clone https://github.com/你的用户名/strawberry-detection.git`
2. 自己放一个 `best.pt` 到 `ai-service/models/`（README 已说明）
3. 按 `QUICKSTART.md` 装依赖 + 启动

### Q: .env.prod 会不会泄露密钥？
A: 不会。`.env.prod` 已在 `.gitignore`，只有 `.env.prod.example`（占位符）会上传。

---

## 📦 上传后你的 GitHub 仓库会有

```
strawberry-detection/
├── README.md (+ ja/zh)      ← GitHub 自动渲染成项目主页
├── LICENSE                  ← MIT
├── CHANGELOG.md             ← 版本历史
├── .github/workflows/       ← CI 自动跑
├── frontend/                ← Vue 3 源码（无 node_modules）
├── backend/                 ← Spring Boot 源码（无 target）
├── ai-service/              ← FastAPI 源码（无 venv、无 best.pt）
├── docs/                    ← 架构 / 截图清单
└── docker-compose.yml       ← 一键启动
```

**不包含**（被 gitignore）：node_modules / target / venv / best.pt / 数据库 / 上传图 / 密钥

---

## 🎯 一句话总结上传流程

```bash
cd D:/Project
git init
git add .
git commit -m "Initial commit"
# 在 GitHub 网页建 repo，复制它给的 URL
git remote add origin <你的repo URL>
git branch -M main
git push -u origin main
```

完成。去 GitHub 看你的作品集吧 🍓
