package com.strawberry.detection.controller;

import com.strawberry.detection.dto.DetectionResponse;
import com.strawberry.detection.entity.User;
import com.strawberry.detection.service.AiServiceClient;
import com.strawberry.detection.service.DetectionService;
import com.strawberry.detection.service.PdfReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Encoding;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "検出", description = "AI による画像検出と履歴管理 / AI-based image detection and history management")
public class DetectionController {

    private final DetectionService detectionService;
    private final AiServiceClient aiServiceClient;
    private final PdfReportService pdfReportService;

    @Operation(
            summary = "ヘルスチェック / Health check",
            description = "Backend と AI サービスの稼働状況を返します。 / Returns health status of backend and AI service."
    )
    @GetMapping("/health")
    public Map<String, Object> health() {
        boolean aiOk = aiServiceClient.isHealthy();
        return Map.of(
                "status", "ok",
                "backend", "ok",
                "aiService", aiOk ? "ok" : "unavailable"
        );
    }

    @Operation(
            summary = "画像を検出 / Detect a single image",
            description = """
                    画像 1 枚を AI モデル (YOLOv8) に渡し、検出結果を返します。
                    Uploads a single image and runs YOLOv8 detection.
                    結果は DB に保存され、`id` で後から参照できます。
                    """,
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = "multipart/form-data",
                            encoding = @Encoding(name = "file", contentType = "image/jpeg, image/png")
                    )
            )
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "検出成功 / Detection successful"),
            @ApiResponse(responseCode = "400", description = "ファイル不正 / Invalid file"),
            @ApiResponse(responseCode = "503", description = "AI サービス利用不可 / AI service unavailable")
    })
    @PostMapping(value = "/detect", consumes = "multipart/form-data")
    public ResponseEntity<DetectionResponse> detect(
            @Parameter(description = "画像ファイル (JPEG/PNG, max 20MB) / Image file") @RequestParam("file") MultipartFile file,
            @Parameter(description = "信頼度しきい値 0.0-1.0 / Confidence threshold") @RequestParam(value = "conf", defaultValue = "0.25") double conf,
            @Parameter(description = "IoU しきい値 0.0-1.0 / IoU threshold for NMS") @RequestParam(value = "iou", defaultValue = "0.45") double iou,
            Authentication auth
    ) throws IOException {
        Long userId = (auth != null && auth.getPrincipal() instanceof User u) ? u.getId() : null;
        DetectionResponse result = detectionService.detect(file, conf, iou, userId);
        return ResponseEntity.ok(result);
    }

    @Operation(
            summary = "リアルタイム検出（永続化なし） / Realtime detect (no persistence)",
            description = """
                    ブラウザカメラから 1 秒ごとに送られるフレームを処理する軽量エンドポイント。
                    DB 保存・ファイル保存を行わず、AI サービスへそのまま中継し JSON をそのまま返却します。
                    認証不要、認可不要。負荷を最小化する目的でストリーミング系 UI 専用。
                    Lightweight endpoint for live camera frames. Forwards multipart payload directly
                    to the AI service and returns the JSON as-is — no DB, no file storage.
                    """,
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = "multipart/form-data",
                            encoding = @Encoding(name = "file", contentType = "image/jpeg, image/png")
                    )
            )
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "検出成功 / Detection successful"),
            @ApiResponse(responseCode = "400", description = "ファイル不正 / Invalid file"),
            @ApiResponse(responseCode = "503", description = "AI サービス利用不可 / AI service unavailable")
    })
    @PostMapping(value = "/detect/quick", consumes = "multipart/form-data")
    public ResponseEntity<Map<String, Object>> detectQuick(
            @Parameter(description = "画像ファイル (JPEG/PNG) / Image frame") @RequestParam("file") MultipartFile file,
            @Parameter(description = "信頼度しきい値 / Confidence threshold") @RequestParam(value = "conf", defaultValue = "0.25") double conf,
            @Parameter(description = "IoU しきい値 / IoU threshold") @RequestParam(value = "iou", defaultValue = "0.45") double iou
    ) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Empty file");
        }
        String filename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "frame.jpg";
        String contentType = file.getContentType() != null ? file.getContentType() : "image/jpeg";
        Map<String, Object> result = aiServiceClient.detect(
                file.getBytes(),
                filename,
                contentType,
                conf,
                iou
        );
        return ResponseEntity.ok(result);
    }

    @Operation(
            summary = "画像を一括検出 / Batch detect multiple images",
            description = """
                    複数画像を一括アップロードして検出します。失敗は errors にまとめて返却。
                    Uploads multiple images at once. Failures are collected in the `errors` array.
                    """,
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = "multipart/form-data",
                            encoding = @Encoding(name = "files", contentType = "image/jpeg, image/png")
                    )
            )
    )
    @PostMapping(value = "/detect/batch", consumes = "multipart/form-data")
    public ResponseEntity<Map<String, Object>> detectBatch(
            @Parameter(description = "画像ファイル配列 / Array of image files") @RequestParam("files") MultipartFile[] files,
            @RequestParam(value = "conf", defaultValue = "0.25") double conf,
            @RequestParam(value = "iou", defaultValue = "0.45") double iou,
            Authentication auth
    ) {
        Long userId = (auth != null && auth.getPrincipal() instanceof User u) ? u.getId() : null;
        List<DetectionResponse> results = new ArrayList<>();
        List<Map<String, Object>> errors = new ArrayList<>();
        for (MultipartFile f : files) {
            try {
                results.add(detectionService.detect(f, conf, iou, userId));
            } catch (Exception e) {
                errors.add(Map.of(
                        "filename", f.getOriginalFilename() != null ? f.getOriginalFilename() : "(unnamed)",
                        "error", e.getMessage()
                ));
                log.warn("Batch detect failed for {}: {}", f.getOriginalFilename(), e.getMessage());
            }
        }
        return ResponseEntity.ok(Map.of(
                "succeeded", results.size(),
                "failed", errors.size(),
                "results", results,
                "errors", errors
        ));
    }

    @Operation(
            summary = "自分の検出履歴 / My detection history",
            description = "現在ログイン中のユーザーの検出履歴をページネーションで返します。"
    )
    @GetMapping("/me/records")
    public Page<DetectionResponse> myRecords(
            @Parameter(description = "ページ番号 (0 始まり) / Page index, zero-based") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "1 ページあたりの件数 / Page size") @RequestParam(defaultValue = "20") int size,
            Authentication auth
    ) {
        if (auth == null || !(auth.getPrincipal() instanceof User u)) {
            throw new IllegalArgumentException("Not authenticated");
        }
        return detectionService.listMyHistory(u.getId(), page, size);
    }

    @Operation(
            summary = "検出履歴一覧 / List all detection records",
            description = "すべての検出履歴をページネーションで返します。 / Returns all detection records (paginated)."
    )
    @GetMapping("/records")
    public Page<DetectionResponse> listRecords(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return detectionService.listHistory(page, size);
    }

    @Operation(summary = "検出履歴を 1 件取得 / Get one detection record by ID")
    @GetMapping("/records/{id}")
    public ResponseEntity<DetectionResponse> getRecord(
            @Parameter(description = "レコード ID / Record ID") @PathVariable Long id
    ) {
        return detectionService.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "検出履歴を削除 / Delete a detection record by ID")
    @DeleteMapping("/records/{id}")
    public ResponseEntity<Void> deleteRecord(@PathVariable Long id) {
        return detectionService.delete(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    @Operation(
            summary = "公開共有リンク / Public share link",
            description = """
                    認証なしで誰でも閲覧できる公開エンドポイント。ID を知っていれば閲覧可能。
                    Publicly accessible (no auth required). Anyone with the ID can view the record.
                    """
    )
    @GetMapping("/share/{id}")
    public ResponseEntity<DetectionResponse> share(@PathVariable Long id) {
        return detectionService.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(
            summary = "PDF レポートをダウンロード / Download PDF report",
            description = "指定した検出 record の PDF レポートを生成しダウンロードします。"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "PDF バイナリ / PDF binary",
                    content = @Content(mediaType = MediaType.APPLICATION_PDF_VALUE)
            ),
            @ApiResponse(responseCode = "404", description = "レコード未発見 / Record not found")
    })
    @GetMapping("/records/{id}/report.pdf")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Long id) throws IOException {
        byte[] pdf = pdfReportService.generateSingleReport(id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment",
                String.format("detection-report-%d.pdf", id));
        return new ResponseEntity<>(pdf, headers, 200);
    }

    @Operation(
            summary = "履歴を CSV エクスポート / Export records as CSV",
            description = """
                    UTF-8 BOM 付き CSV (Excel で日本語が文字化けしないよう)。
                    CSV (UTF-8 with BOM) so Japanese characters display correctly in Excel.
                    認証時は自分の記録のみ、未認証時は全体を出力。
                    """
    )
    @GetMapping(value = "/records/export.csv", produces = "text/csv;charset=UTF-8")
    public ResponseEntity<String> exportCsv(
            @Parameter(description = "最大件数 / Maximum number of rows") @RequestParam(defaultValue = "1000") int limit,
            Authentication auth
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("﻿");  // UTF-8 BOM
        sb.append("ID,ファイル名,アップロード日時,画像幅,画像高,検出総数,MS,FDS,FS,TS\n");

        // 登录时只导出自己的，未登录导出全局
        var page = (auth != null && auth.getPrincipal() instanceof User u)
                ? detectionService.listMyHistory(u.getId(), 0, limit)
                : detectionService.listHistory(0, limit);

        for (var r : page.getContent()) {
            var s = r.getSummary() != null ? r.getSummary() : java.util.Map.<String, Integer>of();
            sb.append(r.getId()).append(",")
              .append(escapeCsv(r.getOriginalFilename())).append(",")
              .append(r.getCreatedAt().toString().substring(0, 16).replace("T", " ")).append(",")
              .append(r.getImageSize() != null && r.getImageSize().size() > 0 ? r.getImageSize().get(0) : "").append(",")
              .append(r.getImageSize() != null && r.getImageSize().size() > 1 ? r.getImageSize().get(1) : "").append(",")
              .append(r.getTotal() != null ? r.getTotal() : 0).append(",")
              .append(s.getOrDefault("MS", 0)).append(",")
              .append(s.getOrDefault("FDS", 0)).append(",")
              .append(s.getOrDefault("FS", 0)).append(",")
              .append(s.getOrDefault("TS", 0)).append("\n");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv;charset=UTF-8"));
        headers.setContentDispositionFormData("attachment", "records.csv");
        return new ResponseEntity<>(sb.toString(), headers, 200);
    }

    private String escapeCsv(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    @Operation(
            summary = "複数 record を 1 つの PDF にまとめる / Batch PDF report",
            description = "リクエストボディの `ids` 配列に指定したレコード ID を 1 つの PDF にまとめてダウンロード。"
    )
    @PostMapping("/records/batch-report.pdf")
    public ResponseEntity<byte[]> downloadBatchPdf(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "ダウンロード対象のレコード ID 一覧",
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(example = "{\"ids\": [1, 2, 3]}")
                    )
            )
            @RequestBody Map<String, List<Long>> body
    ) throws IOException {
        List<Long> ids = body.getOrDefault("ids", List.of());
        if (ids.isEmpty()) {
            throw new IllegalArgumentException("ids 不能为空");
        }
        byte[] pdf = pdfReportService.generateBatchReport(ids);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "detection-batch-report.pdf");
        return new ResponseEntity<>(pdf, headers, 200);
    }

    @Operation(
            summary = "注釈付き画像 (PNG) をダウンロード / Download annotated PNG",
            description = "検出 bounding box が描画された PNG 画像を返します。"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "PNG バイナリ / PNG binary",
                    content = @Content(mediaType = MediaType.IMAGE_PNG_VALUE)
            ),
            @ApiResponse(responseCode = "404", description = "レコード未発見 / Record not found")
    })
    @GetMapping("/records/{id}/annotated.png")
    public ResponseEntity<byte[]> downloadAnnotated(@PathVariable Long id) throws IOException {
        var record = detectionService.getRawRecord(id)
                .orElseThrow(() -> new IllegalArgumentException("Record not found"));

        byte[] originalBytes = detectionService.readOriginalImage(record);
        byte[] annotated = aiServiceClient.annotate(
                originalBytes,
                record.getOriginalFilename(),
                record.getContentType(),
                record.getConfThreshold() != null ? record.getConfThreshold() : 0.25,
                record.getIouThreshold() != null ? record.getIouThreshold() : 0.45
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.IMAGE_PNG);
        headers.setContentDispositionFormData("attachment",
                String.format("annotated-%d.png", id));
        return new ResponseEntity<>(annotated, headers, 200);
    }
}
