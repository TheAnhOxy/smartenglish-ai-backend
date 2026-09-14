package com.englishsmart.aipractice.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImageScanRequestDTO {

    private String imageBase64;
    private String imageUrl;
    private String source; // CAMERA, GALLERY, NFC_TRIGGER
}
