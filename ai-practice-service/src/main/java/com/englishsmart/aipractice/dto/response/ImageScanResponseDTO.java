package com.englishsmart.aipractice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImageScanResponseDTO {

    private Long scanId;
    private String source;
    private String scanStatus;
    private String aiProvider;
    private Short detectedCount;
    private String sceneDescription;
    private String locationContext;
    private OffsetDateTime createdAt;
    private List<DetectedObjectDTO> detectedObjects;
}
