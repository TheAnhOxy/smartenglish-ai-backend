package com.englishsmart.content.service.impl;

import com.englishsmart.content.converter.PublicVocabularyConverter;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.dto.response.TopicExploreResponseDTO;
import com.englishsmart.content.dto.response.WordDetailResponseDTO;
import com.englishsmart.content.dto.response.WordResponseDTO;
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
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PublicVocabularyServiceImpl implements PublicVocabularyService {

    private final WordRepository wordRepository;
    private final TopicRepository topicRepository;
    private final PublicVocabularyConverter publicVocabularyConverter;
    private final com.englishsmart.content.service.WordService wordService;

    @Override
    @Transactional
    public WordDetailResponseDTO lookupWord(String wordText) {
        log.info("Tra cứu từ vựng: {}", wordText);
        if (wordText == null || wordText.isBlank()) {
            throw new ResourceNotFoundException("Từ vựng không được để trống");
        }
        String clean = wordText.trim();
        Optional<Word> optWord = wordRepository.findByWordIgnoreCase(clean);
        if (optWord.isPresent()) {
            return publicVocabularyConverter.toWordDetailResponse(optWord.get());
        }

        // Cơ chế Dynamic Online Lookup & Auto-Save: Nếu CSDL chưa có -> Tự động tra cứu online & nạp vào DB
        log.info("⚡ Từ '{}' chưa có trong CSDL, kích hoạt cơ chế Dynamic Online Lookup & Auto-Cache...", clean);
        try {
            WordResponseDTO created = wordService.autoLookupAndSave(clean);
            if (created != null && created.getId() != null) {
                Word freshWord = wordRepository.findById(created.getId()).orElse(null);
                if (freshWord != null) {
                    log.info("✨ Tự động lưu thành công từ '{}' vào CSDL (id={})", clean, freshWord.getId());
                    return publicVocabularyConverter.toWordDetailResponse(freshWord);
                }
            }
        } catch (Exception e) {
            log.error("Lỗi khi tự động tra cứu & nạp từ '{}': {}", clean, e.getMessage());
        }

        throw new ResourceNotFoundException("Không tìm thấy từ vựng: " + wordText);
    }

    @Override
    @Transactional(readOnly = true)
    public WordDetailResponseDTO getWordById(Long id) {
        Word word = wordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy từ vựng với ID: " + id));
        return publicVocabularyConverter.toWordDetailResponse(word);
    }

    @Override
    @Transactional
    public PageResponseDTO<WordDetailResponseDTO> searchWords(String search, String partOfSpeech, Long topicId, String cefrLevel, int page, int size) {
        log.info("Tìm kiếm từ vựng với keyword: {}, topicId: {}, cefrLevel: {}", search, topicId, cefrLevel);
        Pageable pageable = PageRequest.of(Math.max(0, page - 1), Math.max(1, size), Sort.by("word").ascending());

        Page<Word> wordPage = wordRepository.searchWords(search, partOfSpeech, topicId, false, pageable);

        List<WordDetailResponseDTO> content = wordPage.getContent().stream()
                .filter(w -> cefrLevel == null || cefrLevel.isBlank() || cefrLevel.equalsIgnoreCase(w.getCefrLevel()))
                .map(publicVocabularyConverter::toWordDetailResponse)
                .collect(Collectors.toList());

        // Nếu CSDL chưa có và từ khóa là từ/cụm từ tiếng Anh hợp lệ -> Tự động tra cứu online & nạp vào CSDL cho học viên/giảng viên
        if (content.isEmpty() && search != null && !search.isBlank()) {
            String cleanSearch = search.trim().replaceAll("\\s+", " ");
            boolean noFilter = (partOfSpeech == null || partOfSpeech.isBlank()) && topicId == null;
            if (noFilter && cleanSearch.matches("^[a-zA-Z\\-']+(?:\\s+[a-zA-Z\\-']+)*$") && cleanSearch.length() >= 2 && cleanSearch.length() <= 80) {
                Optional<Word> existingAnywhere = wordRepository.findByWordIgnoreCase(cleanSearch);
                if (existingAnywhere.isPresent()) {
                    return PageResponseDTO.<WordDetailResponseDTO>builder()
                            .page(1)
                            .size(size)
                            .total(1)
                            .totalPages(1)
                            .items(List.of(publicVocabularyConverter.toWordDetailResponse(existingAnywhere.get())))
                            .build();
                }

                log.info("⚡ [Public Search] Từ/cụm từ '{}' chưa có trong CSDL -> Tự động kích hoạt Online Lookup & Auto-Save...", cleanSearch);
                try {
                    WordResponseDTO created = wordService.autoLookupAndSave(cleanSearch);
                    if (created != null && created.getId() != null) {
                        Word freshWord = wordRepository.findById(created.getId()).orElse(null);
                        if (freshWord != null) {
                            log.info("✨ [Public Search] Tự động nạp thành công từ/cụm từ '{}' vào CSDL (id={})", cleanSearch, freshWord.getId());
                            return PageResponseDTO.<WordDetailResponseDTO>builder()
                                    .page(1)
                                    .size(size)
                                    .total(1)
                                    .totalPages(1)
                                    .items(List.of(publicVocabularyConverter.toWordDetailResponse(freshWord)))
                                    .build();
                        }
                    }
                } catch (Exception e) {
                    log.warn("Lỗi khi tự động tra cứu public search từ '{}': {}", cleanSearch, e.getMessage());
                }
            }
        }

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
    @org.springframework.cache.annotation.Cacheable(value = "public_words_explore", key = "{#topicId, #cefrLevel, #page, #size}",
            unless = "#result == null || #result.items == null || #result.items.isEmpty()")
    public PageResponseDTO<WordDetailResponseDTO> exploreWords(Long topicId, String cefrLevel, int page, int size) {
        return searchWords(null, null, topicId, cefrLevel, page, size);
    }

    @Override
    @Transactional(readOnly = true)
    // Danh sách chủ đề gần như tĩnh → Redis 15 phút (TTL mặc định); wordCount lệch tối đa 15 phút là chấp nhận được
    @Cacheable(value = "vocab_topics")
    public List<TopicExploreResponseDTO> getTopics() {
        log.info("Lấy danh sách các chủ đề từ vựng");
        List<Topic> topics = topicRepository.findAll(Sort.by("sortOrder").ascending());
        return topics.stream()
                .filter(t -> t.getIsActive() == null || t.getIsActive())
                .map(publicVocabularyConverter::toTopicResponse)
                .collect(Collectors.toList());
    }
}
