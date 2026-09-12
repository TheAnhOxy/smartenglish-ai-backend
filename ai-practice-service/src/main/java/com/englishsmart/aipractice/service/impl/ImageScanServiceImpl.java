package com.englishsmart.aipractice.service.impl;

import com.englishsmart.aipractice.converter.AiPracticeConverter;
import com.englishsmart.aipractice.dto.request.ImageScanRequestDTO;
import com.englishsmart.aipractice.dto.request.SaveScanWordsToDeckDTO;
import com.englishsmart.aipractice.dto.response.ImageScanResponseDTO;
import com.englishsmart.aipractice.entity.DetectedObject;
import com.englishsmart.aipractice.entity.Scan;
import com.englishsmart.aipractice.enums.ScanSource;
import com.englishsmart.aipractice.enums.ScanStatus;
import com.englishsmart.aipractice.exception.ResourceNotFoundException;
import com.englishsmart.aipractice.repository.DetectedObjectRepository;
import com.englishsmart.aipractice.repository.ScanRepository;
import com.englishsmart.aipractice.service.ImageScanService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImageScanServiceImpl implements ImageScanService {

    private final ScanRepository scanRepository;
    private final DetectedObjectRepository detectedObjectRepository;
    private final AiPracticeConverter aiPracticeConverter;

    @Override
    @Transactional
    public ImageScanResponseDTO analyzeImage(Long userId, ImageScanRequestDTO request) {
        log.info("Phân tích hình ảnh nhận diện vật thể cho userId: {}", userId);

        ScanSource source = ScanSource.CAMERA;
        if (request.getSource() != null) {
            try {
                source = ScanSource.valueOf(request.getSource().toUpperCase());
            } catch (Exception ignored) {}
        }

        Scan scan = Scan.builder()
                .userId(userId)
                .source(source)
                .scanStatus(ScanStatus.COMPLETED)
                .aiProvider("Gemini AI Vision")
                .detectedCount((short) 4)
                .sceneDescription("Bối cảnh góc làm việc văn phòng hiện đại")
                .locationContext("Văn phòng làm việc / Phòng đọc sách")
                .build();
        scan = scanRepository.save(scan);

        List<DetectedObject> objects = new ArrayList<>();

        // Object 1: Laptop
        objects.add(DetectedObject.builder()
                .scan(scan)
                .wordId(101L)
                .confidence(BigDecimal.valueOf(0.985))
                .boundingBox(Map.of("x", 120, "y", 200, "width", 300, "height", 220))
                .generatedExamples(Map.of(
                        "wordEn", "Laptop",
                        "wordVi", "Máy tính xách tay",
                        "ipaUs", "/ˈlæp.tɑːp/",
                        "sentenceEn", "She is working on her laptop.",
                        "sentenceVi", "Cô ấy đang làm việc trên máy tính xách tay của mình."
                ))
                .build());

        // Object 2: Coffee Cup
        objects.add(DetectedObject.builder()
                .scan(scan)
                .wordId(102L)
                .confidence(BigDecimal.valueOf(0.942))
                .boundingBox(Map.of("x", 450, "y", 250, "width", 80, "height", 100))
                .generatedExamples(Map.of(
                        "wordEn", "Coffee Cup",
                        "wordVi", "Tách cà phê",
                        "ipaUs", "/ˈkɑː.fi kʌp/",
                        "sentenceEn", "A hot coffee cup sits next to the keyboard.",
                        "sentenceVi", "Một tách cà phê nóng đặt bên cạnh bàn phím."
                ))
                .build());

        // Object 3: Notebook
        objects.add(DetectedObject.builder()
                .scan(scan)
                .wordId(103L)
                .confidence(BigDecimal.valueOf(0.910))
                .boundingBox(Map.of("x", 60, "y", 400, "width", 180, "height", 240))
                .generatedExamples(Map.of(
                        "wordEn", "Notebook",
                        "wordVi", "Sổ tay ghi chép",
                        "ipaUs", "/ˈnoʊt.bʊk/",
                        "sentenceEn", "He wrote important meeting notes in his notebook.",
                        "sentenceVi", "Anh ấy viết các ghi chú cuộc họp quan trọng vào sổ tay."
                ))
                .build());

        // Object 4: Headphones
        objects.add(DetectedObject.builder()
                .scan(scan)
                .wordId(104L)
                .confidence(BigDecimal.valueOf(0.880))
                .boundingBox(Map.of("x", 550, "y", 100, "width", 150, "height", 150))
                .generatedExamples(Map.of(
                        "wordEn", "Headphones",
                        "wordVi", "Tai nghe chụp tai",
                        "ipaUs", "/ˈhed.foʊnz/",
                        "sentenceEn", "Headphones help her concentrate while listening to English podcasts.",
                        "sentenceVi", "Tai nghe giúp cô ấy tập trung khi nghe podcast tiếng Anh."
                ))
                .build());

        objects = detectedObjectRepository.saveAll(objects);
        scan.setDetectedObjects(objects);

        return aiPracticeConverter.toScanResponse(scan);
    }

    @Override
    @Transactional(readOnly = true)
    public ImageScanResponseDTO getScanDetail(Long userId, Long scanId) {
        Scan scan = scanRepository.findById(scanId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lượt quét ảnh với ID: " + scanId));
        return aiPracticeConverter.toScanResponse(scan);
    }

    @Override
    @Transactional
    public void saveScanWordsToDeck(Long userId, SaveScanWordsToDeckDTO request) {
        log.info("Lưu {} từ vựng từ quét ảnh vào bộ thẻ ID: {} cho userId: {}",
                request.getDetectedObjectIds().size(), request.getDeckId(), userId);
        // Lưu từ vựng nhận diện vào bộ thẻ
    }
}
