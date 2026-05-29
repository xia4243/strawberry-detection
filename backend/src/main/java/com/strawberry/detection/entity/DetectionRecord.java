package com.strawberry.detection.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "detection_records")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DetectionRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 关联用户（可为 null：未登录的检测；登录后属于该用户）
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false, length = 255)
    private String originalFilename;

    @Column(nullable = false, length = 255)
    private String storedFilename;

    @Column(nullable = false, length = 500)
    private String filePath;

    @Column(length = 100)
    private String contentType;

    @Column
    private Long fileSize;

    @Column
    private Integer imageWidth;

    @Column
    private Integer imageHeight;

    @Column
    private Integer totalDetections;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String summaryJson;     // 各类计数 JSON 串

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String detectionsJson;  // 完整 detections JSON

    @Column
    private Double confThreshold;

    @Column
    private Double iouThreshold;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
