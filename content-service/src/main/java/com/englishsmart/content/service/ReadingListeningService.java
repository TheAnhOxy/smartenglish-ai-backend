package com.englishsmart.content.service;

import com.englishsmart.content.dto.response.ListeningLessonResponseDTO;
import com.englishsmart.content.dto.response.ReadingPassageResponseDTO;

import java.util.List;

public interface ReadingListeningService {

    List<ReadingPassageResponseDTO> getReadingPassages(String cefrLevel, Long topicId);

    ReadingPassageResponseDTO getReadingPassageDetail(Long id);

    ReadingPassageResponseDTO createReadingPassage(com.englishsmart.content.dto.request.ReadingPassageRequestDTO request);

    ReadingPassageResponseDTO updateReadingPassage(Long id, com.englishsmart.content.dto.request.ReadingPassageRequestDTO request);

    void deleteReadingPassage(Long id);

    List<ListeningLessonResponseDTO> getListeningLessons(String cefrLevel, Long topicId);

    ListeningLessonResponseDTO getListeningLessonDetail(Long id);

    ListeningLessonResponseDTO createListeningLesson(com.englishsmart.content.dto.request.ListeningLessonRequestDTO request);

    ListeningLessonResponseDTO updateListeningLesson(Long id, com.englishsmart.content.dto.request.ListeningLessonRequestDTO request);

    void deleteListeningLesson(Long id);
}

