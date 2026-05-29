# Changelog

All notable changes to this project will be documented in this file.

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) · Versioning: [SemVer](https://semver.org/)

---

## [Unreleased] — 2026-05-28

### Added · Security & Observability
- **Rate limiting** (Bucket4j) — per-IP per-endpoint limits with `X-RateLimit-Remaining` + `Retry-After` headers
  - `/v1/auth/login` 5/min · `/v1/auth/register` 3/min · `/v1/detect/quick` 30/min · `/v1/detect` 20/min · `/v1/detect/batch` 5/min
- **Security HTTP headers** filter: `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, `Permissions-Policy: camera=(self), microphone=()`
- **Admin user management** endpoints: `POST /v1/admin/users/{id}/enable|disable|role`
  - Guards: cannot self-disable / cannot demote last admin / cannot self-change role
- **Frontend error boundary** + global notification (`useErrorHandler.ts` / `ErrorFallback.vue`)
- **Performance monitor** (`usePerformance.ts`) + admin-only `/metrics` page with P50/P95/max
- **Vite vendor chunks** — split into `vendor-vue` / `vendor-element` / `vendor-axios`; chunk warnings 1 → 0
- **JUnit tests**: `JwtServiceTest` · `HealthEndpointTest` · `RateLimitFilterTest` · `AdminControllerTest` (26 tests)
- **AI pytest**: 4 health + endpoint tests
- **GitHub Actions CI**: backend / frontend / ai-service workflows

### Added · Features
- **Real-time camera detection** (`/camera`) — getUserMedia + 1 FPS auto-capture + bbox overlay + per-class counter
- **New backend endpoint**: `POST /v1/detect/quick` — no persistence, no file storage (designed for live camera streams)
- **Dark mode** (Pinia theme store) — light / dark / system, sun/moon icon in header, smooth transition
- **PWA support** (vite-plugin-pwa) — manifest, service worker, offline shell, installable icon (192/512 SVG)
- **Mobile responsive** — hamburger drawer menu, table horizontal scroll, hidden health indicators on small screens
- **Landing page** (`/`) — 10-section B2B Japanese SaaS layout: Hero + Features + Use cases + Pricing tiers + CTA
- **PDF reports** (iText 9) — single + batch (multi-image consolidated) with embedded images and summary tables
- **CSV export** with UTF-8 BOM (Excel-ready for Japanese characters)
- **Public share links** (`/share/:id`) — no-auth viewing, copy-link button
- **Class filter** (clickable tags) + **annotated PNG download** on Detect page

### Added · i18n
- **Complete tri-lingual UI** (Japanese / 简体中文 / English) across 21 namespaces + 14 fully-translated views
- Locale persistence in localStorage + auto-detect from browser
- Static legal pages (Terms / Privacy / FAQ) translated paragraph-level

### Added · Auth & Admin
- **JWT authentication** (Spring Security + JJWT 0.12) — HS384, 7-day expiry, Bearer header
- **Settings page** — account info, default thresholds, theme toggle, PWA install button
- **Admin panel** (`/admin`) — global stats, user list (8 columns), recent detections, RBAC-gated
- **AdminBootstrap** — auto-promotes first registered user to ADMIN on startup if no admin exists

### Added · Docs
- **README** in 3 languages (English 544 lines / Japanese 543 lines / 简体中文 543 lines)
- **`docs/ARCHITECTURE.md`** — full system design, data flow, deployment topology
- **`docs/SCREENSHOTS.md`** — capture checklist
- **`backend/SWAGGER_GUIDE.md`** — OpenAPI usage in JP/ZH
- **`backend/SECURITY_HARDENING.md`** — rate limits / headers / admin operations
- **`frontend/PWA_GUIDE.md`** — PWA install + offline behavior
- **`frontend/PERFORMANCE_GUIDE.md`** — instrumentation + build optimization
- **`CAMERA_GUIDE.md`** — realtime camera page, browser compatibility, demo talking points

### Added · DevOps
- **`docker-compose.prod.yml`** with healthchecks, resource limits, named volumes, custom network
- **`.env.prod.example`** — production secret template
- Maven Wrapper (`mvnw`) — no system Maven required

### Changed
- **Color scheme** — primary blue `#1976D2` (was red `#e53e3e`) for B2B Japanese SaaS look
- **Date format** — `2026/05/27 22:41` (was ISO) for Japanese conventions
- **Information density** — card padding -50%, max-width 1280
- **Admin user DTO** — switched to `AuthDtos.UserInfo` to **hide `passwordHash`**
- **bbox colors** — ripeness ramp (blue → orange → green → red) matching maturity progression

### Security
- **passwordHash now NEVER exposed via API** (was previously leaked via `/v1/admin/users`)
- Backend stateless JWT — no session, no cookies, no CSRF surface
- BCrypt (cost 10) password storage
- Last-admin guard — system always has at least 1 enabled admin

### Performance
- **Bundle size** — main chunk 1.35 MB → 97 KB (app code only); vendor cached separately
- **Lazy-loaded routes** — every view dynamically imported
- **Element Plus** isolated in 1.05 MB vendor chunk for long-lived browser cache

### Removed
- Hardcoded Japanese strings from 14 views (now via `t()` from `vue-i18n`)
- `enabled: false` placeholder on theme selector

---

## [0.1.0] — 2026-05-27 (Initial)

### Added
- Three-tier full-stack scaffold: Vue 3 + Spring Boot 3.4 + FastAPI YOLOv8
- Strawberry 4-stage ripeness detection (MS / FDS / FS / TS)
- Single-image upload + bbox visualization
- History list, basic dashboard
- H2 file-mode database
- Manual Maven Wrapper setup
- Initial CORS / WebClient config
- Basic docker-compose

---

## Format Reference

- **Added** — new features
- **Changed** — changes to existing functionality
- **Deprecated** — features marked for removal
- **Removed** — features removed
- **Fixed** — bug fixes
- **Security** — vulnerability patches
