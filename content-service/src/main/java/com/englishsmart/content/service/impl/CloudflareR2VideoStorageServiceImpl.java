package com.englishsmart.content.service.impl;

import com.englishsmart.content.service.VideoStorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Slf4j
@Service
public class CloudflareR2VideoStorageServiceImpl implements VideoStorageService {

    private final S3Client r2Client;
    private final String bucketName;
    private final String publicUrl;

    private static final List<String> ALLOWED_VIDEO_EXTENSIONS = Arrays.asList(
            ".mp4", ".mov", ".avi", ".mkv", ".webm", ".m4v"
    );

    private static final Pattern DIACRITICAL_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    public CloudflareR2VideoStorageServiceImpl(
            @Autowired(required = false) @Qualifier("cloudflareR2Client") S3Client r2Client,
            @Value("${cloudflare.r2.bucket-name:}") String bucketName,
            @Value("${cloudflare.r2.public-url:}") String publicUrl
    ) {
        this.r2Client = r2Client;
        this.bucketName = bucketName;
        this.publicUrl = publicUrl;
    }

    @Override
    public boolean isR2Configured() {
        return r2Client != null && StringUtils.hasText(bucketName);
    }

    @Override
    public String uploadVideo(MultipartFile file, String folder, String customTitle) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File video tải lên không được để trống.");
        }

        String originalFilename = file.getOriginalFilename();
        if (!StringUtils.hasText(originalFilename)) {
            originalFilename = "video.mp4";
        }
        originalFilename = StringUtils.cleanPath(originalFilename);

        String extension = "";
        int dotIdx = originalFilename.lastIndexOf('.');
        if (dotIdx >= 0) {
            extension = originalFilename.substring(dotIdx).toLowerCase();
        }

        if (!ALLOWED_VIDEO_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Định dạng video không được hỗ trợ. Vui lòng chọn MP4, WEBM, MOV, MKV.");
        }

        // Tên file chuẩn hóa theo quy tắc video_[slug]_[yyyyMMdd_HHmmss]_[shortUuid].mp4
        String slug = slugify(StringUtils.hasText(customTitle) ? customTitle : originalFilename.substring(0, Math.max(dotIdx, 0)));
        if (slug.length() > 40) {
            slug = slug.substring(0, 40);
        }
        String timestamp = LocalDateTime.now().format(TIMESTAMP_FORMATTER);
        String shortUuid = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String finalFileName = String.format("video_%s_%s_%s%s", slug, timestamp, shortUuid, extension);

        String safeFolderName = StringUtils.hasText(folder)
                ? folder.replaceAll("^/+", "").replaceAll("/+$", "")
                : "courses/videos";
        String r2Key = safeFolderName + "/" + finalFileName;

        if (!isR2Configured()) {
            log.error("Cloudflare R2 chưa được cấu hình (r2Client hoặc CLOUDFLARE_R2_BUCKET_NAME đang trống).");
            throw new IllegalStateException("Hệ thống chưa cấu hình Cloudflare R2 để lưu trữ video.");
        }

        try {
            log.info("Bắt đầu upload video lên Cloudflare R2: Bucket='{}', Key='{}', Size={} bytes",
                    bucketName, r2Key, file.getSize());

            String contentType = file.getContentType();
            if (!StringUtils.hasText(contentType)) {
                contentType = "video/mp4";
            }

            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName.trim())
                    .key(r2Key)
                    .contentType(contentType)
                    .build();

            r2Client.putObject(putObjectRequest, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

            String finalUrl;
            if (StringUtils.hasText(publicUrl)) {
                String cleanBase = publicUrl.trim().replaceAll("/+$", "");
                finalUrl = cleanBase + "/" + r2Key;
            } else {
                finalUrl = String.format("https://%s.r2.cloudflarestorage.com/%s", bucketName.trim(), r2Key);
            }

            log.info("Upload video thành công lên Cloudflare R2: {}", finalUrl);
            return finalUrl;
        } catch (Exception e) {
            log.error("Lỗi khi upload video lên Cloudflare R2: {}", e.getMessage(), e);
            throw new IOException("Không thể upload video lên Cloudflare R2: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteVideo(String videoUrl) {
        if (!StringUtils.hasText(videoUrl) || !isR2Configured()) {
            return false;
        }

        // Bỏ qua nếu đây là link YouTube, Vimeo hoặc link bên ngoài
        if (videoUrl.contains("youtube.com") || videoUrl.contains("youtu.be") || videoUrl.contains("vimeo.com")) {
            log.debug("Bỏ qua xóa video vì là link external: {}", videoUrl);
            return false;
        }

        String key = extractKeyFromUrl(videoUrl);
        if (!StringUtils.hasText(key)) {
            log.warn("Không thể trích xuất R2 Key từ URL video: {}", videoUrl);
            return false;
        }

        try {
            log.info("Bắt đầu xóa video trên Cloudflare R2: Bucket='{}', Key='{}'", bucketName, key);
            DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                    .bucket(bucketName.trim())
                    .key(key)
                    .build();

            r2Client.deleteObject(deleteObjectRequest);
            log.info("Đã xóa video thành công trên Cloudflare R2: Key='{}'", key);
            return true;
        } catch (Exception e) {
            log.error("Lỗi khi xóa video trên Cloudflare R2 với Key='{}': {}", key, e.getMessage(), e);
            return false;
        }
    }

    private String extractKeyFromUrl(String videoUrl) {
        if (StringUtils.hasText(publicUrl)) {
            String cleanBase = publicUrl.trim().replaceAll("/+$", "") + "/";
            if (videoUrl.startsWith(cleanBase)) {
                return videoUrl.substring(cleanBase.length());
            }
        }

        // Trường hợp URL dạng https://<bucket>.r2.cloudflarestorage.com/<key>
        String s3Format = bucketName.trim() + ".r2.cloudflarestorage.com/";
        int idx = videoUrl.indexOf(s3Format);
        if (idx != -1) {
            return videoUrl.substring(idx + s3Format.length());
        }

        // Nếu URL chứa 'courses/' hoặc 'videos/'
        int coursesIdx = videoUrl.indexOf("courses/");
        if (coursesIdx != -1) {
            return videoUrl.substring(coursesIdx);
        }

        return null;
    }

    private String slugify(String input) {
        if (!StringUtils.hasText(input)) {
            return "untitled";
        }
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD);
        String withoutDiacritics = DIACRITICAL_MARKS.matcher(normalized).replaceAll("");
        String slug = withoutDiacritics.replace("đ", "d").replace("Đ", "d")
                .toLowerCase()
                .replaceAll("[^a-z0-9]", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_|_$", "");
        return StringUtils.hasText(slug) ? slug : "video";
    }
}
