package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.request.WordRequestDTO;
import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.dto.response.TopicResponseDTO;
import com.englishsmart.content.dto.response.WordResponseDTO;
import com.englishsmart.content.entity.Topic;
import com.englishsmart.content.entity.Word;
import com.englishsmart.content.entity.WordExample;
import com.englishsmart.content.entity.WordMeaning;
import com.englishsmart.content.enums.ExampleSource;
import com.englishsmart.content.enums.PartOfSpeech;
import com.englishsmart.content.exception.InvalidDataException;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.englishsmart.content.repository.TopicRepository;
import com.englishsmart.content.repository.WordExampleRepository;
import com.englishsmart.content.repository.WordMeaningRepository;
import com.englishsmart.content.repository.WordRepository;
import com.englishsmart.content.service.WordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WordServiceImpl implements WordService {

    private final WordRepository wordRepository;
    private final TopicRepository topicRepository;
    private final WordMeaningRepository wordMeaningRepository;
    private final WordExampleRepository wordExampleRepository;
    private final ModelMapper modelMapper;
    private final com.englishsmart.content.service.GeminiAiService geminiAiService;

    @jakarta.annotation.PostConstruct
    public void init() {
        modelMapper.createTypeMap(Word.class, WordResponseDTO.class)
                .addMappings(m -> {
                    m.skip(WordResponseDTO::setTopic);
                    m.skip(WordResponseDTO::setPartOfSpeech);
                    m.skip(WordResponseDTO::setVietnameseMeaning);
                    m.skip(WordResponseDTO::setEnglishMeaning);
                    m.skip(WordResponseDTO::setExampleEn);
                    m.skip(WordResponseDTO::setExampleVi);
                    m.skip(WordResponseDTO::setExercises);
                });
        modelMapper.createTypeMap(WordRequestDTO.class, Word.class)
                .addMappings(m -> {
                    m.skip(Word::setId);
                    m.skip(Word::setTopic);
                    m.skip(Word::setPartOfSpeech);
                    m.skip(Word::setIpaUs);
                    m.skip(Word::setIpaUk);
                    m.skip(Word::setAudioUsUrl);
                });
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private org.springframework.cache.CacheManager cacheManager;

    private void evictWordsCache() {
        if (cacheManager != null) {
            try {
                var wordsCache = cacheManager.getCache("words_page");
                if (wordsCache != null) wordsCache.clear();
                var topicsCache = cacheManager.getCache("topics_list");
                if (topicsCache != null) topicsCache.clear();
                var publicTopicsCache = cacheManager.getCache("public_topics");
                if (publicTopicsCache != null) publicTopicsCache.clear();
                var exploreCache = cacheManager.getCache("public_words_explore");
                if (exploreCache != null) exploreCache.clear();
                var trashCache = cacheManager.getCache("words_trash_count");
                if (trashCache != null) trashCache.clear();
            } catch (Exception e) {
                log.warn("Lỗi khi xóa cache từ vựng: {}", e.getMessage());
            }
        }
    }

    @Override
    @Transactional
    @Cacheable(value = "words_page", key = "{#search, #partOfSpeech, #topicId, #sortBy, #page, #size, #trash}",
               unless = "#result == null || #result.items == null || #result.items.isEmpty()")
    public PageResponseDTO<WordResponseDTO> getWords(String search, String partOfSpeech, Long topicId, String sortBy, int page, int size, boolean trash) {
        log.info("Truy vấn danh sách từ vựng từ CSDL: search='{}', partOfSpeech='{}', topicId={}, sortBy='{}', page={}, size={}, trash={}",
                search, partOfSpeech, topicId, sortBy, page, size, trash);
        int pageIndex = Math.max(0, page - 1);

        Sort sort;
        if ("word_asc".equalsIgnoreCase(sortBy)) {
            sort = Sort.by(Sort.Direction.ASC, "word");
        } else if ("word_desc".equalsIgnoreCase(sortBy)) {
            sort = Sort.by(Sort.Direction.DESC, "word");
        } else if ("created_asc".equalsIgnoreCase(sortBy)) {
            sort = Sort.by(Sort.Direction.ASC, "createdAt");
        } else {
            // Mặc định: created_desc (mới nhất)
            sort = Sort.by(Sort.Direction.DESC, "createdAt");
        }

        Pageable pageable = PageRequest.of(pageIndex, size, sort);

        Page<Word> wordPage = wordRepository.searchWords(
                (search != null && !search.isBlank()) ? search.trim() : null,
                (partOfSpeech != null && !partOfSpeech.isBlank()) ? partOfSpeech.trim() : null,
                topicId,
                trash,
                pageable
        );
        List<WordResponseDTO> items = wordPage.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return PageResponseDTO.<WordResponseDTO>builder()
                .items(items)
                .total(wordPage.getTotalElements())
                .page(page)
                .size(size)
                .totalPages(wordPage.getTotalPages())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "words_detail", key = "#id")
    public WordResponseDTO getWordById(Long id) {
        log.info("Truy vấn chi tiết từ vựng từ CSDL (chưa có cache): id={}", id);
        Word word = wordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy từ vựng với id: " + id));
        return mapToResponse(word);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "words_page", allEntries = true),
            @CacheEvict(value = "public_words_explore", allEntries = true),
            @CacheEvict(value = {"topics_list", "public_topics"}, allEntries = true)
    })
    public WordResponseDTO createWord(WordRequestDTO request) {
        log.info("Thêm từ vựng mới: '{}' -> Xóa cache 'words_page' và 'topics_list'", request.getWord());
        Topic topic = resolveTopic(request.getTopic());
        WordResponseDTO result = createWordInternal(request, topic);
        if (topic != null && topic.getId() != null) {
            wordRepository.flush();
            topicRepository.updateWordCountByTopicId(topic.getId());
        }
        return result;
    }

    private WordResponseDTO createWordInternal(WordRequestDTO request, Topic topic) {
        PartOfSpeech partOfSpeech = parsePartOfSpeech(request.getPartOfSpeech());

        // Sử dụng ModelMapper ánh xạ các trường chung (word, cefrLevel...)
        Word word = modelMapper.map(request, Word.class);
        word.setId(null);
        word.setWord(request.getWord().trim());
        word.setIpaUs(request.getPronunciation());
        word.setIpaUk(request.getPronunciation());
        word.setAudioUsUrl(request.getAudioUrl());
        word.setPartOfSpeech(partOfSpeech);
        word.setCefrLevel(request.getCefrLevel() != null ? request.getCefrLevel().toUpperCase() : "B1");
        word.setTopic(topic);
        word.setIsSystem(true);
        word.setIsApproved(true);
        word.setExercises(request.getExercises());

        Word savedWord = wordRepository.save(word);

        // Lưu nghĩa tiếng Việt nếu có
        WordMeaning savedMeaning = null;
        if (request.getVietnameseMeaning() != null && !request.getVietnameseMeaning().isBlank()) {
            String domain = (topic != null && topic.getSlug() != null) ? topic.getSlug() : "general";
            WordMeaning meaning = WordMeaning.builder()
                    .word(savedWord)
                    .meaningVi(cleanText(request.getVietnameseMeaning()))
                    .meaningEn(cleanText(request.getEnglishMeaning()))
                    .domain(domain)
                    .partOfSpeech(partOfSpeech)
                    .sortOrder((short) 1)
                    .build();
            savedMeaning = wordMeaningRepository.save(meaning);
        }

        // Lưu câu ví dụ nếu có
        WordExample savedExample = null;
        if (request.getExampleEn() != null && !request.getExampleEn().isBlank()) {
            String cefr = savedWord.getCefrLevel() != null ? savedWord.getCefrLevel() : "B1";
            String difficulty = "MEDIUM";
            if ("A1".equalsIgnoreCase(cefr) || "A2".equalsIgnoreCase(cefr)) {
                difficulty = "EASY";
            } else if ("C1".equalsIgnoreCase(cefr) || "C2".equalsIgnoreCase(cefr)) {
                difficulty = "HARD";
            }

            WordExample example = WordExample.builder()
                    .word(savedWord)
                    .meaning(savedMeaning)
                    .sentenceEn(cleanText(request.getExampleEn()))
                    .sentenceVi(cleanText(request.getExampleVi()))
                    .cefrLevel(cefr)
                    .difficulty(difficulty)
                    .source(ExampleSource.SYSTEM)
                    .isFeatured(true)
                    .build();
            savedExample = wordExampleRepository.save(example);
        }

        List<WordMeaning> meanings = new ArrayList<>();
        if (savedMeaning != null) meanings.add(savedMeaning);
        savedWord.setMeanings(meanings);

        List<WordExample> examples = new ArrayList<>();
        if (savedExample != null) examples.add(savedExample);
        savedWord.setExamples(examples);

        return mapToResponse(savedWord);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "words_page", allEntries = true),
            @CacheEvict(value = "public_words_explore", allEntries = true),
            @CacheEvict(value = "words_detail", key = "#id"),
            @CacheEvict(value = {"topics_list", "public_topics"}, allEntries = true)
    })
    public WordResponseDTO updateWord(Long id, WordRequestDTO request) {
        log.info("Cập nhật từ vựng id={} -> Xóa cache 'words_page', 'words_detail', 'topics_list'", id);
        Word word = wordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy từ vựng với id: " + id));

        Long oldTopicId = word.getTopic() != null ? word.getTopic().getId() : null;
        PartOfSpeech partOfSpeech = parsePartOfSpeech(request.getPartOfSpeech());
        Topic topic = resolveTopic(request.getTopic());
        Long newTopicId = topic != null ? topic.getId() : null;

        word.setWord(request.getWord().trim());
        word.setIpaUs(request.getPronunciation());
        word.setIpaUk(request.getPronunciation());
        word.setAudioUsUrl(request.getAudioUrl());
        word.setPartOfSpeech(partOfSpeech);
        if (request.getCefrLevel() != null) {
            word.setCefrLevel(request.getCefrLevel().toUpperCase());
        }
        word.setTopic(topic);
        if (request.getExercises() != null) {
            word.setExercises(request.getExercises());
        }

        // Cập nhật nghĩa
        if (request.getVietnameseMeaning() != null && !request.getVietnameseMeaning().isBlank()) {
            String domain = (topic != null && topic.getSlug() != null) ? topic.getSlug() : "general";
            if (word.getMeanings() != null && !word.getMeanings().isEmpty()) {
                WordMeaning existingMeaning = word.getMeanings().get(0);
                existingMeaning.setMeaningVi(cleanText(request.getVietnameseMeaning()));
                existingMeaning.setMeaningEn(cleanText(request.getEnglishMeaning()));
                existingMeaning.setDomain(domain);
                existingMeaning.setPartOfSpeech(partOfSpeech);
                wordMeaningRepository.save(existingMeaning);
            } else {
                WordMeaning meaning = WordMeaning.builder()
                        .word(word)
                        .meaningVi(cleanText(request.getVietnameseMeaning()))
                        .meaningEn(cleanText(request.getEnglishMeaning()))
                        .domain(domain)
                        .partOfSpeech(partOfSpeech)
                        .sortOrder((short) 1)
                        .build();
                WordMeaning savedMeaning = wordMeaningRepository.save(meaning);
                List<WordMeaning> meanings = new ArrayList<>();
                meanings.add(savedMeaning);
                word.setMeanings(meanings);
            }
        }

        // Cập nhật câu ví dụ
        if (request.getExampleEn() != null && !request.getExampleEn().isBlank()) {
            WordMeaning firstMeaning = (word.getMeanings() != null && !word.getMeanings().isEmpty()) ? word.getMeanings().get(0) : null;
            if (word.getExamples() != null && !word.getExamples().isEmpty()) {
                WordExample existingExample = word.getExamples().get(0);
                existingExample.setSentenceEn(cleanText(request.getExampleEn()));
                existingExample.setSentenceVi(cleanText(request.getExampleVi()));
                existingExample.setMeaning(firstMeaning);
                wordExampleRepository.save(existingExample);
            } else {
                String cefr = word.getCefrLevel() != null ? word.getCefrLevel() : "B1";
                String difficulty = "MEDIUM";
                if ("A1".equalsIgnoreCase(cefr) || "A2".equalsIgnoreCase(cefr)) {
                    difficulty = "EASY";
                } else if ("C1".equalsIgnoreCase(cefr) || "C2".equalsIgnoreCase(cefr)) {
                    difficulty = "HARD";
                }
                WordExample example = WordExample.builder()
                        .word(word)
                        .meaning(firstMeaning)
                        .sentenceEn(request.getExampleEn().trim())
                        .sentenceVi(request.getExampleVi() != null ? request.getExampleVi().trim() : "")
                        .cefrLevel(cefr)
                        .difficulty(difficulty)
                        .source(ExampleSource.SYSTEM)
                        .isFeatured(true)
                        .build();
                WordExample savedExample = wordExampleRepository.save(example);
                List<WordExample> examples = new ArrayList<>();
                examples.add(savedExample);
                word.setExamples(examples);
            }
        }

        Word savedWord = wordRepository.save(word);
        wordRepository.flush();

        Set<Long> affectedTopicIds = new HashSet<>();
        if (oldTopicId != null) affectedTopicIds.add(oldTopicId);
        if (newTopicId != null) affectedTopicIds.add(newTopicId);
        if (!affectedTopicIds.isEmpty()) {
            topicRepository.updateWordCountsByTopicIds(affectedTopicIds);
        }

        return mapToResponse(savedWord);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "words_page", allEntries = true),
            @CacheEvict(value = "public_words_explore", allEntries = true),
            @CacheEvict(value = {"topics_list", "public_topics"}, allEntries = true)
    })
    public List<WordResponseDTO> importWords(List<WordRequestDTO> requests) {
        if (requests == null || requests.isEmpty()) {
            return Collections.emptyList();
        }
        log.info("Bắt đầu xử lý import lô {} từ vựng", requests.size());

        // 1. Quét trước danh sách từ đã có trong CSDL bằng query batch duy nhất
        List<String> allInputWords = requests.stream()
                .map(WordRequestDTO::getWord)
                .filter(w -> w != null && !w.isBlank())
                .map(w -> w.trim().toLowerCase())
                .distinct()
                .toList();

        Set<String> existingLowerSet = new HashSet<>();
        int checkBatchSize = 1000;
        for (int i = 0; i < allInputWords.size(); i += checkBatchSize) {
            List<String> sub = allInputWords.subList(i, Math.min(i + checkBatchSize, allInputWords.size()));
            List<String> found = wordRepository.findExistingWordsLower(sub);
            if (found != null) existingLowerSet.addAll(found);
        }

        Map<String, Topic> topicCache = new HashMap<>();
        List<WordResponseDTO> results = new ArrayList<>(requests.size());
        Set<Long> affectedTopicIds = new HashSet<>();
        int count = 0;

        for (WordRequestDTO req : requests) {
            if (req.getWord() != null && !req.getWord().isBlank()) {
                String wordTrimmed = req.getWord().trim();
                String lower = wordTrimmed.toLowerCase();
                if (existingLowerSet.contains(lower)) {
                    log.warn("Từ vựng [{}] đã tồn tại trong CSDL, bỏ qua khi import hàng loạt.", wordTrimmed);
                    continue;
                }

                // Ghi nhận để tránh duplicate ngay trong chính file import
                existingLowerSet.add(lower);

                String topicKey = req.getTopic() != null ? req.getTopic().trim().toLowerCase() : "";
                Topic topic = topicCache.computeIfAbsent(topicKey, k -> resolveTopic(req.getTopic()));

                results.add(createWordInternal(req, topic));
                if (topic != null && topic.getId() != null) {
                    affectedTopicIds.add(topic.getId());
                }

                count++;
                if (count % 100 == 0) {
                    wordRepository.flush(); // Flush định kỳ mỗi 100 bản ghi để tối ưu bộ nhớ Hibernate
                }
            }
        }

        if (!affectedTopicIds.isEmpty()) {
            wordRepository.flush();
            topicRepository.updateWordCountsByTopicIds(affectedTopicIds);
            log.info("Đã cập nhật word_count cho {} chủ đề bị ảnh hưởng sau khi import", affectedTopicIds.size());
        }

        log.info("Đã lưu thành công lô {} từ vựng vào CSDL", results.size());
        return results;
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> checkDuplicateWords(List<String> words) {
        if (words == null || words.isEmpty()) {
            return Collections.emptyList();
        }

        List<String> cleanWords = words.stream()
                .filter(w -> w != null && !w.isBlank())
                .map(String::trim)
                .distinct()
                .toList();

        if (cleanWords.isEmpty()) {
            return Collections.emptyList();
        }

        int batchSize = 1000;
        Set<String> existingLowerSet = new HashSet<>();

        for (int i = 0; i < cleanWords.size(); i += batchSize) {
            List<String> subList = cleanWords.subList(i, Math.min(i + batchSize, cleanWords.size()))
                    .stream().map(String::toLowerCase).toList();
            List<String> found = wordRepository.findExistingWordsLower(subList);
            if (found != null) {
                existingLowerSet.addAll(found);
            }
        }

        return cleanWords.stream()
                .filter(w -> existingLowerSet.contains(w.toLowerCase()))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "words_page", allEntries = true),
            @CacheEvict(value = "public_words_explore", allEntries = true),
            @CacheEvict(value = "words_detail", key = "#id"),
            @CacheEvict(value = {"topics_list", "public_topics"}, allEntries = true),
            @CacheEvict(value = "words_trash_count", allEntries = true)
    })
    public void deleteWord(Long id) {
        log.info("Xóa mềm từ vựng id={} -> Chuyển vào thùng rác", id);
        Word word = wordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy từ vựng với id: " + id));
        word.setDeletedAt(OffsetDateTime.now());
        wordRepository.save(word);
        wordRepository.flush();
        if (word.getTopic() != null && word.getTopic().getId() != null) {
            topicRepository.updateWordCountByTopicId(word.getTopic().getId());
        }
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "words_page", allEntries = true),
            @CacheEvict(value = "public_words_explore", allEntries = true),
            @CacheEvict(value = "words_detail", key = "#id"),
            @CacheEvict(value = {"topics_list", "public_topics"}, allEntries = true),
            @CacheEvict(value = "words_trash_count", allEntries = true)
    })
    public WordResponseDTO restoreWord(Long id) {
        log.info("Khôi phục từ vựng id={} từ thùng rác", id);
        Word word = wordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy từ vựng với id: " + id));
        word.setDeletedAt(null);
        Word saved = wordRepository.save(word);
        wordRepository.flush();
        if (saved.getTopic() != null && saved.getTopic().getId() != null) {
            topicRepository.updateWordCountByTopicId(saved.getTopic().getId());
        }
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "words_page", allEntries = true),
            @CacheEvict(value = "public_words_explore", allEntries = true),
            @CacheEvict(value = "words_detail", key = "#id"),
            @CacheEvict(value = {"topics_list", "public_topics"}, allEntries = true),
            @CacheEvict(value = "words_trash_count", allEntries = true)
    })
    public void permanentDeleteWord(Long id) {
        log.info("Xóa vĩnh viễn từ vựng id={} khỏi CSDL", id);
        Word word = wordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy từ vựng với id: " + id));
        Long topicId = word.getTopic() != null ? word.getTopic().getId() : null;
        wordRepository.delete(word);
        wordRepository.flush();
        if (topicId != null) {
            topicRepository.updateWordCountByTopicId(topicId);
        }
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "words_trash_count")
    public long getTrashCount() {
        return wordRepository.countTrash();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "topics_list")
    public List<TopicResponseDTO> getTopics() {
        return topicRepository.findAll(Sort.by(Sort.Direction.ASC, "sortOrder")).stream()
                .map(t -> TopicResponseDTO.builder()
                        .id(t.getId())
                        .slug(t.getSlug())
                        .nameVi(t.getNameVi())
                        .nameEn(t.getNameEn())
                        .iconEmoji(t.getIconEmoji())
                        .colorHex(t.getColorHex())
                        .wordCount(t.getWordCount() != null ? t.getWordCount() : 0)
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    @CacheEvict(value = {"topics_list", "public_topics"}, allEntries = true)
    public void syncTopicWordCounts() {
        log.info("Yêu cầu đồng bộ lại toàn bộ word_count của topics...");
        topicRepository.updateAllWordCounts();
    }

    private WordResponseDTO mapToResponse(Word word) {
        // Ánh xạ các trường entity -> DTO bằng ModelMapper
        WordResponseDTO response = modelMapper.map(word, WordResponseDTO.class);
        response.setPronunciation(word.getIpaUs() != null ? word.getIpaUs() : word.getIpaUk());
        response.setAudioUrl(word.getAudioUsUrl() != null ? word.getAudioUsUrl() : word.getAudioUkUrl());

        if (word.getTopic() != null) {
            response.setTopic(word.getTopic().getNameVi() != null ? word.getTopic().getNameVi() : word.getTopic().getNameEn());
        }

        if (word.getMeanings() != null && !word.getMeanings().isEmpty()) {
            WordMeaning firstMeaning = word.getMeanings().get(0);
            response.setVietnameseMeaning(cleanText(firstMeaning.getMeaningVi()));
            response.setEnglishMeaning(cleanText(firstMeaning.getMeaningEn()));
        } else {
            response.setVietnameseMeaning("");
            response.setEnglishMeaning("");
        }

        if (word.getExamples() != null && !word.getExamples().isEmpty()) {
            WordExample firstExample = word.getExamples().get(0);
            response.setExampleEn(cleanText(firstExample.getSentenceEn()));
            response.setExampleVi(cleanText(firstExample.getSentenceVi()));
        } else {
            response.setExampleEn("");
            response.setExampleVi("");
        }

        if (word.getPartOfSpeech() != null) {
            String name = word.getPartOfSpeech().name();
            response.setPartOfSpeech(name.substring(0, 1).toUpperCase() + name.substring(1).toLowerCase());
        } else {
            response.setPartOfSpeech("Noun");
        }

        response.setExercises(word.getExercises() != null ? word.getExercises() : Collections.emptyList());
        return response;
    }

    private PartOfSpeech parsePartOfSpeech(String pos) {
        if (pos == null || pos.isBlank()) return PartOfSpeech.NOUN;
        try {
            return PartOfSpeech.valueOf(pos.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            String lower = pos.trim().toLowerCase();
            if (lower.contains("verb") || lower.contains("động")) return PartOfSpeech.VERB;
            if (lower.contains("adj") || lower.contains("tính")) return PartOfSpeech.ADJECTIVE;
            if (lower.contains("adv") || lower.contains("trạng")) return PartOfSpeech.ADVERB;
            if (lower.contains("prep") || lower.contains("giới")) return PartOfSpeech.PREPOSITION;
            if (lower.contains("pron") || lower.contains("đại")) return PartOfSpeech.PRONOUN;
            if (lower.contains("conj") || lower.contains("liên")) return PartOfSpeech.CONJUNCTION;
            return PartOfSpeech.NOUN;
        }
    }

    private record TopicPreset(String slug, String nameEn, String nameVi, String icon, List<String> keywords) {}

    private static final List<TopicPreset> TOPIC_PRESETS = List.of(
            new TopicPreset("technology", "Technology & AI", "Công nghệ & AI", "💻",
                    List.of("tech", "công nghệ", "ai", "artificial intelligence", "software", "computer", "phần mềm", "lập trình", "data", "machine learning")),
            new TopicPreset("travel", "Travel & Transport", "Du lịch & Di chuyển", "✈️",
                    List.of("travel", "du lịch", "di chuyển", "tourism", "transport", "vận tải", "chuyến đi", "địa lý", "không gian", "khoảng cách", "geography")),
            new TopicPreset("business", "Business & Finance", "Kinh doanh & Tài chính", "💼",
                    List.of("business", "kinh doanh", "tài chính", "finance", "kinh tế", "economy", "tiền tệ", "doanh nghiệp", "commerce", "thương mại")),
            new TopicPreset("health", "Health & Medicine", "Sức khỏe & Y tế", "🏥",
                    List.of("health", "sức khỏe", "y tế", "medicine", "bệnh viện", "y khoa", "chăm sóc sức khỏe", "medical", "wellness", "cơ thể", "body", "thể chất")),
            new TopicPreset("environment", "Environment & Nature", "Môi trường & Thiên nhiên", "🌱",
                    List.of("environment", "môi trường", "thiên nhiên", "khí hậu", "climate", "nature", "sinh thái", "ecology", "thời tiết", "mùa", "weather", "season")),
            new TopicPreset("food-beverage", "Food & Beverage", "Ẩm thực & Đồ uống", "🍽️",
                    List.of("food", "culinary", "ẩm thực", "ăn uống", "đồ ăn", "nấu ăn", "món ăn", "beverage", "restaurant", "thực phẩm", "trái cây", "hoa quả", "fruit")),
            new TopicPreset("education", "Education & Learning", "Giáo dục & Học tập", "🎓",
                    List.of("education", "giáo dục", "học tập", "learning", "trường học", "school", "university", "đào tạo")),
            new TopicPreset("arts-entertainment", "Arts & Entertainment", "Nghệ thuật & Giải trí", "🎨",
                    List.of("art", "nghệ thuật", "giải trí", "entertainment", "music", "âm nhạc", "film", "điện ảnh", "hội họa")),
            new TopicPreset("sports-fitness", "Sports & Fitness", "Thể thao & Rèn luyện", "⚽",
                    List.of("sport", "thể thao", "fitness", "rèn luyện", "thể dục", "bóng đá", "vận động")),
            new TopicPreset("science", "Science & Innovation", "Khoa học & Đổi mới", "🔬",
                    List.of("science", "khoa học", "nghiên cứu", "research", "vật lý", "hóa học", "sinh học")),
            new TopicPreset("daily-life", "Daily Life & Routine", "Đời sống & Giao tiếp", "🗣️",
                    List.of("daily", "đời sống", "giao tiếp", "hàng ngày", "life", "lifestyle", "communication", "thời gian", "tần suất", "trình tự", "con người", "quá khứ", "lặp lại", "vị trí", "đồ dùng", "sinh hoạt", "routine", "time")),
            new TopicPreset("society", "Society & Culture", "Xã hội & Văn hóa", "👥",
                    List.of("society", "xã hội", "văn hóa", "culture", "cộng đồng", "community")),
            new TopicPreset("family-relationships", "Family & Relationships", "Gia đình & Mối quan hệ", "👨‍👩‍👧‍👦",
                    List.of("family", "gia đình", "mối quan hệ", "relationship", "bạn bè", "friendship")),
            new TopicPreset("shopping-fashion", "Shopping & Fashion", "Mua sắm & Thời trang", "🛍️",
                    List.of("shopping", "mua sắm", "thời trang", "fashion", "quần áo", "clothes")),
            new TopicPreset("media-communication", "Media & Communication", "Truyền thông & Báo chí", "📰",
                    List.of("media", "truyền thông", "báo chí", "journalism", "news", "tin tức", "social media")),
            new TopicPreset("grammar-fundamentals", "Grammar & Fundamentals", "Ngữ pháp & Căn bản", "📖",
                    List.of("grammar", "ngữ pháp", "liên kết", "số lượng", "tổng thể", "đánh giá", "căn bản", "cơ bản", "fundamentals", "cấu trúc")),
            new TopicPreset("other", "Other", "Chủ đề khác", "📁",
                    List.of("other", "khác", "chủ đề khác", "general", "chung", "tổng hợp", "misc", "miscellaneous"))
    );

    private Topic resolveTopic(String topicName) {
        if (topicName == null || topicName.isBlank()) {
            return getFallbackTopic();
        }
        String cleanName = topicName.trim();
        Optional<Topic> found = topicRepository.findBySlug(cleanName.toLowerCase());
        if (found.isPresent()) return found.get();

        found = topicRepository.findByNameEnIgnoreCase(cleanName);
        if (found.isPresent()) return found.get();

        found = topicRepository.findByNameViIgnoreCase(cleanName);
        if (found.isPresent()) return found.get();

        // 3. Khớp với bộ từ điển chủ đề chuẩn (TopicPreset)
        String lower = cleanName.toLowerCase();
        for (TopicPreset preset : TOPIC_PRESETS) {
            boolean matches = lower.equals(preset.slug)
                    || lower.equalsIgnoreCase(preset.nameEn)
                    || lower.equalsIgnoreCase(preset.nameVi)
                    || preset.keywords.stream().anyMatch(lower::contains);

            if (matches) {
                Optional<Topic> existing = topicRepository.findBySlug(preset.slug);
                if (existing.isPresent()) {
                    return existing.get();
                }
                Topic newTopic = Topic.builder()
                        .slug(preset.slug)
                        .nameEn(preset.nameEn)
                        .nameVi(preset.nameVi)
                        .iconEmoji(preset.icon)
                        .colorHex("#4F46E5")
                        .sortOrder((short) 10)
                        .isActive(true)
                        .wordCount(0)
                        .difficultyLevel("B1")
                        .build();

                log.info("Tự động tạo chủ đề chuẩn từ preset: slug [{}] - nameEn [{}] - nameVi [{}]",
                        preset.slug, preset.nameEn, preset.nameVi);
                return topicRepository.save(newTopic);
            }
        }

        // 4. Fallback an toàn: Không tự ý tạo rác trong bảng topics nữa!
        // Gom về chủ đề "Chủ đề khác" (other)
        log.info("Chủ đề [{}] chưa xác định rõ, tự động gom về chủ đề [Chủ đề khác / Other]", cleanName);
        return getFallbackTopic();
    }

    private Topic getFallbackTopic() {
        return topicRepository.findBySlug("other")
                .or(() -> topicRepository.findByNameViIgnoreCase("Chủ đề khác"))
                .or(() -> topicRepository.findByNameViIgnoreCase("Khác"))
                .or(() -> topicRepository.findBySlug("daily-life"))
                .or(() -> topicRepository.findById(1L))
                .orElseGet(() -> topicRepository.findAll().stream().findFirst().orElse(null));
    }

    private String generateSlug(String input) {
        if (input == null || input.isBlank()) {
            return "topic-" + System.currentTimeMillis();
        }
        String normalized = java.text.Normalizer.normalize(input, java.text.Normalizer.Form.NFD);
        String noDiacritics = normalized.replaceAll("\\p{M}", "")
                .replace("đ", "d")
                .replace("Đ", "d");
        String slug = noDiacritics.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.isBlank()) {
            slug = "topic-" + System.currentTimeMillis();
        }
        if (slug.length() > 50) {
            slug = slug.substring(0, 50).replaceAll("-+$", "");
        }
        return slug;
    }

    @Override
    @Transactional(readOnly = true)
    public com.englishsmart.content.dto.response.WordExtractDTO autoLookup(String word) {
        log.info("Tra cứu từ vựng online cho admin: word='{}'", word);
        Optional<Word> existing = wordRepository.findByWordIgnoreCase(word.trim());
        com.englishsmart.content.dto.response.WordExtractDTO enriched = geminiAiService.lookupAndEnrichWord(word.trim());
        if (existing.isPresent()) {
            enriched.setIsDuplicate(true);
            enriched.setStatus("warning");
            enriched.setStatusMessage("Từ này đã có trong CSDL");
        } else {
            enriched.setIsDuplicate(false);
            enriched.setStatus("valid");
            enriched.setStatusMessage("Từ vựng hợp lệ, sẵn sàng nạp vào hệ thống");
        }
        return enriched;
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "words_page", allEntries = true),
            @CacheEvict(value = "public_words_explore", allEntries = true),
            @CacheEvict(value = {"topics_list", "public_topics"}, allEntries = true)
    })
    public WordResponseDTO autoLookupAndSave(String word) {
        if (word == null || word.isBlank()) {
            throw new InvalidDataException("Từ vựng không được để trống");
        }
        String cleanWord = word.trim().replaceAll("\\s+", " ");
        log.info("Tự động tra cứu online & nạp vào CSDL: rawWord='{}', cleanWord='{}'", word, cleanWord);

        // 1. WORD SANITY FILTER: Từ vựng tiếng Anh học thuật không được chứa chữ số hỗn tạp (ví dụ: h2, h20, asdf123)
        if (cleanWord.matches(".*\\d+.*")) {
            throw new InvalidDataException("Từ vựng '" + cleanWord + "' không hợp lệ. Từ vựng tiếng Anh không được chứa chữ số.");
        }
        if (cleanWord.length() < 2 || cleanWord.length() > 80) {
            throw new InvalidDataException("Độ dài từ vựng không hợp lệ (từ 2 đến 80 ký tự).");
        }

        // 2. Kiểm tra trước trong CSDL xem đã có từ này chưa
        Optional<Word> existing = wordRepository.findFirstByWordIgnoreCase(cleanWord);
        if (existing.isPresent()) {
            log.info("Từ '{}' đã tồn tại trong CSDL với id={}", cleanWord, existing.get().getId());
            return mapToResponse(existing.get());
        }

        // 3. Tra cứu đa nguồn & Chuẩn hóa từ điển (AI / Multi-source Dictionary)
        com.englishsmart.content.dto.response.WordExtractDTO enriched = geminiAiService.lookupAndEnrichWord(cleanWord);
        if (enriched == null || enriched.getWord() == null || enriched.getWord().isBlank()) {
            throw new InvalidDataException("Không tìm thấy từ vựng '" + cleanWord + "' trong các từ điển quốc tế.");
        }

        String canonicalWord = enriched.getWord().trim();

        // 4. KIỂM SOÁT DEDUPLICATION: Nếu sau khi AI/Từ điển chuẩn hóa (ví dụ 'hhappynew year' -> 'happy new year')
        // mà từ 'happy new year' ĐÃ TỒN TẠI trong CSDL thì trả về bản ghi cũ, không tạo bản ghi rác mới!
        Optional<Word> canonicalExisting = wordRepository.findFirstByWordIgnoreCase(canonicalWord);
        if (canonicalExisting.isPresent()) {
            log.info("Từ gốc chuẩn hóa '{}' đã tồn tại trong CSDL với id={}", canonicalWord, canonicalExisting.get().getId());
            return mapToResponse(canonicalExisting.get());
        }

        // 5. Nạp từ chuẩn hóa vào CSDL
        WordRequestDTO req = WordRequestDTO.builder()
                .word(canonicalWord)
                .pronunciation(enriched.getPronunciation())
                .partOfSpeech(enriched.getPartOfSpeech() != null ? enriched.getPartOfSpeech() : "Noun")
                .cefrLevel(enriched.getCefrLevel() != null ? enriched.getCefrLevel() : "B1")
                .vietnameseMeaning(enriched.getVietnameseMeaning())
                .englishMeaning(enriched.getEnglishMeaning())
                .topic(enriched.getTopic())
                .exampleEn(enriched.getExampleEn())
                .exampleVi(enriched.getExampleVi())
                .audioUrl(enriched.getAudioUrl())
                .build();

        return createWord(req);
    }

    private String cleanText(String text) {
        if (text == null || text.isBlank()) return "";
        String cleaned = text;
        if (cleaned.contains("%") || cleaned.contains("&")) {
            try {
                String safe = cleaned.replace("+", "%2B");
                cleaned = URLDecoder.decode(safe, StandardCharsets.UTF_8);
            } catch (Exception ignored) {}
        }
        return cleaned.replace("%2C", ",")
                .replace("%2c", ",")
                .replace("%28", "(")
                .replace("%29", ")")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .trim();
    }
}
