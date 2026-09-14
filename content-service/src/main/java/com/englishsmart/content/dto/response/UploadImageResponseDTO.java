package com.englishsmart.content.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UploadImageResponseDTO {
    private String url;
    private String fileName;
    private Long size;
    private Boolean isS3;
    private String message;
}
