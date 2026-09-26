package com.englishsmart.content.service;

import com.englishsmart.content.dto.request.GrammarLessonFilterDTO;
import com.englishsmart.content.dto.request.GrammarLessonRequestDTO;
import com.englishsmart.content.dto.response.GrammarLessonResponseDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;

import java.util.List;

public interface GrammarLessonService {

    PageResponseDTO<GrammarLessonResponseDTO> getLessons(GrammarLessonFilterDTO filter);

    GrammarLessonResponseDTO getLessonById(Long id);

    GrammarLessonResponseDTO createLesson(GrammarLessonRequestDTO request);

    GrammarLessonResponseDTO updateLesson(Long id, GrammarLessonRequestDTO request);

    GrammarLessonResponseDTO togglePublish(Long id);

    /** Xóa mềm bài học (đưa vào thùng rác) */
    void deleteLesson(Long id);

    /** Khôi phục bài học từ thùng rác */
    GrammarLessonResponseDTO restoreLesson(Long id);

    /** Xóa vĩnh viễn bài học khỏi CSDL */
    void permanentDeleteLesson(Long id);

    GrammarLessonResponseDTO duplicateLesson(Long id, String authorName, String authorEmail);

    List<String> getTopics();

    long getTrashCount();
}
