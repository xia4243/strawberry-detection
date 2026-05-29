package com.strawberry.detection.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * レート制限設定 (Bucket4j) / Rate-limit configuration (Bucket4j).
 *
 * <p>クライアント IP + エンドポイント種別ごとに Bucket を保持します。
 * Buckets are keyed by {@code clientIp:endpointType}, in-memory only (no Redis).
 * Single-node only — for multi-instance deployment, switch to a distributed cache.</p>
 *
 * <p>制限値 / Limits (per IP per minute):</p>
 * <ul>
 *   <li>{@code auth-login}     — 5  / 1min (ブルートフォース対策)</li>
 *   <li>{@code auth-register}  — 3  / 1min (アカウント濫造防止)</li>
 *   <li>{@code detect-quick}   — 30 / 1min (リアルタイムカメラ用)</li>
 *   <li>{@code detect}         — 20 / 1min (通常画像検出)</li>
 *   <li>{@code detect-batch}   — 5  / 1min (高コストバッチ処理)</li>
 * </ul>
 */
@Configuration
public class RateLimitConfig {

    /** エンドポイントタイプ → 帯域定義 / endpoint type → bandwidth spec. */
    private static final Map<String, BandwidthSpec> SPECS = Map.of(
            "auth-login",    new BandwidthSpec(5,  Duration.ofMinutes(1)),
            "auth-register", new BandwidthSpec(3,  Duration.ofMinutes(1)),
            "detect-quick",  new BandwidthSpec(30, Duration.ofMinutes(1)),
            "detect",        new BandwidthSpec(20, Duration.ofMinutes(1)),
            "detect-batch",  new BandwidthSpec(5,  Duration.ofMinutes(1))
    );

    /** バケット保管庫 / per-client bucket cache. */
    private final Map<String, Bucket> bucketCache = new ConcurrentHashMap<>();

    /**
     * 指定クライアント・エンドポイント用の Bucket を取得（無ければ生成）。
     * Resolves a {@link Bucket} for the given client/endpoint pair, creating it lazily.
     *
     * @param clientKey    client identifier (IP recommended)
     * @param endpointType one of the keys in {@link #SPECS}
     * @return a non-null Bucket; if endpointType is unknown returns a wide-open bucket
     *         (1000 req/sec) so that we never accidentally block unrelated traffic.
     */
    public Bucket resolveBucket(String clientKey, String endpointType) {
        String cacheKey = clientKey + ":" + endpointType;
        return bucketCache.computeIfAbsent(cacheKey, k -> newBucket(endpointType));
    }

    /** Endpoint がレート制限対象か / whether the given endpoint type is rate-limited. */
    public boolean isLimitedEndpoint(String endpointType) {
        return SPECS.containsKey(endpointType);
    }

    private Bucket newBucket(String endpointType) {
        BandwidthSpec spec = SPECS.get(endpointType);
        Bandwidth bandwidth;
        if (spec == null) {
            // unknown endpoint: effectively unlimited, but still bounded so a typo can't blow memory
            bandwidth = Bandwidth.classic(1000, Refill.greedy(1000, Duration.ofSeconds(1)));
        } else {
            bandwidth = Bandwidth.classic(spec.capacity, Refill.greedy(spec.capacity, spec.window));
        }
        return Bucket.builder().addLimit(bandwidth).build();
    }

    /** Visible for tests. */
    void clear() {
        bucketCache.clear();
    }

    private record BandwidthSpec(long capacity, Duration window) {
    }
}
