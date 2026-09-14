package com.englishsmart.content.service.impl;

import com.englishsmart.content.service.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class S3StorageServiceImpl implements StorageService {

    private final S3Client s3Client;
    private final String bucketName;
    private final String region;

    public S3StorageServiceImpl(
            @Autowired(required = false) S3Client s3Client,
            @Value("${aws.s3.bucket-name:}") String bucketName,
            @Value("${aws.s3.region:ap-southeast-1}") String region
    ) {
        this.s3Client = s3Client;
        this.bucketName = bucketName;
        this.region = region;
    }

    private static final List<String> ALLOWED_EXTENSIONS = Arrays.asList(
            ".jpg", ".jpeg", ".png", ".webp", ".gif", ".svg", ".bmp",
            ".pdf", ".doc", ".docx", ".xls", ".xlsx", ".ppt", ".pptx", ".txt",
            ".zip", ".rar", ".7z", ".mp3", ".wav", ".mp4"
    );

    @Override
    public boolean isS3Configured() {
        return s3Client != null && StringUtils.hasText(bucketName);
    }

    @Override
    public String uploadFile(MultipartFile file, String folder) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File tải lên không được để trống.");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            originalFilename = "upload.jpg";
        }
        originalFilename = StringUtils.cleanPath(originalFilename);

        String extension = "";
        int dotIdx = originalFilename.lastIndexOf('.');
        if (dotIdx >= 0) {
            extension = originalFilename.substring(dotIdx).toLowerCase();
        }

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Định dạng file không được hỗ trợ. Vui lòng chọn ảnh JPG, PNG, WEBP, GIF, SVG.");
        }

        String safeFolderName = StringUtils.hasText(folder) ? folder.replaceAll("^/+", "").replaceAll("/+$", "") : "images";
        String uniqueFileName = UUID.randomUUID().toString() + extension;
        String s3Key = safeFolderName + "/" + uniqueFileName;

        // 1. Nếu AWS S3 đã được cấu hình trong .env -> Upload trực tiếp lên S3
        if (isS3Configured()) {
            try {
                log.info("Bắt đầu upload file lên AWS S3: Bucket='{}', Key='{}', Size={} bytes",
                        bucketName, s3Key, file.getSize());

                String contentType = file.getContentType();
                if (!StringUtils.hasText(contentType)) {
                    contentType = "application/octet-stream";
                }

                PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                        .bucket(bucketName.trim())
                        .key(s3Key)
                        .contentType(contentType)
                        .build();

                s3Client.putObject(putObjectRequest, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

                // Tạo URL công khai của S3
                String s3Url = String.format("https://%s.s3.%s.amazonaws.com/%s", bucketName.trim(), region.trim(), s3Key);
                log.info("Upload file thành công lên AWS S3: {}", s3Url);
                return s3Url;
            } catch (Exception e) {
                log.error("Lỗi khi upload file lên AWS S3: {}", e.getMessage(), e);
                throw new IOException("Không thể upload tệp lên AWS S3: " + e.getMessage(), e);
            }
        }

        // 2. Dự phòng: Khi người dùng chưa kịp điền AWS Credentials vào .env
        log.warn("AWS S3 chưa được cấu hình trong .env (AWS_ACCESS_KEY_ID hoặc AWS_S3_BUCKET_NAME đang để trống). Sử dụng Data URI/lưu trữ tạm thời.");
        
        // Với file dung lượng <= 2MB, tạo Data URL để Frontend hiển thị và lưu ngay lập tức
        if (file.getSize() <= 2 * 1024 * 1024) {
            String base64Data = Base64.getEncoder().encodeToString(file.getBytes());
            String mimeType = StringUtils.hasText(file.getContentType()) ? file.getContentType() : "application/octet-stream";
            return String.format("data:%s;base64,%s", mimeType, base64Data);
        }

        // Với file lớn hơn 2MB, lưu vào thư mục cục bộ uploads/
        Path uploadDir = Paths.get("uploads", safeFolderName);
        if (!Files.exists(uploadDir)) {
            Files.createDirectories(uploadDir);
        }
        Path targetPath = uploadDir.resolve(uniqueFileName);
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        return "/uploads/" + safeFolderName + "/" + uniqueFileName;
    }
}
