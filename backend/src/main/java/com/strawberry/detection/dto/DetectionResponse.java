package com.strawberry.detection.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "検出結果レスポンス / Detection result response")
public class DetectionResponse {

    @Schema(description = "レコード ID / Record ID", example = "42")
    private Long id;

    @Schema(description = "画像 URL / Image URL accessible by the frontend",
            example = "/api/uploads/2026/05/27/uuid.jpg")
    private String imageUrl;

    @Schema(description = "アップロード時のファイル名 / Original uploaded filename",
            example = "strawberry_field_01.jpg")
    private String originalFilename;

    @JsonProperty("image_size")
    @Schema(description = "画像サイズ [幅, 高さ] / Image size [width, height]",
            example = "[1920, 1080]")
    private List<Integer> imageSize;

    @Schema(description = "検出された合計数 / Total number of detections", example = "12")
    private Integer total;

    @Schema(description = """
            クラス別検出数 / Per-class detection counts.
            MS = Mature / FDS = Fully Developed / FS = Flowering / TS = Turning
            """,
            example = "{\"MS\": 5, \"FDS\": 3, \"FS\": 2, \"TS\": 2}")
    private Map<String, Integer> summary;

    @Schema(description = "検出 bounding box のリスト / List of detection boxes")
    private List<Detection> detections;

    @Schema(description = "作成日時 / Created at")
    private LocalDateTime createdAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "単一の検出 / A single detection bounding box")
    public static class Detection {
        @JsonProperty("class_id")
        @Schema(description = "クラス ID (0-3) / Class index", example = "0")
        private Integer classId;

        @JsonProperty("class_name")
        @Schema(description = "クラス名 (英語) / Class name in English",
                example = "MS", allowableValues = {"MS", "FDS", "FS", "TS"})
        private String className;

        @JsonProperty("class_name_jp")
        @Schema(description = "クラス名 (日本語) / Class name in Japanese",
                example = "成熟期")
        private String classNameJp;

        @Schema(description = "信頼度 0.0-1.0 / Confidence score", example = "0.873")
        private Double confidence;

        @Schema(description = "Bounding box [x1, y1, x2, y2] (左上から右下の座標 / pixel coords)",
                example = "[120.5, 80.3, 360.0, 240.7]")
        private List<Double> bbox;
    }
}
