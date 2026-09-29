package com.englishsmart.content.controller;

import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.UploadImageResponseDTO;
import com.englishsmart.content.dto.response.UploadVideoResponseDTO;
import com.englishsmart.content.service.StorageService;
import com.englishsmart.content.service.VideoStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping({"/admin/upload", "/admin/courses/upload", "/content/upload", "/upload"})
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Admin Upload Controller", description = "APIs Quản trị viên upload tài nguyên đa phương tiện (AWS S3 & Cloudflare R2)")
public class AdminUploadController {

    private final StorageService storageService;
    private final VideoStorageService videoStorageService;

    @Operation(summary = "Kiểm tra trạng thái cấu hình của AWS S3 và Cloudflare R2")
    @GetMapping("/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getUploadStatus() {
        boolean s3Ok = storageService != null && storageService.isS3Configured();
        boolean r2Ok = videoStorageService != null && videoStorageService.isR2Configured();

        Map<String, Object> status = new HashMap<>();
        status.put("s3Configured", s3Ok);
        status.put("s3Description", s3Ok ? "AWS S3 đã sẵn sàng" : "AWS S3 chưa được cấu hình (đang dùng data URI/cục bộ)");
        status.put("r2Configured", r2Ok);
        status.put("r2Description", r2Ok ? "Cloudflare R2 đã sẵn sàng lưu trữ video" : "Cloudflare R2 chưa được cấu hình");

        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy trạng thái dịch vụ lưu trữ thành công")
                .data(status)
                .build());
    }

    @Operation(summary = "Tải ảnh hoặc tài liệu tệp lên AWS S3 (hoặc fallback cục bộ)")
    @PostMapping(value = {"/image", "/file", "/document"}, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UploadImageResponseDTO>> uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", required = false, defaultValue = "community/attachments") String folder
    ) {
        try {
            String url = storageService.uploadFile(file, folder);
            boolean isS3 = storageService.isS3Configured();

            UploadImageResponseDTO response = UploadImageResponseDTO.builder()
                    .url(url)
                    .fileName(file.getOriginalFilename())
                    .size(file.getSize())
                    .isS3(isS3)
                    .message(isS3 ? "Upload ảnh lên AWS S3 thành công" : "Upload ảnh thành công (lưu trữ tạm thời)")
                    .build();

            return ResponseEntity.ok(ApiResponse.<UploadImageResponseDTO>builder()
                    .status(HttpStatus.OK.value())
                    .message("Upload ảnh thành công")
                    .data(response)
                    .build());
        } catch (Exception e) {
            log.error("Lỗi khi upload ảnh: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.<UploadImageResponseDTO>builder()
                            .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                            .message("Lỗi khi upload ảnh: " + e.getMessage())
                            .build());
        }
    }

    @Operation(summary = "Tải video bài giảng lên Cloudflare R2 (0đ phí băng thông streaming)")
    @PostMapping(value = "/video", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UploadVideoResponseDTO>> uploadVideo(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", required = false, defaultValue = "courses/videos") String folder,
            @RequestParam(value = "title", required = false) String title
    ) {
        try {
            String url = videoStorageService.uploadVideo(file, folder, title);
            boolean isR2 = videoStorageService.isR2Configured();

            UploadVideoResponseDTO response = UploadVideoResponseDTO.builder()
                    .url(url)
                    .fileName(file.getOriginalFilename())
                    .size(file.getSize())
                    .isR2(isR2)
                    .message("Tải video lên Cloudflare R2 thành công")
                    .build();

            return ResponseEntity.ok(ApiResponse.<UploadVideoResponseDTO>builder()
                    .status(HttpStatus.OK.value())
                    .message("Upload video thành công")
                    .data(response)
                    .build());
        } catch (Exception e) {
            log.error("Lỗi khi upload video: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.<UploadVideoResponseDTO>builder()
                            .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                            .message("Lỗi khi upload video: " + e.getMessage())
                            .build());
        }
    }

    @Operation(summary = "Xóa video bài giảng trên Cloudflare R2")
    @DeleteMapping("/video")
    public ResponseEntity<ApiResponse<Boolean>> deleteVideo(@RequestParam("videoUrl") String videoUrl) {
        boolean deleted = videoStorageService.deleteVideo(videoUrl);
        return ResponseEntity.ok(ApiResponse.<Boolean>builder()
                .status(HttpStatus.OK.value())
                .message(deleted ? "Đã xóa video trên Cloudflare R2 thành công" : "Bỏ qua hoặc không thể xóa video")
                .data(deleted)
                .build());
    }
}
