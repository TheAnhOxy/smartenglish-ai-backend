package com.englishsmart.content.controller;

import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.S3StatusResponseDTO;
import com.englishsmart.content.dto.response.UploadImageResponseDTO;
import com.englishsmart.content.service.StorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Slf4j
@RestController
@RequestMapping({"/admin/upload", "/admin/courses/upload"})
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Admin Upload Controller", description = "APIs Tải lên hình ảnh và tệp tin lên AWS S3")
public class AdminUploadController {

    private final StorageService storageService;

    @Operation(summary = "Tải lên hình ảnh (ảnh bìa khóa học, thumbnail...)")
    @PostMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UploadImageResponseDTO>> uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", defaultValue = "courses/thumbnails") String folder
    ) {
        try {
            String uploadedUrl = storageService.uploadFile(file, folder);
            boolean isS3 = storageService.isS3Configured();

            UploadImageResponseDTO responseDTO = UploadImageResponseDTO.builder()
                    .url(uploadedUrl)
                    .fileName(file.getOriginalFilename())
                    .size(file.getSize())
                    .isS3(isS3)
                    .message(isS3
                            ? "Đã lưu trữ thành công trên AWS S3"
                            : "Đã tạo preview ảnh tạm thời (vui lòng điền AWS_ACCESS_KEY_ID & AWS_S3_BUCKET_NAME vào .env để lưu vĩnh viễn trên S3)")
                    .build();

            return ResponseEntity.ok(ApiResponse.<UploadImageResponseDTO>builder()
                    .status(HttpStatus.OK.value())
                    .message(isS3 ? "Tải lên AWS S3 thành công" : "Tải ảnh lên thành công (chế độ tạm thời)")
                    .data(responseDTO)
                    .build());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.<UploadImageResponseDTO>builder()
                    .status(HttpStatus.BAD_REQUEST.value())
                    .message(e.getMessage())
                    .build());
        } catch (IOException e) {
            log.error("Lỗi khi tải ảnh lên: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiResponse.<UploadImageResponseDTO>builder()
                    .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                    .message("Không thể xử lý file tải lên: " + e.getMessage())
                    .build());
        }
    }

    @Operation(summary = "Kiểm tra trạng thái cấu hình AWS S3")
    @GetMapping("/status")
    public ResponseEntity<ApiResponse<S3StatusResponseDTO>> getS3Status() {
        boolean configured = storageService.isS3Configured();
        S3StatusResponseDTO responseDTO = S3StatusResponseDTO.builder()
                .isConfigured(configured)
                .description(configured
                        ? "AWS S3 đã sẵn sàng kết nối và lưu trữ file."
                        : "AWS S3 chưa được cấu hình. Vui lòng cấu hình AWS_ACCESS_KEY_ID, AWS_SECRET_ACCESS_KEY, AWS_S3_BUCKET_NAME trong file .env")
                .build();

        return ResponseEntity.ok(ApiResponse.<S3StatusResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Trạng thái cấu hình AWS S3")
                .data(responseDTO)
                .build());
    }
}
