package com.englishsmart.content.service;

import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

public interface VideoStorageService {
    String uploadVideo(MultipartFile file, String folder, String customTitle) throws IOException;
    boolean deleteVideo(String videoUrl);
    boolean isR2Configured();
}
