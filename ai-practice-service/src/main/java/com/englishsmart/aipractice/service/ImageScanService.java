package com.englishsmart.aipractice.service;

import com.englishsmart.aipractice.dto.request.ImageScanRequestDTO;
import com.englishsmart.aipractice.dto.request.SaveScanWordsToDeckDTO;
import com.englishsmart.aipractice.dto.response.ImageScanResponseDTO;

public interface ImageScanService {

    ImageScanResponseDTO analyzeImage(Long userId, ImageScanRequestDTO request);

    ImageScanResponseDTO getScanDetail(Long userId, Long scanId);

    void saveScanWordsToDeck(Long userId, SaveScanWordsToDeckDTO request);
}
