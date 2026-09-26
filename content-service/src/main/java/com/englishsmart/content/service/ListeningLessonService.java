package com.englishsmart.content.service;

import com.englishsmart.content.dto.request.ListeningLessonFilterDTO;
import com.englishsmart.content.dto.request.ListeningLessonRequestDTO;
import com.englishsmart.content.dto.response.ListeningLessonResponseDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;

import java.util.List;
import java.util.Map;

public interface ListeningLessonService {

    PageResponseDTO<ListeningLessonResponseDTO> getLessons(ListeningLessonFilterDTO filter);

    ListeningLessonResponseDTO getLessonById(Long id);

    ListeningLessonResponseDTO createLesson(ListeningLessonRequestDTO request, String authorName, String authorEmail);

    ListeningLessonResponseDTO updateLesson(Long id, ListeningLessonRequestDTO request);

    ListeningLessonResponseDTO togglePublish(Long id);

    ListeningLessonResponseDTO duplicateLesson(Long id, String authorName, String authorEmail);

    void deleteLesson(Long id, String deletedBy);

    ListeningLessonResponseDTO restoreLesson(Long id);

    void permanentDeleteLesson(Long id);

    Map<String, Object> getStatistics();

    List<String> getTopics();

    List<String> getCategories();

    List<ListeningLessonResponseDTO> getPublishedLessons(String cefrLevel, String topic);
}
