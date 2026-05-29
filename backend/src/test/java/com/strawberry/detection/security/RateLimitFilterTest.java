package com.strawberry.detection.security;

import com.strawberry.detection.config.RateLimitConfig;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.http.HttpStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link RateLimitFilter}.
 *
 * <p>Use the real {@link RateLimitConfig} (in-memory ConcurrentHashMap, no Spring context)
 * so we exercise the actual Bucket4j wiring rather than a hand-rolled stub.</p>
 */
class RateLimitFilterTest {

    private RateLimitConfig rateLimitConfig;
    private RateLimitFilter filter;
    private FilterChain chain;

    @BeforeEach
    void setUp() {
        rateLimitConfig = new RateLimitConfig();
        filter = new RateLimitFilter(rateLimitConfig);
        chain = mock(FilterChain.class);
    }

    private MockHttpServletRequest postRequest(String uri, String clientIp) {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setMethod("POST");
        req.setRequestURI(uri);
        req.setRemoteAddr(clientIp);
        return req;
    }

    private void doFilter(MockHttpServletRequest req, MockHttpServletResponse resp) throws Exception {
        // OncePerRequestFilter de-dupes via a request attribute; reset between calls in tests.
        ReflectionTestUtils.invokeMethod(filter, "doFilterInternal", req, resp, chain);
    }

    @Test
    @DisplayName("6 連続 POST /v1/auth/login → 6 回目で 429 を返す")
    void sixthLoginAttempt_returns429() throws Exception {
        String ip = "203.0.113.10";

        // Limit for auth-login is 5 / minute → first 5 pass, 6th rejected.
        for (int i = 1; i <= 5; i++) {
            MockHttpServletRequest req = postRequest("/v1/auth/login", ip);
            MockHttpServletResponse resp = new MockHttpServletResponse();
            doFilter(req, resp);
            assertEquals(HttpServletResponse.SC_OK, resp.getStatus(),
                    "attempt " + i + " should pass through (got " + resp.getStatus() + ")");
            assertNotNull(resp.getHeader("X-RateLimit-Remaining"),
                    "Remaining header should be set on allowed requests");
        }

        // 6th attempt — must be blocked.
        MockHttpServletRequest req6 = postRequest("/v1/auth/login", ip);
        MockHttpServletResponse resp6 = new MockHttpServletResponse();
        doFilter(req6, resp6);

        assertEquals(HttpStatus.TOO_MANY_REQUESTS.value(), resp6.getStatus(),
                "6th attempt should be rejected with HTTP 429");
        assertEquals("0", resp6.getHeader("X-RateLimit-Remaining"));
        assertNotNull(resp6.getHeader("Retry-After"), "Retry-After header must be present on 429");
        assertTrue(resp6.getContentAsString().contains("too_many_requests"));

        // Chain should have been called 5 times, NOT 6.
        verify(chain, times(5)).doFilter(any(), any());
    }

    @Test
    @DisplayName("異なる IP は別 Bucket で独立カウントされる")
    void differentIps_areIndependent() throws Exception {
        // Drain IP A's quota completely.
        for (int i = 0; i < 5; i++) {
            MockHttpServletResponse resp = new MockHttpServletResponse();
            doFilter(postRequest("/v1/auth/login", "10.0.0.1"), resp);
            assertEquals(HttpServletResponse.SC_OK, resp.getStatus());
        }
        // IP A should be blocked now.
        MockHttpServletResponse blockedA = new MockHttpServletResponse();
        doFilter(postRequest("/v1/auth/login", "10.0.0.1"), blockedA);
        assertEquals(HttpStatus.TOO_MANY_REQUESTS.value(), blockedA.getStatus());

        // IP B should still be wide open.
        MockHttpServletResponse okB = new MockHttpServletResponse();
        doFilter(postRequest("/v1/auth/login", "10.0.0.2"), okB);
        assertEquals(HttpServletResponse.SC_OK, okB.getStatus());
    }

    @Test
    @DisplayName("レート制限対象外のエンドポイントは素通し")
    void nonLimitedEndpoint_passesThrough() throws Exception {
        MockHttpServletRequest req = postRequest("/v1/some/other/endpoint", "1.2.3.4");
        MockHttpServletResponse resp = new MockHttpServletResponse();
        doFilter(req, resp);

        // Pass-through: no rate-limit header set.
        assertNull(resp.getHeader("X-RateLimit-Remaining"));
        assertNull(resp.getHeader("Retry-After"));
        verify(chain, times(1)).doFilter(req, resp);
    }

    @Test
    @DisplayName("GET /v1/auth/login (理論上ありえないが) はレート制限対象外")
    void getRequestNotLimited() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setMethod("GET");
        req.setRequestURI("/v1/auth/login");
        req.setRemoteAddr("1.1.1.1");

        for (int i = 0; i < 20; i++) {
            MockHttpServletResponse resp = new MockHttpServletResponse();
            doFilter(req, resp);
            assertEquals(HttpServletResponse.SC_OK, resp.getStatus(),
                    "GET should never be rate-limited (iteration " + i + ")");
        }
    }

    @Test
    @DisplayName("/v1/detect/batch は /v1/detect より先にマッチする")
    void batchEndpointMatchedBeforeDetect() throws Exception {
        // batch limit = 5/min; if it were misclassified as 'detect' (20/min) the 6th would still pass.
        String ip = "172.16.0.1";
        for (int i = 0; i < 5; i++) {
            MockHttpServletResponse resp = new MockHttpServletResponse();
            doFilter(postRequest("/v1/detect/batch", ip), resp);
            assertEquals(HttpServletResponse.SC_OK, resp.getStatus());
        }
        MockHttpServletResponse blocked = new MockHttpServletResponse();
        doFilter(postRequest("/v1/detect/batch", ip), blocked);
        assertEquals(HttpStatus.TOO_MANY_REQUESTS.value(), blocked.getStatus(),
                "/v1/detect/batch should use the batch 5/min bucket, not detect 20/min");
    }

    @Test
    @DisplayName("X-Forwarded-For ヘッダがあれば最初の IP を採用")
    void honorsXForwardedFor() throws Exception {
        // Two requests via different proxies but same upstream client IP should share a bucket.
        for (int i = 0; i < 5; i++) {
            MockHttpServletRequest req = postRequest("/v1/auth/login", "10.0.0." + (100 + i));
            req.addHeader("X-Forwarded-For", "198.51.100.42, 10.0.0.1");
            MockHttpServletResponse resp = new MockHttpServletResponse();
            doFilter(req, resp);
            assertEquals(HttpServletResponse.SC_OK, resp.getStatus(),
                    "attempt " + i + " should pass (shared bucket via X-F-F)");
        }
        // 6th — same XFF client — should be blocked.
        MockHttpServletRequest req6 = postRequest("/v1/auth/login", "10.0.0.250");
        req6.addHeader("X-Forwarded-For", "198.51.100.42, 10.0.0.1");
        MockHttpServletResponse resp6 = new MockHttpServletResponse();
        doFilter(req6, resp6);
        assertEquals(HttpStatus.TOO_MANY_REQUESTS.value(), resp6.getStatus());
    }
}
