package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.request.ListeningLessonFilterDTO;
import com.englishsmart.content.dto.request.ListeningLessonRequestDTO;
import com.englishsmart.content.dto.response.ListeningLessonResponseDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.entity.ListeningLesson;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.englishsmart.content.repository.ListeningLessonRepository;
import com.englishsmart.content.service.ListeningLessonService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class ListeningLessonServiceImpl implements ListeningLessonService {

    private final ListeningLessonRepository repository;
    private final ModelMapper modelMapper;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "listening_page", key = "{#filter != null ? #filter.search : '', #filter != null ? #filter.category : '', #filter != null ? #filter.cefrLevel : '', #filter != null ? #filter.topic : '', #filter != null ? #filter.accent : '', #filter != null ? #filter.status : '', #filter != null ? #filter.trash : false, #filter != null ? #filter.sortBy : '', #filter != null ? #filter.page : 1, #filter != null ? #filter.size : 10}")
    public PageResponseDTO<ListeningLessonResponseDTO> getLessons(ListeningLessonFilterDTO filter) {
        if (filter == null) {
            filter = ListeningLessonFilterDTO.builder().build();
        }

        Sort sort = resolveSort(filter.getSortBy());
        int page = Math.max(1, filter.getPage());
        int size = filter.getSize() > 0 ? filter.getSize() : 10;
        Pageable pageable = PageRequest.of(page - 1, size, sort);

        String searchParam   = (filter.getSearch()    != null && !filter.getSearch().isBlank())    ? filter.getSearch().trim()    : null;
        String categoryParam = (filter.getCategory()  != null && !filter.getCategory().isBlank())  ? filter.getCategory().trim()  : null;
        String cefrParam     = (filter.getCefrLevel() != null && !filter.getCefrLevel().isBlank()) ? filter.getCefrLevel().trim() : null;
        String topicParam    = (filter.getTopic()     != null && !filter.getTopic().isBlank())     ? filter.getTopic().trim()     : null;
        String accentParam   = (filter.getAccent()    != null && !filter.getAccent().isBlank())    ? filter.getAccent().trim()    : null;
        String statusParam   = (filter.getStatus()    != null && !filter.getStatus().isBlank())    ? filter.getStatus().trim()    : null;
        boolean trashParam   = filter.isTrash();

        Page<ListeningLesson> pageData = repository.findWithFilters(
                searchParam, categoryParam, cefrParam, topicParam, accentParam, statusParam, trashParam, pageable
        );

        List<ListeningLessonResponseDTO> items = pageData.getContent().stream()
                .map(this::mapToDTO)
                .toList();

        return PageResponseDTO.<ListeningLessonResponseDTO>builder()
                .items(items)
                .total(pageData.getTotalElements())
                .page(page)
                .size(size)
                .totalPages(pageData.getTotalPages())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "listening_detail", key = "#id")
    public ListeningLessonResponseDTO getLessonById(Long id) {
        ListeningLesson entity = findOrThrow(id);
        return mapToDTO(entity);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "listening_page", allEntries = true),
            @CacheEvict(value = "listening_detail", allEntries = true),
            @CacheEvict(value = "listening_stats", allEntries = true),
            @CacheEvict(value = "listening_topics", allEntries = true),
            @CacheEvict(value = "listening_categories", allEntries = true),
            @CacheEvict(value = "listening_published", allEntries = true)
    })
    public ListeningLessonResponseDTO createLesson(ListeningLessonRequestDTO request, String authorName, String authorEmail) {
        String finalAuthor = (request.getAuthorName() != null && !request.getAuthorName().isBlank())
                ? request.getAuthorName()
                : (authorName != null ? authorName : "Admin");

        ListeningLesson entity = modelMapper.map(request, ListeningLesson.class);
        entity.setId(null);
        if (entity.getCefrLevel() == null) entity.setCefrLevel("B1");
        if (entity.getTopic() == null) entity.setTopic("Kinh doanh");
        if (entity.getCategory() == null) entity.setCategory("CONVERSATION");
        if (entity.getAccent() == null) entity.setAccent("US Accent");
        if (entity.getDurationSec() == null) entity.setDurationSec(60);
        if (entity.getDuration() == null) entity.setDuration("01:00");
        if (entity.getSyncedTranscripts() == null) entity.setSyncedTranscripts(request.getSyncedTranscripts() != null ? request.getSyncedTranscripts() : new ArrayList<>());
        if (entity.getVoiceConfig() == null) entity.setVoiceConfig(request.getVoiceConfig() != null ? request.getVoiceConfig() : defaultVoiceConfig(request.getAccent()));
        if (entity.getQuestions() == null) entity.setQuestions(request.getQuestions() != null ? request.getQuestions() : new ArrayList<>());
        if (entity.getStatus() == null || entity.getStatus().isBlank()) entity.setStatus("published");
        entity.setAuthorName(finalAuthor);
        entity.setAuthorEmail(request.getAuthorEmail() != null ? request.getAuthorEmail() : authorEmail);
        entity.setIsDeleted(false);

        ListeningLesson saved = repository.save(entity);
        log.info("Tạo bài luyện nghe mới với ModelMapper: id={}, title={}, category={}", saved.getId(), saved.getTitle(), saved.getCategory());
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "listening_page", allEntries = true),
            @CacheEvict(value = "listening_detail", allEntries = true),
            @CacheEvict(value = "listening_stats", allEntries = true),
            @CacheEvict(value = "listening_topics", allEntries = true),
            @CacheEvict(value = "listening_categories", allEntries = true),
            @CacheEvict(value = "listening_published", allEntries = true)
    })
    public ListeningLessonResponseDTO updateLesson(Long id, ListeningLessonRequestDTO request) {
        ListeningLesson entity = findOrThrow(id);

        modelMapper.map(request, entity);
        if (request.getSyncedTranscripts() != null) entity.setSyncedTranscripts(request.getSyncedTranscripts());
        if (request.getVoiceConfig() != null) entity.setVoiceConfig(request.getVoiceConfig());
        if (request.getQuestions() != null) entity.setQuestions(request.getQuestions());

        ListeningLesson saved = repository.save(entity);
        log.info("Cập nhật bài luyện nghe với ModelMapper: id={}, title={}", saved.getId(), saved.getTitle());
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "listening_page", allEntries = true),
            @CacheEvict(value = "listening_detail", allEntries = true),
            @CacheEvict(value = "listening_stats", allEntries = true),
            @CacheEvict(value = "listening_topics", allEntries = true),
            @CacheEvict(value = "listening_categories", allEntries = true),
            @CacheEvict(value = "listening_published", allEntries = true)
    })
    public ListeningLessonResponseDTO togglePublish(Long id) {
        ListeningLesson entity = findOrThrow(id);
        String newStatus = "published".equals(entity.getStatus()) ? "draft" : "published";
        entity.setStatus(newStatus);
        ListeningLesson saved = repository.save(entity);
        log.info("Đổi trạng thái bài nghe id={} -> {}", id, newStatus);
        return ListeningLessonResponseDTO.fromEntity(saved);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "listening_page", allEntries = true),
            @CacheEvict(value = "listening_detail", allEntries = true),
            @CacheEvict(value = "listening_stats", allEntries = true),
            @CacheEvict(value = "listening_topics", allEntries = true),
            @CacheEvict(value = "listening_categories", allEntries = true),
            @CacheEvict(value = "listening_published", allEntries = true)
    })
    public ListeningLessonResponseDTO duplicateLesson(Long id, String authorName, String authorEmail) {
        ListeningLesson original = findOrThrow(id);
        ListeningLesson copy = modelMapper.map(original, ListeningLesson.class);
        copy.setId(null);
        copy.setTitle(original.getTitle() + " (Bản sao)");
        copy.setStatus("draft");
        if (authorName != null && !authorName.isBlank()) copy.setAuthorName(authorName);
        if (authorEmail != null && !authorEmail.isBlank()) copy.setAuthorEmail(authorEmail);
        copy.setIsDeleted(false);
        copy.setDeletedAt(null);
        copy.setDeletedBy(null);

        ListeningLesson saved = repository.save(copy);
        log.info("Nhân bản bài luyện nghe với ModelMapper: originalId={}, newId={}", id, saved.getId());
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "listening_page", allEntries = true),
            @CacheEvict(value = "listening_detail", allEntries = true),
            @CacheEvict(value = "listening_stats", allEntries = true),
            @CacheEvict(value = "listening_topics", allEntries = true),
            @CacheEvict(value = "listening_categories", allEntries = true),
            @CacheEvict(value = "listening_published", allEntries = true)
    })
    public void deleteLesson(Long id, String deletedBy) {
        ListeningLesson entity = findOrThrow(id);
        entity.setIsDeleted(true);
        entity.setDeletedAt(OffsetDateTime.now());
        entity.setDeletedBy(deletedBy != null ? deletedBy : "Admin");
        repository.save(entity);
        log.info("Đã xóa mềm bài luyện nghe: id={}, title={}, deletedBy={}", id, entity.getTitle(), deletedBy);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "listening_page", allEntries = true),
            @CacheEvict(value = "listening_detail", allEntries = true),
            @CacheEvict(value = "listening_stats", allEntries = true),
            @CacheEvict(value = "listening_topics", allEntries = true),
            @CacheEvict(value = "listening_categories", allEntries = true),
            @CacheEvict(value = "listening_published", allEntries = true)
    })
    public ListeningLessonResponseDTO restoreLesson(Long id) {
        ListeningLesson entity = findOrThrow(id);
        entity.setIsDeleted(false);
        entity.setDeletedAt(null);
        entity.setDeletedBy(null);
        ListeningLesson saved = repository.save(entity);
        log.info("Khôi phục bài luyện nghe từ thùng rác: id={}, title={}", id, saved.getTitle());
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "listening_page", allEntries = true),
            @CacheEvict(value = "listening_detail", allEntries = true),
            @CacheEvict(value = "listening_stats", allEntries = true),
            @CacheEvict(value = "listening_topics", allEntries = true),
            @CacheEvict(value = "listening_categories", allEntries = true),
            @CacheEvict(value = "listening_published", allEntries = true)
    })
    public void permanentDeleteLesson(Long id) {
        ListeningLesson entity = findOrThrow(id);
        repository.delete(entity);
        log.info("Xóa vĩnh viễn bài luyện nghe: id={}, title={}", id, entity.getTitle());
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "listening_stats")
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        long published = repository.countPublished();
        long draft = repository.countDraft();
        long review = repository.countReview();
        long trash = repository.countTrash();
        long total = published + draft + review;

        stats.put("total", total);
        stats.put("published", published);
        stats.put("draft", draft);
        stats.put("review", review);
        stats.put("trash", trash);
        return stats;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "listening_topics")
    public List<String> getTopics() {
        return repository.findDistinctTopics();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "listening_categories")
    public List<String> getCategories() {
        return repository.findDistinctCategories();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "listening_published", key = "{#cefrLevel, #topic}")
    public List<ListeningLessonResponseDTO> getPublishedLessons(String cefrLevel, String topic) {
        String cefr = (cefrLevel != null && !cefrLevel.isBlank()) ? cefrLevel.trim() : null;
        String top = (topic != null && !topic.isBlank()) ? topic.trim() : null;

        return repository.findPublishedLessons(cefr, top).stream()
                .map(this::mapToDTO)
                .collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));
    }

    // ─── Private helpers ──────────────────────────────────────────────────────

    private ListeningLessonResponseDTO mapToDTO(ListeningLesson entity) {
        if (entity == null) return null;
        ListeningLessonResponseDTO dto = modelMapper.map(entity, ListeningLessonResponseDTO.class);
        if (dto.getTitleVi() == null) dto.setTitleVi(entity.getTitle());
        if (dto.getTitleEn() == null) dto.setTitleEn(entity.getTitle());
        if (dto.getEstimatedMin() == null) {
            int estMin = entity.getDurationSec() != null ? Math.max(1, entity.getDurationSec() / 60) : 5;
            dto.setEstimatedMin((short) estMin);
        }
        if (dto.getXpReward() == null) dto.setXpReward(30);
        if (dto.getWaveform() == null || dto.getWaveform().isEmpty()) {
            dto.setWaveform(List.of(8, 16, 12, 22, 15, 9, 20, 14, 25, 11, 18, 13, 7, 19, 10));
        }
        return dto;
    }

    private ListeningLesson findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài luyện nghe với ID = " + id));
    }

    private Sort resolveSort(String sortBy) {
        if (sortBy == null) return Sort.by(Sort.Direction.DESC, "createdAt");
        return switch (sortBy) {
            case "title_asc"    -> Sort.by(Sort.Direction.ASC,  "title");
            case "title_desc"   -> Sort.by(Sort.Direction.DESC, "title");
            case "created_asc"  -> Sort.by(Sort.Direction.ASC,  "createdAt");
            case "updated_desc" -> Sort.by(Sort.Direction.DESC, "updatedAt");
            default             -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
    }

    private Map<String, Object> defaultVoiceConfig(String accent) {
        Map<String, Object> config = new HashMap<>();
        config.put("speaker", "Jenny (US Natural)");
        config.put("speed", 1.0);
        config.put("pitch", 1.0);
        config.put("fallbackToWebSpeech", true);
        return config;
    }
}
