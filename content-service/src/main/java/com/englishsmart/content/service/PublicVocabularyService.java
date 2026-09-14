package com.englishsmart.content.service;

import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.dto.response.TopicExploreResponseDTO;
import com.englishsmart.content.dto.response.WordDetailResponseDTO;

import java.util.List;

public interface PublicVocabularyService {

    WordDetailResponseDTO lookupWord(String wordText);

    WordDetailResponseDTO getWordById(Long id);

    PageResponseDTO<WordDetailResponseDTO> searchWords(String search, String partOfSpeech, Long topicId, String cefrLevel, int page, int size);

    PageResponseDTO<WordDetailResponseDTO> exploreWords(Long topicId, String cefrLevel, int page, int size);

    List<TopicExploreResponseDTO> getTopics();
}
