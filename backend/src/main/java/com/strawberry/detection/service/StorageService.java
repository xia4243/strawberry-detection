package com.strawberry.detection.service;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.UUID;

@Service
@Slf4j
public class StorageService {

    @Value("${app.storage.upload-dir}")
    private String uploadDir;

    @PostConstruct
    public void init() throws IOException {
        Path dir = Paths.get(uploadDir);
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
            log.info("Created upload directory: {}", dir.toAbsolutePath());
        }
    }

    public static class StoredFile {
        public final String storedFilename;
        public final String relativePath;
        public final String absolutePath;

        public StoredFile(String storedFilename, String relativePath, String absolutePath) {
            this.storedFilename = storedFilename;
            this.relativePath = relativePath;
            this.absolutePath = absolutePath;
        }
    }

    /**
     * 存图：按日期分目录，文件名用 UUID 避免冲突。
     */
    public StoredFile store(MultipartFile file) throws IOException {
        String dateDir = LocalDate.now().toString(); // 2026-05-28
        Path targetDir = Paths.get(uploadDir, dateDir);
        Files.createDirectories(targetDir);

        String original = file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload";
        String ext = "";
        int dot = original.lastIndexOf('.');
        if (dot > 0) {
            ext = original.substring(dot);
        }
        String stored = UUID.randomUUID().toString().replace("-", "") + ext;
        Path target = targetDir.resolve(stored);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        String relative = dateDir + "/" + stored; // 给前端用的相对路径
        return new StoredFile(stored, relative, target.toAbsolutePath().toString());
    }
}
