package com.strawberry.detection.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 安全な HTTP ヘッダーを全レスポンスに付与するフィルタ
 * / Adds defensive HTTP headers to every response.
 *
 * <p>追加ヘッダー / Headers added:</p>
 * <ul>
 *   <li>{@code X-Content-Type-Options: nosniff}        — MIME sniff 対策</li>
 *   <li>{@code X-Frame-Options: DENY}                  — クリックジャッキング対策</li>
 *   <li>{@code Referrer-Policy: no-referrer}           — 外部送信時 Referer リーク防止</li>
 *   <li>{@code Permissions-Policy: camera=(self), microphone=()}
 *       — 同オリジンの camera は許可、microphone は拒否</li>
 * </ul>
 *
 * <p>SecurityFilterChain では最外層 (一番先に通る位置) に登録する。
 * Registered as the outermost filter so headers ride on every response,
 * even error responses generated downstream.</p>
 */
@Component
public class SecurityHeadersFilter extends OncePerRequestFilter {

    static final String H_CONTENT_TYPE_OPTIONS = "X-Content-Type-Options";
    static final String H_FRAME_OPTIONS        = "X-Frame-Options";
    static final String H_REFERRER_POLICY      = "Referrer-Policy";
    static final String H_PERMISSIONS_POLICY   = "Permissions-Policy";

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain chain
    ) throws ServletException, IOException {

        // setHeader (not addHeader) so we overwrite any duplicates set by Spring Security defaults.
        response.setHeader(H_CONTENT_TYPE_OPTIONS, "nosniff");
        response.setHeader(H_REFERRER_POLICY,      "no-referrer");
        response.setHeader(H_PERMISSIONS_POLICY,   "camera=(self), microphone=()");

        // X-Frame-Options: DENY (クリックジャッキング対策)
        // 例外 / Exception: 開発用 H2 コンソールは iframe を必要とするので除外。
        // The H2 console UI itself uses iframes; skipping the DENY here preserves dev tooling
        // without weakening protection on application endpoints.
        String uri = request.getRequestURI();
        boolean isH2Console = uri != null && uri.contains("/h2-console");
        if (!isH2Console) {
            response.setHeader(H_FRAME_OPTIONS, "DENY");
        }

        chain.doFilter(request, response);
    }
}
