package com.strawberry.detection.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.strawberry.detection.dto.DetectionResponse;
import com.strawberry.detection.entity.DetectionRecord;
import com.strawberry.detection.repository.DetectionRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class DetectionService {

    private final AiServiceClient aiServiceClient;
    private final StorageService storageService;
    private final DetectionRecordRepository repository;
    private final ObjectMapper objectMapper;

    @org.springframework.beans.factory.annotation.Value("${app.storage.upload-dir}")
    private String uploadDir;

    /**
     * 主要业务：接收上传图 → 存盘 → 调 AI 服务 → 持久化 → 返回结果
     */
    @Transactional
    public DetectionResponse detect(
            MultipartFile file,
            double conf,
            double iou
    ) throws IOException {
        return detect(file, conf, iou, null);
    }

    @Transactional
    public DetectionResponse detect(
            MultipartFile file,
            double conf,
            double iou,
            Long userId
    ) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }

        // 1. 存盘
        StorageService.StoredFile stored = storageService.store(file);
        log.info("Stored file: {}", stored.relativePath);

        // 2. 调 AI 服务
        Map<String, Object> aiResult = aiServiceClient.detect(
                file.getBytes(),
                file.getOriginalFilename(),
                file.getContentType(),
                conf,
                iou
        );

        // 3. 解析 + 持久化
        @SuppressWarnings("unchecked")
        List<Integer> imageSize = (List<Integer>) aiResult.getOrDefault("image_size", List.of(0, 0));
        Integer total = (Integer) aiResult.getOrDefault("total", 0);
        @SuppressWarnings("unchecked")
        Map<String, Integer> summary = (Map<String, Integer>) aiResult.getOrDefault("summary", Map.of());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> detections =
                (List<Map<String, Object>>) aiResult.getOrDefault("detections", new ArrayList<>());

        DetectionRecord record = DetectionRecord.builder()
                .userId(userId)
                .originalFilename(file.getOriginalFilename())
                .storedFilename(stored.storedFilename)
                .filePath(stored.relativePath)
                .contentType(file.getContentType())
                .fileSize(file.getSize())
                .imageWidth(imageSize.size() > 0 ? imageSize.get(0) : null)
                .imageHeight(imageSize.size() > 1 ? imageSize.get(1) : null)
                .totalDetections(total)
                .summaryJson(toJson(summary))
                .detectionsJson(toJson(detections))
                .confThreshold(conf)
                .iouThreshold(iou)
                .build();

        DetectionRecord saved = repository.save(record);

        return DetectionResponse.builder()
                .id(saved.getId())
                .imageUrl("/api/uploads/" + stored.relativePath)
                .originalFilename(saved.getOriginalFilename())
                .imageSize(imageSize)
                .total(total)
                .summary(summary)
                .detections(parseDetections(detections))
                .createdAt(saved.getCreatedAt())
                .build();
    }

    @Transactional(readOnly = true)
    public Page<DetectionResponse> listHistory(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return repository.findAllByOrderByCreatedAtDesc(pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<DetectionResponse> listMyHistory(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return repository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Optional<DetectionResponse> getById(Long id) {
        return repository.findById(id).map(this::toResponse);
    }

    @Transactional
    public boolean delete(Long id) {
        if (!repository.existsById(id)) {
            return false;
        }
        repository.deleteById(id);
        return true;
    }

    /** PDF / annotated 用：拿原始实体 */
    @Transactional(readOnly = true)
    public java.util.Optional<DetectionRecord> getRawRecord(Long id) {
        return repository.findById(id);
    }

    /** 读取已存的原图 bytes（给 AI 服务重新做 annotate 用） */
    public byte[] readOriginalImage(DetectionRecord record) throws IOException {
        java.nio.file.Path p = java.nio.file.Paths.get(uploadDir, record.getFilePath());
        return java.nio.file.Files.readAllBytes(p);
    }

    // ---------- helpers ----------

    private DetectionResponse toResponse(DetectionRecord r) {
        return DetectionResponse.builder()
                .id(r.getId())
                .imageUrl("/api/uploads/" + r.getFilePath())
                .originalFilename(r.getOriginalFilename())
                .imageSize(List.of(
                        r.getImageWidth() != null ? r.getImageWidth() : 0,
                        r.getImageHeight() != null ? r.getImageHeight() : 0))
                .total(r.getTotalDetections())
                .summary(fromJsonMap(r.getSummaryJson()))
                .detections(parseDetections(fromJsonList(r.getDetectionsJson())))
                .createdAt(r.getCreatedAt())
                .build();
    }

    private List<DetectionResponse.Detection> parseDetections(List<Map<String, Object>> raw) {
        List<DetectionResponse.Detection> out = new ArrayList<>();
        for (Map<String, Object> d : raw) {
            @SuppressWarnings("unchecked")
            List<Double> bbox = ((List<Number>) d.getOrDefault("bbox", List.of()))
                    .stream().map(Number::doubleValue).toList();
            out.add(DetectionResponse.Detection.builder()
                    .classId(toInt(d.get("class_id")))
                    .className((String) d.get("class_name"))
                    .classNameJp((String) d.get("class_name_jp"))
                    .confidence(toDouble(d.get("confidence")))
                    .bbox(bbox)
                    .build());
        }
        return out;
    }

    private String toJson(Object o) {
        try {
            return objectMapper.writeValueAsString(o);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    private Map<String, Integer> fromJsonMap(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (Exception e) {
            return Map.of();
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> fromJsonList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, List.class);
        } catch (Exception e) {
            return List.of();
        }
    }

    private Integer toInt(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.intValue();
        return Integer.parseInt(o.toString());
    }

    private Double toDouble(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.doubleValue();
        return Double.parseDouble(o.toString());
    }
}
