package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.request.PronunciationLessonRequestDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.dto.response.PronunciationLessonResponseDTO;
import com.englishsmart.content.entity.PronunciationLesson;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.englishsmart.content.repository.PronunciationLessonRepository;
import com.englishsmart.content.service.PronunciationLessonService;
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
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class PronunciationLessonServiceImpl implements PronunciationLessonService {

    private static final String CACHE_PAGE = "pronunciation_page";
    private static final String CACHE_DETAIL = "pronunciation_detail";
    private static final String CACHE_TRASH = "pronunciation_trash";

    private final PronunciationLessonRepository repository;
    private final ModelMapper modelMapper;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_PAGE, key = "{#search, #category, #cefrLevel, #status, #sortBy, #page, #size, #trash}")
    public PageResponseDTO<PronunciationLessonResponseDTO> getLessons(
            String search, String category, String cefrLevel, String status,
            String sortBy, int page, int size, boolean trash
    ) {
        Sort sort = resolveSort(sortBy);
        Pageable pageable = PageRequest.of(Math.max(0, page - 1), size, sort);

        String searchParam   = (search    != null && !search.isBlank())    ? search.trim()    : null;
        String categoryParam = (category  != null && !category.isBlank())  ? category.trim()  : null;
        String cefrParam     = (cefrLevel != null && !cefrLevel.isBlank()) ? cefrLevel.trim() : null;
        String statusParam   = (status    != null && !status.isBlank())    ? status.trim()    : null;

        Page<PronunciationLesson> pageData = repository.findWithFilters(
                searchParam, categoryParam, cefrParam, statusParam, trash, pageable
        );

        List<PronunciationLessonResponseDTO> items = pageData.getContent().stream()
                .map(entity -> modelMapper.map(entity, PronunciationLessonResponseDTO.class))
                .toList();

        return PageResponseDTO.<PronunciationLessonResponseDTO>builder()
                .items(items)
                .total(pageData.getTotalElements())
                .page(page)
                .size(size)
                .totalPages(pageData.getTotalPages())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_DETAIL, key = "#id")
    public PronunciationLessonResponseDTO getLessonById(Long id) {
        PronunciationLesson entity = findOrThrow(id);
        return modelMapper.map(entity, PronunciationLessonResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE, allEntries = true),
            @CacheEvict(value = CACHE_DETAIL, allEntries = true),
            @CacheEvict(value = CACHE_TRASH, allEntries = true)
    })
    public PronunciationLessonResponseDTO createLesson(PronunciationLessonRequestDTO request) {
        PronunciationLesson entity = modelMapper.map(request, PronunciationLesson.class);
        // Ensure default status
        if (entity.getStatus() == null || entity.getStatus().isBlank()) {
            entity.setStatus("draft");
        }
        if (entity.getAudioSampleCount() == null) {
            entity.setAudioSampleCount(0);
        }
        PronunciationLesson saved = repository.save(entity);
        log.info("Tạo bài phát âm mới: id={}, title={}", saved.getId(), saved.getTitle());
        return modelMapper.map(saved, PronunciationLessonResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE, allEntries = true),
            @CacheEvict(value = CACHE_DETAIL, allEntries = true),
            @CacheEvict(value = CACHE_TRASH, allEntries = true)
    })
    public PronunciationLessonResponseDTO updateLesson(Long id, PronunciationLessonRequestDTO request) {
        PronunciationLesson entity = findOrThrow(id);
        modelMapper.map(request, entity);
        PronunciationLesson saved = repository.save(entity);
        log.info("Cập nhật bài phát âm: id={}, title={}", saved.getId(), saved.getTitle());
        return modelMapper.map(saved, PronunciationLessonResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE, allEntries = true),
            @CacheEvict(value = CACHE_DETAIL, allEntries = true),
            @CacheEvict(value = CACHE_TRASH, allEntries = true)
    })
    public PronunciationLessonResponseDTO togglePublish(Long id) {
        PronunciationLesson entity = findOrThrow(id);
        String newStatus = "published".equals(entity.getStatus()) ? "draft" : "published";
        entity.setStatus(newStatus);
        PronunciationLesson saved = repository.save(entity);
        log.info("Đổi trạng thái bài phát âm id={} → {}", id, newStatus);
        return modelMapper.map(saved, PronunciationLessonResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE, allEntries = true),
            @CacheEvict(value = CACHE_DETAIL, allEntries = true),
            @CacheEvict(value = CACHE_TRASH, allEntries = true)
    })
    public void deleteLesson(Long id) {
        PronunciationLesson entity = findOrThrow(id);
        entity.setDeletedAt(OffsetDateTime.now());
        repository.save(entity);
        log.info("Đã xóa mềm bài phát âm (chuyển vào thùng rác): id={}, title={}", id, entity.getTitle());
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE, allEntries = true),
            @CacheEvict(value = CACHE_DETAIL, allEntries = true),
            @CacheEvict(value = CACHE_TRASH, allEntries = true)
    })
    public PronunciationLessonResponseDTO restoreLesson(Long id) {
        PronunciationLesson entity = findOrThrow(id);
        entity.setDeletedAt(null);
        PronunciationLesson saved = repository.save(entity);
        log.info("Đã khôi phục bài phát âm từ thùng rác: id={}, title={}", id, entity.getTitle());
        return modelMapper.map(saved, PronunciationLessonResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE, allEntries = true),
            @CacheEvict(value = CACHE_DETAIL, allEntries = true),
            @CacheEvict(value = CACHE_TRASH, allEntries = true)
    })
    public void permanentDeleteLesson(Long id) {
        PronunciationLesson entity = findOrThrow(id);
        repository.delete(entity);
        log.info("Đã xóa vĩnh viễn bài phát âm khỏi CSDL: id={}, title={}", id, entity.getTitle());
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_TRASH, key = "'count'")
    public long getTrashCount() {
        return repository.countTrash();
    }

    // ─── Private helpers ──────────────────────────────────────────────────────

    private PronunciationLesson findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy bài phát âm với id=" + id
                ));
    }

    private Sort resolveSort(String sortBy) {
        if (sortBy == null) return Sort.by(Sort.Direction.DESC, "createdAt");
        return switch (sortBy) {
            case "title_asc"       -> Sort.by(Sort.Direction.ASC,  "title");
            case "title_desc"      -> Sort.by(Sort.Direction.DESC, "title");
            case "created_asc"     -> Sort.by(Sort.Direction.ASC,  "createdAt");
            case "updated_desc"    -> Sort.by(Sort.Direction.DESC, "updatedAt");
            default                -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
    }
}
