package com.englishsmart.aipractice.controller;

import com.englishsmart.aipractice.dto.request.ImageScanRequestDTO;
import com.englishsmart.aipractice.dto.request.SaveScanWordsToDeckDTO;
import com.englishsmart.aipractice.dto.response.ApiResponse;
import com.englishsmart.aipractice.dto.response.ImageScanResponseDTO;
import com.englishsmart.aipractice.service.ImageScanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/ai-practice/image-scan")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Image Scan & Object Recognition", description = "APIs quét ảnh từ thiết bị, nhận diện vật thể (tối đa 5 vật thể) và lưu từ vựng vào bộ thẻ")
public class ImageScanController {

    private final ImageScanService imageScanService;

    @Operation(summary = "Phân tích hình ảnh chụp/tải lên và nhận diện các vật thể (Object Recognition)")
    @PostMapping("/analyze")
    public ResponseEntity<ApiResponse> analyzeImage(
            @RequestParam(defaultValue = "1") Long userId,
            @RequestBody ImageScanRequestDTO request
    ) {
        ImageScanResponseDTO scanResult = imageScanService.analyzeImage(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Nhận diện hình ảnh và vật thể thành công")
                .data(scanResult)
                .build());
    }

    @Operation(summary = "Xem chi tiết lượt quét ảnh và các vật thể đã nhận diện theo ID")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse> getScanDetail(
            @RequestParam(defaultValue = "1") Long userId,
            @PathVariable("id") Long scanId
    ) {
        ImageScanResponseDTO scanResult = imageScanService.getScanDetail(userId, scanId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thông tin lượt quét ảnh thành công")
                .data(scanResult)
                .build());
    }

    @Operation(summary = "Lưu danh sách từ vựng từ các vật thể đã nhận diện vào bộ thẻ Flashcard")
    @PostMapping("/save-to-deck")
    public ResponseEntity<ApiResponse> saveScanWordsToDeck(
            @RequestParam(defaultValue = "1") Long userId,
            @Valid @RequestBody SaveScanWordsToDeckDTO request
    ) {
        imageScanService.saveScanWordsToDeck(userId, request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lưu các từ vựng đã nhận diện vào bộ thẻ thành công")
                .build());
    }
}
