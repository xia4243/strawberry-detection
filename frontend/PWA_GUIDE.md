# PWA インストールガイド / PWA 安装指南

イチゴ熟度検出システム (Strawberry Detection) は **PWA (Progressive Web App)** に対応しています。
ホーム画面に追加することで、ブラウザを開かず、ネイティブアプリのように起動できます。

本系统支持 PWA (渐进式 Web 应用)。添加到主屏幕后,可像原生应用一样启动,无需打开浏览器。

---

## 目次 / 目录

- [Chrome / Edge (Desktop)](#chrome--edge-デスクトップ--桌面)
- [Android Chrome](#android-chrome)
- [iOS Safari](#ios-safari)
- [オフライン機能 / 离线功能](#オフライン機能--离线功能)
- [アンインストール / 卸载](#アンインストール--卸载)
- [トラブルシューティング / 故障排除](#トラブルシューティング--故障排除)

---

## Chrome / Edge (デスクトップ / 桌面)

### 日本語

1. Chrome または Edge でアプリ URL を開く
2. アドレスバー右端の **インストールアイコン** (⊕ または モニター型アイコン) をクリック
3. 表示されたダイアログで **「インストール」** を押下
4. デスクトップ / スタートメニューに **「Strawberry AI」** が追加されます

> アイコンが見当たらない場合、**ブラウザメニュー → 「Strawberry AI をインストール」** からも実行できます。
> 設定画面の **「PWA を有効化」** ボタンからもダイアログを呼び出せます。

### 中文

1. 用 Chrome 或 Edge 打开应用 URL
2. 点击地址栏右端的 **安装图标** (⊕ 或显示器图标)
3. 弹窗中点击 **"安装"**
4. 桌面 / 开始菜单中将出现 **"Strawberry AI"**

> 找不到图标时,可通过 **浏览器菜单 → "安装 Strawberry AI"** 触发。
> 设置页面的 **"PWA を有効化"** 按钮也可触发安装对话框。

---

## Android Chrome

### 日本語

1. Android Chrome でアプリ URL を開く
2. **画面下に表示される「アプリをインストール」バナー** をタップ
   - もしくは右上 **メニュー (⋮) → 「アプリをインストール」**
3. **「インストール」** をタップ
4. ホーム画面にアイコンが追加されます

### 中文

1. 在 Android Chrome 打开应用 URL
2. 点击 **页面底部弹出的"安装应用"横幅**
   - 或点击右上 **菜单 (⋮) → "安装应用"**
3. 点击 **"安装"**
4. 主屏幕将添加图标

---

## iOS Safari

> **注意**: iOS Safari は `beforeinstallprompt` イベントに対応していないため、設定画面の「PWA を有効化」ボタンは表示されません。下記の手順で手動追加してください。
>
> **注意**: iOS Safari 不支持 `beforeinstallprompt` 事件,设置页面不显示"PWA を有効化"按钮。请按以下步骤手动添加。

### 日本語

1. **Safari** (Chrome ではなく) でアプリ URL を開く
2. 画面下部中央の **共有ボタン (□↑)** をタップ
3. メニューを下にスクロール → **「ホーム画面に追加」**
4. 名前を確認 → **「追加」**
5. ホーム画面にアイコンが追加されます

### 中文

1. 用 **Safari** (非 Chrome) 打开应用 URL
2. 点击屏幕底部中央的 **共享按钮 (□↑)**
3. 向下滚动菜单 → **"添加到主屏幕"**
4. 确认名称 → **"添加"**
5. 主屏幕将添加图标

---

## オフライン機能 / 离线功能

### 日本語

PWA は以下の動作モードを提供します:

| 機能 | オンライン | オフライン |
|---|---|---|
| 画面・ナビゲーション | ✅ | ✅ (キャッシュ済) |
| 言語切替・設定保存 | ✅ | ✅ (ローカル保存) |
| **画像検出 (API 呼出)** | ✅ | ❌ ネットワーク必須 |
| **バッチ処理** | ✅ | ❌ ネットワーク必須 |
| **履歴・統計取得** | ✅ | ❌ ネットワーク必須 |

**ポイント**:
- 静的ファイル (HTML / CSS / JS / アイコン) は Service Worker でキャッシュされ、オフラインでも UI を表示できます
- ただし **YOLOv8 推論はサーバ側で実行** するため、検出機能はオンライン時のみ動作します
- 過去に表示した検出結果画像は一定期間キャッシュされます (24 時間)

### 中文

PWA 提供以下运行模式:

| 功能 | 在线 | 离线 |
|---|---|---|
| 页面 / 导航 | ✅ | ✅ (已缓存) |
| 语言切换 / 设置保存 | ✅ | ✅ (本地存储) |
| **图像检测 (API 调用)** | ✅ | ❌ 需要网络 |
| **批处理** | ✅ | ❌ 需要网络 |
| **历史 / 统计获取** | ✅ | ❌ 需要网络 |

**要点**:
- 静态资源 (HTML / CSS / JS / 图标) 由 Service Worker 缓存,离线时仍可显示 UI
- 但 **YOLOv8 推理在服务器端执行**,检测功能仅在线时可用
- 过去查看过的检测结果图像会被缓存一段时间 (24 小时)

---

## アンインストール / 卸载

### 日本語

- **デスクトップ Chrome / Edge**: PWA ウィンドウのメニュー (⋮) → 「Strawberry AI をアンインストール」
- **Android**: ホーム画面のアイコンを長押し → 「アンインストール」
- **iOS**: ホーム画面のアイコンを長押し → 「ブックマークを削除」

### 中文

- **桌面 Chrome / Edge**: PWA 窗口菜单 (⋮) → "卸载 Strawberry AI"
- **Android**: 长按主屏幕图标 → "卸载"
- **iOS**: 长按主屏幕图标 → "删除书签"

---

## トラブルシューティング / 故障排除

### 「PWA を有効化」ボタンが表示されない / "PWA を有効化"按钮不显示

#### 日本語

`beforeinstallprompt` イベントは以下のすべてを満たす場合のみ発火します:

- **HTTPS** または `localhost` で配信されている
- `manifest.webmanifest` が正しく配信されている
- Service Worker が登録されている
- 過去にこのドメインを **「設置不可」とマーク** していない (Chrome の場合)

ボタンが表示されない場合:
1. ブラウザ DevTools → Application → Manifest を確認
2. Service Worker が `activated` 状態か確認
3. それでも出ない場合は、ブラウザメニューから直接インストール

#### 中文

`beforeinstallprompt` 事件需满足以下所有条件才会触发:

- 通过 **HTTPS** 或 `localhost` 访问
- `manifest.webmanifest` 正确响应
- Service Worker 已注册
- 此前未将该域名 **标记为"无法安装"** (Chrome)

按钮不显示时:
1. 浏览器 DevTools → Application → Manifest 确认
2. 确认 Service Worker 处于 `activated` 状态
3. 若仍不显示,可通过浏览器菜单直接安装

### キャッシュが古い / 缓存过旧

#### 日本語

`registerType: 'autoUpdate'` を設定しているため、新バージョン公開時には自動で更新されます。
手動で強制更新する場合:

1. ブラウザ DevTools → Application → Service Workers → **Unregister**
2. Cache Storage → 全削除
3. ページをリロード

#### 中文

已配置 `registerType: 'autoUpdate'`,新版本发布时会自动更新。
如需手动强制更新:

1. 浏览器 DevTools → Application → Service Workers → **Unregister**
2. Cache Storage → 全部删除
3. 重新加载页面

---

## 開発者メモ / 开发者说明

### Build & Verify

```bash
cd D:/Project/frontend
npm install
npm run build              # 生成 dist/ 含 sw.js / manifest.webmanifest
npm run preview            # 本机预览 (建议在此测试 PWA)
curl http://localhost:4173/manifest.webmanifest   # 应返回 JSON
curl http://localhost:4173/sw.js                  # 应返回 SW 代码
```

### 設定 / 配置位置

- `vite.config.ts` — `VitePWA(...)` plugin 配置
- `public/icon.svg` — 512x512 主图标
- `public/favicon.svg` — 64x64 浏览器标签图标
- `index.html` — meta theme-color / apple-touch-icon
- `src/composables/usePwa.ts` — Composable (isPwa / canInstall / promptInstall)
- `src/views/Settings.vue` — "PWA を有効化" UI

### 注意 / 注意事项

- Dev サーバ (vite dev) では **SW を無効化** しています (`devOptions.enabled: false`)。PWA 動作は `npm run build && npm run preview` で確認してください
- Dev 服务器 (vite dev) **禁用了 SW** (`devOptions.enabled: false`)。需通过 `npm run build && npm run preview` 验证 PWA 行为
