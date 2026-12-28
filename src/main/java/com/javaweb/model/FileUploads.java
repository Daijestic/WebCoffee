package com.javaweb.model;

import com.javaweb.exception.ApplicationException;
import com.javaweb.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Component
public class FileUploads {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");

    @Value("${upload.path:uploads}")
    private String uploadDir;

    public String fileUpload(MultipartFile multipartFile) throws IOException {
        if (multipartFile.isEmpty()) {
            throw new ApplicationException(ErrorCode.FILE_IS_EMPTY);
        }
        String extension = StringUtils.getFilenameExtension(multipartFile.getOriginalFilename());
        extension = extension == null ? "" : extension.toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new ApplicationException(ErrorCode.FILE_TYPE_INVALID);
        }
        String uploadPath = new File(uploadDir).getAbsolutePath();
        Path directoryPath = Paths.get(uploadPath);
        if (!Files.exists(directoryPath)) {
            Files.createDirectories(directoryPath);
        }
        // Không dùng tên file của client: tránh path traversal và ghi đè file cũ
        String fileName = UUID.randomUUID() + "." + extension;
        Path path = Paths.get(uploadPath, fileName);
        Files.write(path, multipartFile.getBytes());
        return fileName;
    }
}
