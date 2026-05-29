package com.strawberry.detection.service;

import com.strawberry.detection.dto.DetectionResponse;
import com.strawberry.detection.entity.DetectionRecord;
import com.strawberry.detection.repository.DetectionRecordRepository;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.HorizontalAlignment;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class PdfReportService {

    private final DetectionRecordRepository recordRepository;
    private final DetectionService detectionService;
    private final AiServiceClient aiServiceClient;

    @Value("${app.storage.upload-dir}")
    private String uploadDir;

    /** 单张检测的 PDF 报告 */
    public byte[] generateSingleReport(Long recordId) throws IOException {
        DetectionRecord r = recordRepository.findById(recordId)
                .orElseThrow(() -> new IllegalArgumentException("Record not found: " + recordId));
        DetectionResponse resp = detectionService.getById(recordId)
                .orElseThrow(() -> new IllegalArgumentException("Record not found"));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (PdfWriter writer = new PdfWriter(out);
             PdfDocument pdf = new PdfDocument(writer);
             Document doc = new Document(pdf, PageSize.A4)) {

            renderReportHeader(doc, "Detection Report — Single Image");
            renderRecordSection(doc, r, resp);
        }
        return out.toByteArray();
    }

    /** 批量检测的 PDF 报告（多条 record 一起） */
    public byte[] generateBatchReport(List<Long> recordIds) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (PdfWriter writer = new PdfWriter(out);
             PdfDocument pdf = new PdfDocument(writer);
             Document doc = new Document(pdf, PageSize.A4)) {

            renderReportHeader(doc, String.format("Detection Report — Batch (%d images)", recordIds.size()));

            // 汇总
            int totalDetections = 0;
            Map<String, Integer> aggregateSummary = new java.util.LinkedHashMap<>();
            for (Long id : recordIds) {
                DetectionRecord r = recordRepository.findById(id).orElse(null);
                if (r == null) continue;
                totalDetections += r.getTotalDetections() != null ? r.getTotalDetections() : 0;
                DetectionResponse resp = detectionService.getById(id).orElse(null);
                if (resp != null && resp.getSummary() != null) {
                    for (var e : resp.getSummary().entrySet()) {
                        aggregateSummary.merge(e.getKey(), e.getValue(), Integer::sum);
                    }
                }
            }

            Table summary = new Table(new float[]{2f, 3f}).useAllAvailableWidth();
            summary.addHeaderCell(makeHeaderCell("Aggregate"));
            summary.addHeaderCell(makeHeaderCell("Value"));
            summary.addCell("Total images");
            summary.addCell(String.valueOf(recordIds.size()));
            summary.addCell("Total detections");
            summary.addCell(String.valueOf(totalDetections));
            for (var e : aggregateSummary.entrySet()) {
                summary.addCell("Class " + e.getKey());
                summary.addCell(String.valueOf(e.getValue()));
            }
            doc.add(summary);
            doc.add(new Paragraph(" "));

            // 每张图详细
            int idx = 0;
            for (Long id : recordIds) {
                DetectionRecord r = recordRepository.findById(id).orElse(null);
                DetectionResponse resp = detectionService.getById(id).orElse(null);
                if (r == null || resp == null) continue;
                idx++;
                if (idx > 1) doc.add(new AreaBreak());
                doc.add(new Paragraph(String.format("Image %d / %d", idx, recordIds.size()))
                        .simulateBold().setFontSize(13));
                renderRecordSection(doc, r, resp);
            }
        }
        return out.toByteArray();
    }

    private void renderReportHeader(Document doc, String title) {
        Paragraph t = new Paragraph(title)
                .setFontSize(20).simulateBold()
                .setTextAlignment(TextAlignment.CENTER);
        doc.add(t);

        String generatedAt = java.time.LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        Paragraph subtitle = new Paragraph("Generated: " + generatedAt)
                .setFontSize(9).setFontColor(ColorConstants.GRAY)
                .setTextAlignment(TextAlignment.CENTER);
        doc.add(subtitle);

        Paragraph footer = new Paragraph(
                "Strawberry Detection · YOLOv8 · " +
                        "https://github.com/yourname/strawberry-detection")
                .setFontSize(8).setFontColor(ColorConstants.LIGHT_GRAY)
                .setTextAlignment(TextAlignment.CENTER);
        doc.add(footer);
        doc.add(new Paragraph(" "));
    }

    private void renderRecordSection(Document doc, DetectionRecord r, DetectionResponse resp) {
        // 元数据
        Table meta = new Table(new float[]{2f, 4f}).useAllAvailableWidth();
        meta.setMarginBottom(8f);
        addMetaRow(meta, "ID", r.getId().toString());
        addMetaRow(meta, "Filename", r.getOriginalFilename());
        addMetaRow(meta, "Uploaded", r.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        addMetaRow(meta, "Image size", String.format("%d × %d", resp.getImageSize().get(0), resp.getImageSize().get(1)));
        addMetaRow(meta, "Total detections", String.valueOf(resp.getTotal()));
        addMetaRow(meta, "Conf threshold", String.format("%.2f", r.getConfThreshold()));
        addMetaRow(meta, "IoU threshold", String.format("%.2f", r.getIouThreshold()));
        doc.add(meta);

        // 类别汇总
        if (resp.getSummary() != null && !resp.getSummary().isEmpty()) {
            Paragraph p = new Paragraph("Class summary:").simulateBold().setFontSize(11);
            doc.add(p);
            Table sum = new Table(new float[]{2f, 1f, 4f}).useAllAvailableWidth();
            sum.addHeaderCell(makeHeaderCell("Class"));
            sum.addHeaderCell(makeHeaderCell("Count"));
            sum.addHeaderCell(makeHeaderCell("Description"));
            for (var e : resp.getSummary().entrySet()) {
                sum.addCell(e.getKey());
                sum.addCell(e.getValue().toString());
                sum.addCell(describeClass(e.getKey()));
            }
            doc.add(sum);
            doc.add(new Paragraph(" "));
        }

        // 嵌入原图（如果文件还在）
        try {
            Path imgPath = Paths.get(uploadDir, r.getFilePath());
            if (Files.exists(imgPath)) {
                Image img = new Image(com.itextpdf.io.image.ImageDataFactory.create(imgPath.toString()));
                img.setMaxWidth(420);
                img.setHorizontalAlignment(HorizontalAlignment.CENTER);
                doc.add(new Paragraph("Original image:").simulateBold().setFontSize(11));
                doc.add(img);
                doc.add(new Paragraph(" ").setFontSize(8));
            }
        } catch (Exception e) {
            log.warn("Failed to embed image for record {}: {}", r.getId(), e.getMessage());
        }

        // 详细 detections 表
        if (resp.getDetections() != null && !resp.getDetections().isEmpty()) {
            Paragraph p = new Paragraph("Detections (top 20):").simulateBold().setFontSize(11);
            doc.add(p);
            Table tab = new Table(new float[]{0.6f, 1.5f, 1f, 2.5f}).useAllAvailableWidth();
            tab.addHeaderCell(makeHeaderCell("#"));
            tab.addHeaderCell(makeHeaderCell("Class"));
            tab.addHeaderCell(makeHeaderCell("Conf"));
            tab.addHeaderCell(makeHeaderCell("bbox (x1,y1,x2,y2)"));
            int count = 0;
            for (var d : resp.getDetections()) {
                if (++count > 20) break;
                tab.addCell(String.valueOf(count));
                tab.addCell(d.getClassName());
                tab.addCell(String.format("%.1f%%", d.getConfidence() * 100));
                tab.addCell(String.format("%.0f, %.0f, %.0f, %.0f",
                        d.getBbox().get(0), d.getBbox().get(1),
                        d.getBbox().get(2), d.getBbox().get(3)));
            }
            doc.add(tab);
        }
    }

    private void addMetaRow(Table tab, String key, String val) {
        Cell k = new Cell().add(new Paragraph(key).setFontSize(9))
                .setBackgroundColor(new DeviceRgb(245, 245, 245));
        Cell v = new Cell().add(new Paragraph(val).setFontSize(9));
        tab.addCell(k);
        tab.addCell(v);
    }

    private Cell makeHeaderCell(String text) {
        return new Cell()
                .add(new Paragraph(text).simulateBold().setFontSize(10))
                .setBackgroundColor(new DeviceRgb(238, 90, 90))
                .setFontColor(ColorConstants.WHITE);
    }

    private String describeClass(String cls) {
        return switch (cls) {
            case "MS" -> "Mature Stage (成熟期)";
            case "FDS" -> "Fully Developed Stage (完全成熟期)";
            case "FS" -> "Fruit Stage (結実期)";
            case "TS" -> "Turning Stage (転色期)";
            default -> cls;
        };
    }
}
