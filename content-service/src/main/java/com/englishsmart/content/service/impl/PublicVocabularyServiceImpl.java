package com.englishsmart.content.service.impl;

import com.englishsmart.content.converter.PublicVocabularyConverter;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.dto.response.TopicExploreResponseDTO;
import com.englishsmart.content.dto.response.WordDetailResponseDTO;
import com.englishsmart.content.entity.Topic;
import com.englishsmart.content.entity.Word;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.englishsmart.content.repository.TopicRepository;
import com.englishsmart.content.repository.WordRepository;
import com.englishsmart.content.service.PublicVocabularyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PublicVocabularyServiceImpl implements PublicVocabularyService {

    private final WordRepository wordRepository;
    private final TopicRepository topicRepository;
    private final PublicVocabularyConverter publicVocabularyConverter;

    @Override
    @Transactional(readOnly = true)
    public WordDetailResponseDTO lookupWord(String wordText) {
        log.info("Tra cứu từ vựng: {}", wordText);
        Word word = wordRepository.findByWordIgnoreCase(wordText.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy từ vựng: " + wordText));
        return publicVocabularyConverter.toWordDetailResponse(word);
    }

    @Override
    @Transactional(readOnly = true)
    public WordDetailResponseDTO getWordById(Long id) {
        Word word = wordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy từ vựng với ID: " + id));
        return publicVocabularyConverter.toWordDetailResponse(word);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseDTO<WordDetailResponseDTO> searchWords(String search, String partOfSpeech, Long topicId, String cefrLevel, int page, int size) {
        log.info("Tìm kiếm từ vựng với keyword: {}, topicId: {}, cefrLevel: {}", search, topicId, cefrLevel);
        Pageable pageable = PageRequest.of(Math.max(0, page - 1), Math.max(1, size), Sort.by("word").ascending());

        Page<Word> wordPage = wordRepository.searchWords(search, partOfSpeech, topicId, pageable);

        List<WordDetailResponseDTO> content = wordPage.getContent().stream()
                .filter(w -> cefrLevel == null || cefrLevel.isBlank() || cefrLevel.equalsIgnoreCase(w.getCefrLevel()))
                .map(publicVocabularyConverter::toWordDetailResponse)
                .collect(Collectors.toList());

        return PageResponseDTO.<WordDetailResponseDTO>builder()
                .page(page)
                .size(size)
                .total(wordPage.getTotalElements())
                .totalPages(wordPage.getTotalPages())
                .items(content)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseDTO<WordDetailResponseDTO> exploreWords(Long topicId, String cefrLevel, int page, int size) {
        return searchWords(null, null, topicId, cefrLevel, page, size);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TopicExploreResponseDTO> getTopics() {
        log.info("Lấy danh sách các chủ đề từ vựng");
        List<Topic> topics = topicRepository.findAll(Sort.by("sortOrder").ascending());
        return topics.stream()
                .filter(t -> t.getIsActive() == null || t.getIsActive())
                .map(publicVocabularyConverter::toTopicResponse)
                .collect(Collectors.toList());
    }
}
