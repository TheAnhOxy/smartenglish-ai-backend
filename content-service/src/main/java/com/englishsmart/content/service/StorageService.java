package com.englishsmart.content.service;

import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

public interface StorageService {
    /**
     * Upload an image/file to AWS S3 (hoặc fallback lưu trữ nếu S3 chưa cấu hình)
     *
     * @param file the MultipartFile to upload
     * @param folder folder/prefix trên S3, ví dụ: "courses/thumbnails"
     * @return URL truy cập công khai của ảnh
     * @throws IOException nếu lỗi đọc file
     */
    String uploadFile(MultipartFile file, String folder) throws IOException;

    /**
     * Kiểm tra AWS S3 đã được điền đủ cấu hình trong .env hay chưa
     */
    boolean isS3Configured();
}
