package com.englishsmart.content.service;

import com.englishsmart.content.dto.response.WordExtractDTO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface GeminiAiService {
    List<WordExtractDTO> extractVocabularyFromPdf(MultipartFile file);
}
