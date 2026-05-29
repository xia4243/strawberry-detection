package com.strawberry.detection.security;

import com.strawberry.detection.config.RateLimitConfig;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * IP 単位のレート制限フィルタ / Per-IP rate-limit filter (Bucket4j).
 *
 * <p>対象エンドポイント (POST のみ) / Protected endpoints (POST only):</p>
 * <ul>
 *   <li>{@code /v1/auth/login}    — auth-login    bucket</li>
 *   <li>{@code /v1/auth/register} — auth-register bucket</li>
 *   <li>{@code /v1/detect/quick}  — detect-quick  bucket</li>
 *   <li>{@code /v1/detect/batch}  — detect-batch  bucket (must match before /v1/detect)</li>
 *   <li>{@code /v1/detect}        — detect        bucket</li>
 * </ul>
 *
 * <p>超過時 / On rejection: HTTP 429 + headers:</p>
 * <ul>
 *   <li>{@code X-RateLimit-Remaining} — remaining tokens (0 on rejection)</li>
 *   <li>{@code Retry-After}           — seconds until next token</li>
 * </ul>
 *
 * <p>SecurityFilterChain では {@link JwtAuthFilter} の前に登録する。
 * Registered before {@link JwtAuthFilter} in the chain so abusive callers are rejected
 * before any DB lookup happens.</p>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitConfig rateLimitConfig;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain chain
    ) throws ServletException, IOException {

        String endpointType = classify(request);
        if (endpointType == null) {
            // Not a rate-limited endpoint: pass through untouched.
            chain.doFilter(request, response);
            return;
        }

        String clientKey = clientIp(request);
        Bucket bucket = rateLimitConfig.resolveBucket(clientKey, endpointType);
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        if (probe.isConsumed()) {
            response.addHeader("X-RateLimit-Remaining", String.valueOf(probe.getRemainingTokens()));
            chain.doFilter(request, response);
            return;
        }

        long waitSeconds = Math.max(1L, TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()));
        log.warn("Rate limit exceeded: client={} endpoint={} retry-after={}s",
                clientKey, endpointType, waitSeconds);

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.addHeader("X-RateLimit-Remaining", "0");
        response.addHeader("Retry-After", String.valueOf(waitSeconds));
        response.getWriter().write(String.format(
                "{\"error\":\"too_many_requests\",\"endpoint\":\"%s\",\"retryAfterSec\":%d,\"message\":\"Rate limit exceeded. Please retry after %d seconds.\"}",
                endpointType, waitSeconds, waitSeconds));
    }

    /**
     * Map (path, method) → endpoint type string used by {@link RateLimitConfig}.
     * Returns {@code null} if the request is not subject to rate limiting.
     *
     * <p>Note: context-path {@code /api} is already stripped by Spring, so the
     * incoming URI is {@code /v1/auth/login} (not {@code /api/v1/auth/login}).</p>
     */
    private String classify(HttpServletRequest request) {
        if (!"POST".equalsIgnoreCase(request.getMethod())) return null;
        String path = request.getRequestURI();
        if (path == null) return null;

        // strip context path defensively
        String ctx = request.getContextPath();
        if (ctx != null && !ctx.isEmpty() && path.startsWith(ctx)) {
            path = path.substring(ctx.length());
        }

        // Order matters: /v1/detect/batch must match before /v1/detect.
        if (path.equals("/v1/auth/login"))    return "auth-login";
        if (path.equals("/v1/auth/register")) return "auth-register";
        if (path.equals("/v1/detect/quick"))  return "detect-quick";
        if (path.equals("/v1/detect/batch"))  return "detect-batch";
        if (path.equals("/v1/detect"))        return "detect";
        return null;
    }

    /**
     * Extract client IP, honoring {@code X-Forwarded-For} when a reverse proxy is in front.
     * Behind a trusted proxy this is the real client IP; otherwise we fall back to the
     * direct socket address.
     */
    private String clientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            int comma = xff.indexOf(',');
            return (comma > 0 ? xff.substring(0, comma) : xff).trim();
        }
        String real = request.getHeader("X-Real-IP");
        if (real != null && !real.isBlank()) return real.trim();
        return request.getRemoteAddr();
    }
}
