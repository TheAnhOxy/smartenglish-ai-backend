package com.englishsmart.content.service;

import com.englishsmart.content.dto.request.WordRequestDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.dto.response.WordResponseDTO;

import com.englishsmart.content.dto.response.TopicResponseDTO;

import java.util.List;

public interface WordService {
    PageResponseDTO<WordResponseDTO> getWords(String search, String partOfSpeech, Long topicId, String sortBy, int page, int size);
    WordResponseDTO getWordById(Long id);
    WordResponseDTO createWord(WordRequestDTO request);
    WordResponseDTO updateWord(Long id, WordRequestDTO request);
    List<WordResponseDTO> importWords(List<WordRequestDTO> requests);
    List<String> checkDuplicateWords(List<String> words);
    void deleteWord(Long id);
    List<TopicResponseDTO> getTopics();
    void syncTopicWordCounts();
    com.englishsmart.content.dto.response.WordExtractDTO autoLookup(String word);
    WordResponseDTO autoLookupAndSave(String word);
}
