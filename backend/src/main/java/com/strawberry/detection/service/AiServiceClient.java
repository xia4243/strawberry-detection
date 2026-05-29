package com.strawberry.detection.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiServiceClient {

    private final WebClient aiServiceWebClient;

    /**
     * 调用 FastAPI AI 服务做 YOLO 检测。
     *
     * @param imageBytes  图片二进制
     * @param filename    文件名（FastAPI 需要）
     * @param contentType MIME 类型
     * @param conf        置信度阈值
     * @param iou         NMS IoU 阈值
     * @return AI 服务返回的 JSON（Map 形式）
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> detect(
            byte[] imageBytes,
            String filename,
            String contentType,
            double conf,
            double iou
    ) throws IOException {
        MultipartBodyBuilder builder = new MultipartBodyBuilder();

        ByteArrayResource resource = new ByteArrayResource(imageBytes) {
            @Override
            public String getFilename() {
                return filename;
            }
        };
        builder.part("file", resource)
                .contentType(MediaType.parseMediaType(contentType != null ? contentType : "image/jpeg"));
        builder.part("conf", String.valueOf(conf));
        builder.part("iou", String.valueOf(iou));

        try {
            return aiServiceWebClient.post()
                    .uri("/detect")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(BodyInserters.fromMultipartData(builder.build()))
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();
        } catch (Exception e) {
            log.error("AI service call failed", e);
            throw new IOException("AI service unavailable: " + e.getMessage(), e);
        }
    }

    /**
     * 调 FastAPI /annotate，返回 PNG bytes。
     */
    public byte[] annotate(
            byte[] imageBytes,
            String filename,
            String contentType,
            double conf,
            double iou
    ) throws IOException {
        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        ByteArrayResource resource = new ByteArrayResource(imageBytes) {
            @Override public String getFilename() { return filename; }
        };
        builder.part("file", resource)
                .contentType(MediaType.parseMediaType(contentType != null ? contentType : "image/jpeg"));
        builder.part("conf", String.valueOf(conf));
        builder.part("iou", String.valueOf(iou));

        try {
            return aiServiceWebClient.post()
                    .uri("/annotate")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(BodyInserters.fromMultipartData(builder.build()))
                    .retrieve()
                    .bodyToMono(byte[].class)
                    .block();
        } catch (Exception e) {
            throw new IOException("AI annotate failed: " + e.getMessage(), e);
        }
    }

    public boolean isHealthy() {
        try {
            Map<?, ?> health = aiServiceWebClient.get()
                    .uri("/health")
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();
            return health != null && "ok".equals(health.get("status"));
        } catch (Exception e) {
            log.warn("AI service health check failed: {}", e.getMessage());
            return false;
        }
    }
}
