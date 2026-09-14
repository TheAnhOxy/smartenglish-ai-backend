package com.englishsmart.content.service;

import com.englishsmart.content.dto.response.WordExtractDTO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

public interface GeminiAiService {
    List<WordExtractDTO> extractVocabularyFromPdf(MultipartFile file);
    Map<String, Object> generateLessonBlocks(String prompt, String lessonType, String currentTitle);
}
