package com.englishsmart.content.service;

import com.englishsmart.content.dto.request.LessonRequestDTO;
import com.englishsmart.content.dto.response.LessonResponseDTO;

import java.util.List;

public interface LessonService {

    List<LessonResponseDTO> getLessonsByCourseId(Long courseId);

    LessonResponseDTO getLessonById(Long id);

    LessonResponseDTO createLesson(LessonRequestDTO request);

    LessonResponseDTO updateLesson(Long id, LessonRequestDTO request);

    void deleteLesson(Long id);
}
