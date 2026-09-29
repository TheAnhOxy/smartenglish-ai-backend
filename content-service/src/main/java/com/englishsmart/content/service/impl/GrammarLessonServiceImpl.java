package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.request.GrammarLessonFilterDTO;
import com.englishsmart.content.dto.request.GrammarLessonRequestDTO;
import com.englishsmart.content.dto.response.GrammarLessonResponseDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.entity.GrammarLesson;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.englishsmart.content.repository.GrammarLessonRepository;
import com.englishsmart.content.service.GrammarLessonService;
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
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class GrammarLessonServiceImpl implements GrammarLessonService {

    private final GrammarLessonRepository repository;
    private final ModelMapper modelMapper;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "grammar_page", key = "{#filter != null ? #filter.search : '', #filter != null ? #filter.topic : '', #filter != null ? #filter.cefrLevel : '', #filter != null ? #filter.status : '', #filter != null ? #filter.trash : false, #filter != null ? #filter.sortBy : '', #filter != null ? #filter.page : 1, #filter != null ? #filter.size : 8}")
    public PageResponseDTO<GrammarLessonResponseDTO> getLessons(GrammarLessonFilterDTO filter) {
        if (filter == null) {
            filter = GrammarLessonFilterDTO.builder().build();
        }

        Sort sort = resolveSort(filter.getSortBy());
        int page = Math.max(1, filter.getPage());
        int size = filter.getSize() > 0 ? filter.getSize() : 8;
        Pageable pageable = PageRequest.of(page - 1, size, sort);

        String searchParam   = (filter.getSearch()    != null && !filter.getSearch().isBlank())    ? filter.getSearch().trim()    : null;
        String topicParam    = (filter.getTopic()     != null && !filter.getTopic().isBlank())     ? filter.getTopic().trim()     : null;
        String cefrParam     = (filter.getCefrLevel() != null && !filter.getCefrLevel().isBlank()) ? filter.getCefrLevel().trim() : null;
        String statusParam   = (filter.getStatus()    != null && !filter.getStatus().isBlank())    ? filter.getStatus().trim()    : null;
        boolean trashParam   = filter.isTrash();

        Page<GrammarLesson> pageData = repository.findWithFilters(
                searchParam, topicParam, cefrParam, statusParam, trashParam, pageable
        );

        List<GrammarLessonResponseDTO> items = pageData.getContent().stream()
                .map(entity -> modelMapper.map(entity, GrammarLessonResponseDTO.class))
                .toList();

        return PageResponseDTO.<GrammarLessonResponseDTO>builder()
                .items(items)
                .total(pageData.getTotalElements())
                .page(page)
                .size(size)
                .totalPages(pageData.getTotalPages())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "grammar_detail", key = "#id")
    public GrammarLessonResponseDTO getLessonById(Long id) {
        GrammarLesson entity = findOrThrow(id);
        return modelMapper.map(entity, GrammarLessonResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "grammar_page", allEntries = true),
            @CacheEvict(value = "grammar_detail", allEntries = true),
            @CacheEvict(value = "grammar_topics", allEntries = true),
            @CacheEvict(value = "grammar_trash_count", allEntries = true)
    })
    public GrammarLessonResponseDTO createLesson(GrammarLessonRequestDTO request) {
        GrammarLesson entity = modelMapper.map(request, GrammarLesson.class);
        if (entity.getStatus() == null || entity.getStatus().isBlank()) {
            entity.setStatus("published");
        }
        if (entity.getSampleExercises() != null) {
            entity.setExerciseCount(entity.getSampleExercises().size());
        } else {
            entity.setExerciseCount(0);
        }
        entity.setDeletedAt(null);
        GrammarLesson saved = repository.save(entity);
        log.info("Tạo bài học ngữ pháp mới: id={}, title={}, topic={}", saved.getId(), saved.getTitle(), saved.getTopic());
        return modelMapper.map(saved, GrammarLessonResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "grammar_page", allEntries = true),
            @CacheEvict(value = "grammar_detail", allEntries = true),
            @CacheEvict(value = "grammar_topics", allEntries = true),
            @CacheEvict(value = "grammar_trash_count", allEntries = true)
    })
    public GrammarLessonResponseDTO updateLesson(Long id, GrammarLessonRequestDTO request) {
        GrammarLesson entity = findOrThrow(id);
        modelMapper.map(request, entity);
        if (entity.getSampleExercises() != null) {
            entity.setExerciseCount(entity.getSampleExercises().size());
        }
        GrammarLesson saved = repository.save(entity);
        log.info("Cập nhật bài học ngữ pháp: id={}, title={}", saved.getId(), saved.getTitle());
        return modelMapper.map(saved, GrammarLessonResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "grammar_page", allEntries = true),
            @CacheEvict(value = "grammar_detail", allEntries = true),
            @CacheEvict(value = "grammar_topics", allEntries = true),
            @CacheEvict(value = "grammar_trash_count", allEntries = true)
    })
    public GrammarLessonResponseDTO togglePublish(Long id) {
        GrammarLesson entity = findOrThrow(id);
        String newStatus = "published".equals(entity.getStatus()) ? "draft" : "published";
        entity.setStatus(newStatus);
        GrammarLesson saved = repository.save(entity);
        log.info("Đổi trạng thái bài học ngữ pháp id={} → {}", id, newStatus);
        return modelMapper.map(saved, GrammarLessonResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "grammar_page", allEntries = true),
            @CacheEvict(value = "grammar_detail", allEntries = true),
            @CacheEvict(value = "grammar_topics", allEntries = true),
            @CacheEvict(value = "grammar_trash_count", allEntries = true)
    })
    public void deleteLesson(Long id) {
        GrammarLesson entity = findOrThrow(id);
        entity.setDeletedAt(OffsetDateTime.now());
        repository.save(entity);
        log.info("Đã xóa mềm bài học ngữ pháp (đưa vào thùng rác): id={}, title={}", id, entity.getTitle());
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "grammar_page", allEntries = true),
            @CacheEvict(value = "grammar_detail", allEntries = true),
            @CacheEvict(value = "grammar_topics", allEntries = true),
            @CacheEvict(value = "grammar_trash_count", allEntries = true)
    })
    public GrammarLessonResponseDTO restoreLesson(Long id) {
        GrammarLesson entity = findOrThrow(id);
        entity.setDeletedAt(null);
        GrammarLesson saved = repository.save(entity);
        log.info("Đã khôi phục bài học ngữ pháp từ thùng rác: id={}, title={}", id, saved.getTitle());
        return modelMapper.map(saved, GrammarLessonResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "grammar_page", allEntries = true),
            @CacheEvict(value = "grammar_detail", allEntries = true),
            @CacheEvict(value = "grammar_topics", allEntries = true),
            @CacheEvict(value = "grammar_trash_count", allEntries = true)
    })
    public void permanentDeleteLesson(Long id) {
        GrammarLesson entity = findOrThrow(id);
        repository.delete(entity);
        log.info("Đã xóa vĩnh viễn bài học ngữ pháp khỏi CSDL: id={}, title={}", id, entity.getTitle());
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "grammar_page", allEntries = true),
            @CacheEvict(value = "grammar_detail", allEntries = true),
            @CacheEvict(value = "grammar_topics", allEntries = true),
            @CacheEvict(value = "grammar_trash_count", allEntries = true)
    })
    public GrammarLessonResponseDTO duplicateLesson(Long id, String authorName, String authorEmail) {
        GrammarLesson original = findOrThrow(id);
        GrammarLesson copy = GrammarLesson.builder()
                .title(original.getTitle() + " (Bản sao)")
                .topic(original.getTopic())
                .cefrLevel(original.getCefrLevel())
                .description(original.getDescription())
                .formula(original.getFormula())
                .keyRules(original.getKeyRules() != null ? new ArrayList<>(original.getKeyRules()) : null)
                .examples(original.getExamples() != null ? new ArrayList<>(original.getExamples()) : null)
                .sampleExercises(original.getSampleExercises() != null ? new ArrayList<>(original.getSampleExercises()) : null)
                .exerciseCount(original.getExerciseCount())
                .status("draft")
                .authorName(authorName != null && !authorName.isBlank() ? authorName : original.getAuthorName())
                .authorEmail(authorEmail != null && !authorEmail.isBlank() ? authorEmail : original.getAuthorEmail())
                .deletedAt(null)
                .build();

        GrammarLesson saved = repository.save(copy);
        log.info("Nhân bản bài học ngữ pháp: originalId={}, newId={}", id, saved.getId());
        return modelMapper.map(saved, GrammarLessonResponseDTO.class);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "grammar_topics")
    public List<String> getTopics() {
        return repository.findDistinctTopics();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "grammar_trash_count")
    public long getTrashCount() {
        return repository.countTrash();
    }

    // ─── Private helpers ──────────────────────────────────────────────────────

    private GrammarLesson findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy bài học ngữ pháp với id=" + id
                ));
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
}
