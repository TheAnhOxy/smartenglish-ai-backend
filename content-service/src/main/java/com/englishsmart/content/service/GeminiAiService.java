package com.englishsmart.content.service;

import com.englishsmart.content.dto.response.WordExtractDTO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

public interface GeminiAiService {
    List<WordExtractDTO> extractVocabularyFromPdf(MultipartFile file);
    Map<String, Object> generateLessonBlocks(String prompt, String lessonType, String currentTitle);
    String chat(List<Map<String, Object>> messages, String userRole);
    Map<String, Object> generateContent(String type, String topic, String level, int questionCount);

    /** Như trên, kèm yêu cầu sư phạm bổ sung của giáo viên/quản trị viên (có thể rỗng). */
    /** Dịch từ/cụm từ tiếng Anh sang tiếng Việt: {"translation": "...", "note": "..."}; null nếu không gọi được AI. */
    default Map<String, Object> translatePhrase(String text) {
        return null;
    }

    default Map<String, Object> generateContent(String type, String topic, String level, int questionCount, String instructions) {
        return generateContent(type, topic, level, questionCount);
    }
    Map<String, Object> generateCurriculum(String topic, String level, String courseType);
    WordExtractDTO lookupAndEnrichWord(String wordText);
}
