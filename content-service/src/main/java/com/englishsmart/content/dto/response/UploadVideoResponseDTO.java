package com.englishsmart.content.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UploadVideoResponseDTO {
    private String url;
    private String fileName;
    private Long size;
    private Boolean isR2;
    private String message;
}
