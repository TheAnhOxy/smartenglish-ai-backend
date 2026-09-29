package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.request.ExamFilterDTO;
import com.englishsmart.content.dto.request.ExamRequestDTO;
import com.englishsmart.content.dto.response.ExamResponseDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.entity.Exam;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.englishsmart.content.repository.ExamRepository;
import com.englishsmart.content.service.ExamService;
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
public class ExamServiceImpl implements ExamService {

    private final ExamRepository repository;
    private final ModelMapper modelMapper;

    // ─── Cache Constants ──────────────────────────────────────────────────────
    private static final String CACHE_PAGE       = "exam_page";
    private static final String CACHE_DETAIL     = "exam_detail";
    private static final String CACHE_CATEGORIES = "exam_categories";
    private static final String CACHE_TRASH      = "exam_trash_count";

    // ─── Read Operations ──────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_PAGE, key = "{#filter != null ? #filter.search : '', #filter != null ? #filter.category : '', #filter != null ? #filter.cefrLevel : '', #filter != null ? #filter.status : '', #filter != null ? #filter.trash : false, #filter != null ? #filter.sortBy : '', #filter != null ? #filter.page : 1, #filter != null ? #filter.size : 8}")
    public PageResponseDTO<ExamResponseDTO> getExams(ExamFilterDTO filter) {
        if (filter == null) {
            filter = ExamFilterDTO.builder().build();
        }

        Sort sort = resolveSort(filter.getSortBy());
        int page = Math.max(1, filter.getPage());
        int size = filter.getSize() > 0 ? filter.getSize() : 8;
        Pageable pageable = PageRequest.of(page - 1, size, sort);

        String searchParam   = (filter.getSearch()    != null && !filter.getSearch().isBlank())    ? filter.getSearch().trim()    : null;
        String categoryParam = (filter.getCategory()  != null && !filter.getCategory().isBlank())  ? filter.getCategory().trim()  : null;
        String cefrParam     = (filter.getCefrLevel() != null && !filter.getCefrLevel().isBlank()) ? filter.getCefrLevel().trim() : null;
        String statusParam   = (filter.getStatus()    != null && !filter.getStatus().isBlank())    ? filter.getStatus().trim()    : null;
        boolean trashParam   = filter.isTrash();

        Page<Exam> pageData = repository.findWithFilters(
                searchParam, categoryParam, cefrParam, statusParam, trashParam, pageable
        );

        List<ExamResponseDTO> items = pageData.getContent().stream()
                .map(entity -> modelMapper.map(entity, ExamResponseDTO.class))
                .toList();

        return PageResponseDTO.<ExamResponseDTO>builder()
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
    public ExamResponseDTO getExamById(Long id) {
        Exam entity = findOrThrow(id);
        return modelMapper.map(entity, ExamResponseDTO.class);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_CATEGORIES)
    public List<String> getCategories() {
        return repository.findDistinctCategories();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_TRASH)
    public long getTrashCount() {
        return repository.countTrash();
    }

    // ─── Write Operations ─────────────────────────────────────────────────────

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE,       allEntries = true),
            @CacheEvict(value = CACHE_DETAIL,     allEntries = true),
            @CacheEvict(value = CACHE_CATEGORIES, allEntries = true),
            @CacheEvict(value = CACHE_TRASH,      allEntries = true)
    })
    public ExamResponseDTO createExam(ExamRequestDTO request) {
        Exam entity = modelMapper.map(request, Exam.class);

        // Đếm số câu hỏi nếu chưa nhập
        if (entity.getTotalQuestions() == null || entity.getTotalQuestions() <= 0) {
            entity.setTotalQuestions(entity.getQuestions() != null ? entity.getQuestions().size() : 0);
        }

        if (entity.getStatus() == null || entity.getStatus().isBlank()) {
            entity.setStatus("published");
        }

        Exam saved = repository.save(entity);
        log.info("Đã tạo đề thi / bài kiểm tra mới: ID={}, Title='{}'", saved.getId(), saved.getTitle());
        return modelMapper.map(saved, ExamResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE,       allEntries = true),
            @CacheEvict(value = CACHE_DETAIL,     key = "#id"),
            @CacheEvict(value = CACHE_CATEGORIES, allEntries = true),
            @CacheEvict(value = CACHE_TRASH,      allEntries = true)
    })
    public ExamResponseDTO updateExam(Long id, ExamRequestDTO request) {
        Exam entity = findOrThrow(id);

        entity.setTitle(request.getTitle());
        entity.setDescription(request.getDescription());
        entity.setCategory(request.getCategory());
        entity.setCefrLevel(request.getCefrLevel() != null ? request.getCefrLevel() : "B1");
        entity.setDurationMinutes(request.getDurationMinutes());
        entity.setPassingScore(request.getPassingScore());
        entity.setXpReward(request.getXpReward());
        entity.setSections(request.getSections());
        entity.setQuestions(request.getQuestions());

        int calculatedTotal = request.getQuestions() != null ? request.getQuestions().size() : 0;
        entity.setTotalQuestions(request.getTotalQuestions() != null && request.getTotalQuestions() > 0 ? request.getTotalQuestions() : calculatedTotal);

        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            entity.setStatus(request.getStatus());
        }

        Exam updated = repository.save(entity);
        log.info("Đã cập nhật bài thi: ID={}, Title='{}'", updated.getId(), updated.getTitle());
        return modelMapper.map(updated, ExamResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE,   allEntries = true),
            @CacheEvict(value = CACHE_DETAIL, key = "#id")
    })
    public ExamResponseDTO togglePublish(Long id) {
        Exam entity = findOrThrow(id);
        String nextStatus = "published".equalsIgnoreCase(entity.getStatus()) ? "draft" : "published";
        entity.setStatus(nextStatus);
        Exam saved = repository.save(entity);
        log.info("Đã đổi trạng thái bài thi ID={} sang '{}'", id, nextStatus);
        return modelMapper.map(saved, ExamResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE,       allEntries = true),
            @CacheEvict(value = CACHE_CATEGORIES, allEntries = true)
    })
    public ExamResponseDTO duplicateExam(Long id, String authorName, String authorEmail) {
        Exam original = findOrThrow(id);

        Exam duplicated = Exam.builder()
                .title(original.getTitle() + " (Bản sao)")
                .description(original.getDescription())
                .category(original.getCategory())
                .cefrLevel(original.getCefrLevel())
                .durationMinutes(original.getDurationMinutes())
                .totalQuestions(original.getTotalQuestions())
                .passingScore(original.getPassingScore())
                .xpReward(original.getXpReward())
                .sections(original.getSections() != null ? new ArrayList<>(original.getSections()) : new ArrayList<>())
                .questions(original.getQuestions() != null ? new ArrayList<>(original.getQuestions()) : new ArrayList<>())
                .status("draft")
                .authorName((authorName != null && !authorName.isBlank()) ? authorName : original.getAuthorName())
                .authorEmail((authorEmail != null && !authorEmail.isBlank()) ? authorEmail : original.getAuthorEmail())
                .build();

        Exam saved = repository.save(duplicated);
        log.info("Đã nhân bản bài thi ID={} thành ID={}", id, saved.getId());
        return modelMapper.map(saved, ExamResponseDTO.class);
    }

    // ─── Trash & Delete Operations ────────────────────────────────────────────

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE,       allEntries = true),
            @CacheEvict(value = CACHE_DETAIL,     key = "#id"),
            @CacheEvict(value = CACHE_CATEGORIES, allEntries = true),
            @CacheEvict(value = CACHE_TRASH,      allEntries = true)
    })
    public void deleteExam(Long id) {
        Exam entity = findOrThrow(id);
        entity.setDeletedAt(OffsetDateTime.now());
        repository.save(entity);
        log.info("Đã chuyển bài thi ID={} vào thùng rác", id);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE,       allEntries = true),
            @CacheEvict(value = CACHE_DETAIL,     key = "#id"),
            @CacheEvict(value = CACHE_CATEGORIES, allEntries = true),
            @CacheEvict(value = CACHE_TRASH,      allEntries = true)
    })
    public void restoreExam(Long id) {
        Exam entity = findOrThrow(id);
        entity.setDeletedAt(null);
        repository.save(entity);
        log.info("Đã khôi phục bài thi ID={} từ thùng rác", id);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE,       allEntries = true),
            @CacheEvict(value = CACHE_DETAIL,     key = "#id"),
            @CacheEvict(value = CACHE_CATEGORIES, allEntries = true),
            @CacheEvict(value = CACHE_TRASH,      allEntries = true)
    })
    public void permanentDeleteExam(Long id) {
        Exam entity = findOrThrow(id);
        repository.delete(entity);
        log.info("Đã xóa vĩnh viễn bài thi ID={}", id);
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private Exam findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài thi với ID: " + id));
    }

    private Sort resolveSort(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) return Sort.by(Sort.Direction.DESC, "createdAt");
        return switch (sortBy.toLowerCase()) {
            case "created_asc"     -> Sort.by(Sort.Direction.ASC,  "createdAt");
            case "title_asc"       -> Sort.by(Sort.Direction.ASC,  "title");
            case "title_desc"      -> Sort.by(Sort.Direction.DESC, "title");
            case "duration_asc"    -> Sort.by(Sort.Direction.ASC,  "durationMinutes");
            case "duration_desc"   -> Sort.by(Sort.Direction.DESC, "durationMinutes");
            case "questions_asc"   -> Sort.by(Sort.Direction.ASC,  "totalQuestions");
            case "questions_desc"  -> Sort.by(Sort.Direction.DESC, "totalQuestions");
            default                -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
    }
}
