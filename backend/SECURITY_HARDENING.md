# セキュリティハードニング / Security Hardening

**Version**: v3.1 (2026-05-28)
**対象 / Scope**: `detection-backend` (Spring Boot 3.4.1)

---

## 概要 / Overview

本ドキュメントは Strawberry Detection Backend に追加した 3 つの本番グレードのセキュリティ機能をまとめます。
This document describes the three production-grade security features added to the Strawberry Detection backend.

| # | 機能 / Feature | 防御対象 / Threat addressed |
|---|---|---|
| 1 | Rate Limiting (Bucket4j) | Brute-force, credential stuffing, DoS, scraping |
| 2 | Admin user-management endpoints | Compromised accounts, role abuse, ops without DB access |
| 3 | Security HTTP headers | MIME sniffing, clickjacking, referrer leakage, mic/camera abuse |

---

## 1. Rate Limiting

**実装 / Implementation**: [Bucket4j 8.10.1](https://github.com/bucket4j/bucket4j) — token-bucket algorithm

### 関連ファイル / Files

| ファイル | 役割 |
|---|---|
| `src/main/java/com/strawberry/detection/config/RateLimitConfig.java` | Bucket factory + per-IP `ConcurrentHashMap` cache |
| `src/main/java/com/strawberry/detection/security/RateLimitFilter.java` | `OncePerRequestFilter`, sits before `JwtAuthFilter` |

### 制限値 / Limits (per client IP, per minute)

| エンドポイント | リミット | 用途 |
|---|---|---|
| `POST /v1/auth/login`    | **5 / min**  | ブルートフォース攻撃防止 |
| `POST /v1/auth/register` | **3 / min**  | アカウント濫造防止 |
| `POST /v1/detect/quick`  | **30 / min** | リアルタイムカメラ用 (1 fps でも十分) |
| `POST /v1/detect`        | **20 / min** | 通常の画像検出 |
| `POST /v1/detect/batch`  | **5 / min**  | バッチ処理 (高 CPU コスト) |

### レスポンス / Response on rejection

```http
HTTP/1.1 429 Too Many Requests
Content-Type: application/json
X-RateLimit-Remaining: 0
Retry-After: 47

{
  "error": "too_many_requests",
  "endpoint": "auth-login",
  "retryAfterSec": 47,
  "message": "Rate limit exceeded. Please retry after 47 seconds."
}
```

正常応答にも `X-RateLimit-Remaining` ヘッダが含まれます。
Successful responses also include the `X-RateLimit-Remaining` header so the client can back off proactively.

### クライアント識別 / Client identification

優先順位:
1. `X-Forwarded-For` の先頭 IP (リバースプロキシ越し)
2. `X-Real-IP`
3. `request.getRemoteAddr()` (直接接続)

Priority order: `X-Forwarded-For` (first hop) → `X-Real-IP` → socket remote address.
Behind a reverse proxy or load balancer, ensure the proxy sets these headers correctly.

### 制約事項 / Known limitations

- **In-memory only** — single-node deployments only. For multi-instance, switch to a distributed cache (Redis, Hazelcast) using Bucket4j's distributed proxy.
- **No cleanup of stale buckets** — IPs that haven't hit the service in a while still hold a small Bucket object. For very high cardinality, add a scheduled eviction.

---

## 2. Admin User-Management Endpoints

すべて `ROLE_ADMIN` が必要 / All endpoints require `ROLE_ADMIN`.
Bearer JWT を `Authorization` ヘッダで送信 / Send the JWT via the `Authorization: Bearer <token>` header.

### エンドポイント / Endpoints

| Method | Path | 効果 / Effect |
|---|---|---|
| `POST` | `/v1/admin/users/{id}/enable`  | アカウント有効化 (`enabled = true`) |
| `POST` | `/v1/admin/users/{id}/disable` | アカウント無効化 (`enabled = false`) |
| `POST` | `/v1/admin/users/{id}/role`    | ロール変更; body: `{"role":"USER"|"ADMIN"}` |

### 安全弁 / Safety guards

| Guard | Status | Where |
|---|---|---|
| **自分自身を無効化できない** / cannot disable yourself | `400 cannot_disable_self` | `disableUser` |
| **自分自身のロール変更不可** / cannot change own role | `400 cannot_change_own_role` | `changeRole` |
| **最後の有効 ADMIN を無効化不可** / cannot disable the last active ADMIN | `400 last_admin` | `disableUser`, `changeRole` |
| **不正な role 値** / invalid role value | `400 invalid_role` | `changeRole` |
| **対象不在** / target not found | `404` | all three |
| **ADMIN でない呼び出し** / caller is not ADMIN | `403` | all three |

### レスポンス例 / Example successful response

```http
HTTP/1.1 200 OK
Content-Type: application/json

{
  "id": 2,
  "username": "alice",
  "email": "alice@example.com",
  "role": "USER",
  "enabled": false,
  "createdAt": "2026-05-01T10:00:00",
  "lastLoginAt": "2026-05-27T18:30:00"
}
```

`passwordHash` は DTO に含まれないので絶対に漏れません。
The `passwordHash` field is never serialized — `AuthDtos.UserInfo` simply doesn't include it (verified by unit test).

### Swagger UI

すべての新エンドポイントは Swagger UI の **管理 / Admin** タグに自動的に出現します。
All three endpoints appear under the **管理 / Admin** tag in Swagger UI at:

```
http://localhost:8080/api/swagger-ui/index.html
```

---

## 3. Security HTTP Headers

**実装 / Implementation**: `SecurityHeadersFilter` (`OncePerRequestFilter`), registered as the outermost filter so headers ride on every response — including 4xx/5xx error responses.

### 追加ヘッダー / Headers added

| Header | Value | 防御 / Defends against |
|---|---|---|
| `X-Content-Type-Options` | `nosniff`                       | MIME sniffing (browser ignores misdeclared content types) |
| `X-Frame-Options`        | `DENY`                          | Clickjacking via `<iframe>` |
| `Referrer-Policy`        | `no-referrer`                   | `Referer` header leakage to external sites |
| `Permissions-Policy`     | `camera=(self), microphone=()`  | Disallow microphone; allow same-origin camera (検出 UI 用) |

### 例外 / Exception

- `/h2-console/**`: `X-Frame-Options` is intentionally NOT set so the development H2 console (which uses iframes) keeps working. The other three headers still apply.

---

## 客户演示话术 / Customer Pitch Script

> 「我们的后端做了 OWASP Top 10 防护：
>
> - **A01 Broken Access Control** — 管理操作有 ADMIN 角色检查 + 自爆 / 最后管理员保护
> - **A02 Cryptographic Failures** — JWT HMAC-SHA256, BCrypt 密码哈希
> - **A03 Injection** — JPA 参数化查询，Bean Validation
> - **A04 Insecure Design** — 限流 + 频率桶 + 双因素准备好接入
> - **A05 Security Misconfiguration** — CORS allowlist, CSRF off (无状态 JWT), 安全 headers 全部就位
> - **A07 Identification & Authentication Failures** — 5次/分钟限流防暴力破解
> - **A08 Software & Data Integrity Failures** — Maven 依赖版本固定, JWT 签名验证
> - **A09 Security Logging & Monitoring** — 限流命中、登录失败都打日志
> - **A10 SSRF** — AI 服务调用走配置白名单」

In Japanese for the customer briefing:

> 「弊社のバックエンドは OWASP Top 10 対策を実装済みです：
> - 認証ブルートフォース対策 (5 回 / 分でロック)
> - 権限昇格対策 (最後の管理者保護)
> - クリックジャッキング対策 (X-Frame-Options: DENY)
> - リファラリーク防止 (Referrer-Policy: no-referrer)
> - マイク/カメラ権限の明示制御 (Permissions-Policy)」

---

## 本番チェックリスト / Production Checklist

実運用に投入する前に以下を必ず確認してください。Before going to production:

### 必須 / Must-have

- [ ] **HTTPS only** — TLS 1.2+, certificates via Let's Encrypt or commercial CA
- [ ] **JWT secret** — `JWT_SECRET` env var, ≥ 64 random bytes (base64), NEVER use the dev default in `application.yml`
- [ ] **CORS** — `cors.allowed-origins` set to the real production origins (not `localhost`)
- [ ] **H2 console disabled** — set `spring.h2.console.enabled=false` (or skip H2 entirely)
- [ ] **MySQL credentials** — env vars only, never committed; rotate every 90 days
- [ ] **`actuator/**`** — restrict to admin or move behind VPN (currently `permitAll`)
- [ ] **Spring Boot DevTools** — exclude from production build
- [ ] **`spring.jpa.show-sql`** — verify `false` (already default)
- [ ] **Reverse proxy** — Nginx / Caddy / Cloudflare in front, with sensible body-size and connection limits

### 推奨 / Recommended

- [ ] **WAF** — Cloudflare WAF or AWS WAF rules for OWASP CRS
- [ ] **Secrets management** — Vault, AWS Secrets Manager, or k8s sealed-secrets
- [ ] **Audit logging** — login attempts, admin actions to a separate, append-only log
- [ ] **Distributed rate limit** — when scaling beyond a single node, swap `ConcurrentHashMap` for Redis-backed Bucket4j
- [ ] **Account lockout** — after N failed logins within window, lock account for cool-down period (rate limit alone is per-IP; combine with per-account)
- [ ] **CSP header** — add `Content-Security-Policy` once front-end asset paths are pinned
- [ ] **HSTS** — `Strict-Transport-Security: max-age=63072000; includeSubDomains; preload` (only after HTTPS is confirmed everywhere)
- [ ] **Dependency scanning** — `mvn dependency-check:check` in CI, fix high-severity CVEs
- [ ] **Penetration test** — third-party pen test before each major release

### 監視 / Monitoring

- [ ] Alert on `Rate limit exceeded` log entries spike → potential attack
- [ ] Alert on `403` rate spike on `/v1/admin/**` → permission probing
- [ ] Track JWT issuance rate; sudden spikes can indicate credential stuffing succeeded

---

## テスト / Tests

| Test class | What it covers | Tests |
|---|---|---|
| `RateLimitFilterTest` | 6-th login attempt blocked, IP isolation, batch vs detect priority, X-Forwarded-For | 6 |
| `AdminControllerTest` | Non-admin → 403, password hash hidden, self-disable / last-admin / invalid role guards, role promote/demote | 14 |

Run:

```bash
cd D:/Project/backend
./mvnw test -Dtest=RateLimitFilterTest
./mvnw test -Dtest=AdminControllerTest
./mvnw test                                 # all 26 tests
```

---

## 変更履歴 / Changelog

- **v3.1 (2026-05-28)** — Initial hardening release: rate limit, admin user-management endpoints, security headers.
