# Screenshots Guide

This document is the source of truth for the screenshots referenced from the three top-level READMEs (`README.md`, `README.ja.md`, `README.zh.md`).

Drop every PNG into [`./screenshots/`](./screenshots/) with the exact filename shown below — the READMEs already link to those paths, so the images will appear automatically once the files exist.

---

## Required shots

| Filename | Page / route | Suggested caption (EN / JA / ZH) | Notes |
| --- | --- | --- | --- |
| `hero.png` | Hero composite | EN: "Strawberry Detection — Vue + Spring Boot + FastAPI + YOLOv8" / JA: 「イチゴ検出 — Vue + Spring Boot + FastAPI + YOLOv8」 / ZH: "草莓检测 — Vue + Spring Boot + FastAPI + YOLOv8" | 1600 × 900 collage. Top half: annotated detection result. Bottom half: dashboard. |
| `detect.png` | `/detect` | EN: "Single-image detection with bbox visualization" / JA: 「単一画像検出とバウンディングボックスの可視化」 / ZH: "单图检测与边界框可视化" | Show a real strawberry image with at least 4 boxes covering all classes (MS / FDS / FS / TS). Keep the right-hand panel that lists per-class counts. |
| `batch.png` | `/batch` | EN: "Batch processing of up to 50 images" / JA: 「最大 50 枚までのバッチ処理」 / ZH: "最多 50 张图片的批量处理" | Capture the progress state mid-upload (some rows "完了" / "完了 / done"). Include the "Download batch PDF" CTA. |
| `dashboard.png` | `/dashboard` | EN: "Aggregated statistics dashboard" / JA: 「集計ダッシュボード」 / ZH: "聚合统计看板" | Display class-distribution chart + daily trend chart. KPI tiles should show non-zero values, so seed the DB first. |
| `history.png` | `/history` | EN: "Paginated detection history with CSV export" / JA: 「ページング対応の検出履歴と CSV エクスポート」 / ZH: "分页历史记录与 CSV 导出" | Highlight the row actions (view / download annotated PNG / delete). Pagination control visible at bottom. |
| `share.png` | `/share/{id}` | EN: "Public share link (no login required)" / JA: 「ログイン不要の公開共有リンク」 / ZH: "无需登录的公开分享链接" | Capture the URL bar showing `/share/...` and the read-only banner. |
| `admin.png` | `/admin` | EN: "Admin panel with global statistics and user list" / JA: 「全体統計とユーザー一覧を備えた管理者パネル」 / ZH: "含全局统计与用户列表的管理员后台" | Use an ADMIN-role test account. Crop out personally identifying data. |
| `faq.png` | `/faq` | EN: "FAQ page (i18n)" / JA: 「FAQ ページ(多言語対応)」 / ZH: "FAQ 页(多语言)" | Switch language to Japanese first to highlight i18n; include the language switcher control if visible. |

---

## Optional shots (nice-to-have)

| Filename | Page / route | Suggested caption |
| --- | --- | --- |
| `login.png` | `/login` | Login screen with i18n-aware labels. |
| `register.png` | `/register` | Registration with client-side validation messages. |
| `settings.png` | `/settings` | User profile / preference editing. |
| `swagger.png` | `/api/swagger-ui.html` | Backend OpenAPI documentation with the bilingual descriptions. |
| `mobile-detect.png` | `/detect` (responsive) | Mobile / narrow-viewport capture of the Detect page to show responsive layout. |

---

## Capture recipe

1. Boot the full stack (`docker compose up -d` or the three manual terminals — see `QUICKSTART.md`).
2. Register two accounts: one regular and one with `ADMIN` role (toggle the column in the DB or via the registration form if exposed).
3. Run the **Detect** workflow at least 30 times across the four classes so the **Dashboard** and **History** have realistic data.
4. Set the OS scaling to 100% and the browser zoom to 100% before capturing — UI elements remain crisp at any retina-class resolution.
5. Prefer a viewport of **1440 × 900** for desktop pages, **390 × 844** for mobile.
6. Export PNG (no JPEG artefacts). PNGs over 1 MB should be passed through `pngquant --quality=80-95` before committing.
7. Place the file in `docs/screenshots/<filename>.png`.

After dropping the files in, refresh the GitHub page — Markdown image links resolve relative to the README, so no further wiring is required.

---

## Demo GIF (optional, but recommended)

A short looping GIF in `docs/screenshots/demo.gif` (≤ 8 MB) can replace `hero.png` for an even stronger landing impression. Record at 1280 × 720, 12 fps, trim to about 12 seconds covering:

1. Upload an image (1 s)
2. Detection animates in (2 s)
3. User clicks **Batch** and uploads 5 images (4 s)
4. Dashboard updates to reflect the new counts (3 s)
5. End on the share-link copy button (2 s)

Then update the three READMEs to reference `demo.gif` in the hero block.
