package com.englishsmart.content.service;

import com.englishsmart.content.dto.request.PronunciationLessonRequestDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.dto.response.PronunciationLessonResponseDTO;

public interface PronunciationLessonService {

    PageResponseDTO<PronunciationLessonResponseDTO> getLessons(
            String search, String category, String cefrLevel, String status,
            String sortBy, int page, int size, boolean trash
    );

    default PageResponseDTO<PronunciationLessonResponseDTO> getLessons(
            String search, String category, String cefrLevel, String status,
            String sortBy, int page, int size
    ) {
        return getLessons(search, category, cefrLevel, status, sortBy, page, size, false);
    }

    PronunciationLessonResponseDTO getLessonById(Long id);

    PronunciationLessonResponseDTO createLesson(PronunciationLessonRequestDTO request);

    PronunciationLessonResponseDTO updateLesson(Long id, PronunciationLessonRequestDTO request);

    PronunciationLessonResponseDTO togglePublish(Long id);

    void deleteLesson(Long id);

    PronunciationLessonResponseDTO restoreLesson(Long id);

    void permanentDeleteLesson(Long id);

    long getTrashCount();
}

