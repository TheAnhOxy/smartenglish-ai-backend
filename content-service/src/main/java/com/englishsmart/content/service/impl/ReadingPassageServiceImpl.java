package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.request.ReadingPassageFilterDTO;
import com.englishsmart.content.dto.request.ReadingPassageRequestDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.dto.response.ReadingPassageResponseDTO;
import com.englishsmart.content.entity.ReadingPassage;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.englishsmart.content.repository.ReadingPassageRepository;
import com.englishsmart.content.service.ReadingPassageService;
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
public class ReadingPassageServiceImpl implements ReadingPassageService {

    private final ReadingPassageRepository repository;
    private final ModelMapper modelMapper;

    // ─── Cache constants ──────────────────────────────────────────────────────
    private static final String CACHE_PAGE    = "reading_page";
    private static final String CACHE_DETAIL  = "reading_detail";
    private static final String CACHE_TOPICS  = "reading_topics";
    private static final String CACHE_TRASH   = "reading_trash_count";

    // ─── Read operations ──────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_PAGE, key = "{#filter != null ? #filter.search : '', #filter != null ? #filter.topic : '', #filter != null ? #filter.cefrLevel : '', #filter != null ? #filter.status : '', #filter != null ? #filter.trash : false, #filter != null ? #filter.sortBy : '', #filter != null ? #filter.page : 1, #filter != null ? #filter.size : 8}")
    public PageResponseDTO<ReadingPassageResponseDTO> getPassages(ReadingPassageFilterDTO filter) {
        if (filter == null) {
            filter = ReadingPassageFilterDTO.builder().build();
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

        Page<ReadingPassage> pageData = repository.findWithFilters(
                searchParam, topicParam, cefrParam, statusParam, trashParam, pageable
        );

        List<ReadingPassageResponseDTO> items = pageData.getContent().stream()
                .map(entity -> modelMapper.map(entity, ReadingPassageResponseDTO.class))
                .toList();

        return PageResponseDTO.<ReadingPassageResponseDTO>builder()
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
    public ReadingPassageResponseDTO getPassageById(Long id) {
        ReadingPassage entity = findOrThrow(id);
        return modelMapper.map(entity, ReadingPassageResponseDTO.class);
    }

    // ─── Write operations ─────────────────────────────────────────────────────

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE,   allEntries = true),
            @CacheEvict(value = CACHE_DETAIL, allEntries = true),
            @CacheEvict(value = CACHE_TOPICS, allEntries = true),
            @CacheEvict(value = CACHE_TRASH,  allEntries = true)
    })
    public ReadingPassageResponseDTO createPassage(ReadingPassageRequestDTO request) {
        ReadingPassage entity = modelMapper.map(request, ReadingPassage.class);

        // Normalize defaults
        if (entity.getStatus() == null || entity.getStatus().isBlank()) {
            entity.setStatus("published");
        }
        if (entity.getCefrLevel() == null || entity.getCefrLevel().isBlank()) {
            entity.setCefrLevel("B1");
        }
        if (entity.getTopic() == null || entity.getTopic().isBlank()) {
            entity.setTopic("General");
        }
        if (entity.getEstimatedMin() == null) {
            entity.setEstimatedMin((short) 5);
        }
        if (entity.getXpReward() == null) {
            entity.setXpReward(30);
        }

        // Auto-calculate word count
        if (request.getPassageText() != null && !request.getPassageText().isBlank()) {
            int wc = request.getPassageText().trim().split("\\s+").length;
            entity.setWordCount(wc);
            if (entity.getEstimatedMin() == null || entity.getEstimatedMin() <= 0) {
                entity.setEstimatedMin((short) Math.max(1, Math.round(wc / 200f)));
            }
        } else {
            entity.setWordCount(0);
        }

        // Auto-calculate question count
        if (entity.getQuestions() != null) {
            entity.setQuestionCount(entity.getQuestions().size());
        } else {
            entity.setQuestionCount(0);
        }

        entity.setDeletedAt(null);
        ReadingPassage saved = repository.save(entity);
        log.info("Tạo bài đọc hiểu mới: id={}, titleEn={}, topic={}, level={}", saved.getId(), saved.getTitleEn(), saved.getTopic(), saved.getCefrLevel());
        return modelMapper.map(saved, ReadingPassageResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE,   allEntries = true),
            @CacheEvict(value = CACHE_DETAIL, allEntries = true),
            @CacheEvict(value = CACHE_TOPICS, allEntries = true),
            @CacheEvict(value = CACHE_TRASH,  allEntries = true)
    })
    public ReadingPassageResponseDTO updatePassage(Long id, ReadingPassageRequestDTO request) {
        ReadingPassage entity = findOrThrow(id);
        modelMapper.map(request, entity);

        // Recalculate word count on update
        if (request.getPassageText() != null && !request.getPassageText().isBlank()) {
            entity.setWordCount(request.getPassageText().trim().split("\\s+").length);
        }

        // Recalculate question count on update
        if (request.getQuestions() != null) {
            entity.setQuestionCount(request.getQuestions().size());
        }

        ReadingPassage saved = repository.save(entity);
        log.info("Cập nhật bài đọc hiểu: id={}, titleEn={}", saved.getId(), saved.getTitleEn());
        return modelMapper.map(saved, ReadingPassageResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE,   allEntries = true),
            @CacheEvict(value = CACHE_DETAIL, allEntries = true),
            @CacheEvict(value = CACHE_TOPICS, allEntries = true),
            @CacheEvict(value = CACHE_TRASH,  allEntries = true)
    })
    public ReadingPassageResponseDTO togglePublish(Long id) {
        ReadingPassage entity = findOrThrow(id);
        String newStatus = "published".equals(entity.getStatus()) ? "draft" : "published";
        entity.setStatus(newStatus);
        ReadingPassage saved = repository.save(entity);
        log.info("Đổi trạng thái bài đọc id={} → {}", id, newStatus);
        return modelMapper.map(saved, ReadingPassageResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE,   allEntries = true),
            @CacheEvict(value = CACHE_DETAIL, allEntries = true),
            @CacheEvict(value = CACHE_TOPICS, allEntries = true),
            @CacheEvict(value = CACHE_TRASH,  allEntries = true)
    })
    public void deletePassage(Long id) {
        ReadingPassage entity = findOrThrow(id);
        entity.setDeletedAt(OffsetDateTime.now());
        repository.save(entity);
        log.info("Đã xóa mềm bài đọc hiểu (đưa vào thùng rác): id={}, titleEn={}", id, entity.getTitleEn());
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE,   allEntries = true),
            @CacheEvict(value = CACHE_DETAIL, allEntries = true),
            @CacheEvict(value = CACHE_TOPICS, allEntries = true),
            @CacheEvict(value = CACHE_TRASH,  allEntries = true)
    })
    public ReadingPassageResponseDTO restorePassage(Long id) {
        ReadingPassage entity = findOrThrow(id);
        entity.setDeletedAt(null);
        ReadingPassage saved = repository.save(entity);
        log.info("Đã khôi phục bài đọc hiểu từ thùng rác: id={}, titleEn={}", id, saved.getTitleEn());
        return modelMapper.map(saved, ReadingPassageResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE,   allEntries = true),
            @CacheEvict(value = CACHE_DETAIL, allEntries = true),
            @CacheEvict(value = CACHE_TOPICS, allEntries = true),
            @CacheEvict(value = CACHE_TRASH,  allEntries = true)
    })
    public void permanentDeletePassage(Long id) {
        ReadingPassage entity = findOrThrow(id);
        repository.delete(entity);
        log.info("Đã xóa vĩnh viễn bài đọc hiểu khỏi CSDL: id={}, titleEn={}", id, entity.getTitleEn());
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE,   allEntries = true),
            @CacheEvict(value = CACHE_DETAIL, allEntries = true),
            @CacheEvict(value = CACHE_TOPICS, allEntries = true),
            @CacheEvict(value = CACHE_TRASH,  allEntries = true)
    })
    public ReadingPassageResponseDTO duplicatePassage(Long id, String authorName, String authorEmail) {
        ReadingPassage original = findOrThrow(id);
        ReadingPassage copy = ReadingPassage.builder()
                .titleVi(original.getTitleVi() + " (Bản sao)")
                .titleEn(original.getTitleEn() + " (Copy)")
                .topic(original.getTopic())
                .cefrLevel(original.getCefrLevel())
                .passageText(original.getPassageText())
                .description(original.getDescription())
                .wordCount(original.getWordCount())
                .estimatedMin(original.getEstimatedMin())
                .xpReward(original.getXpReward())
                .keyVocabulary(original.getKeyVocabulary() != null ? new ArrayList<>(original.getKeyVocabulary()) : null)
                .questions(original.getQuestions() != null ? new ArrayList<>(original.getQuestions()) : null)
                .questionCount(original.getQuestionCount())
                .status("draft")
                .authorName(authorName != null && !authorName.isBlank() ? authorName : original.getAuthorName())
                .authorEmail(authorEmail != null && !authorEmail.isBlank() ? authorEmail : original.getAuthorEmail())
                .deletedAt(null)
                .build();

        ReadingPassage saved = repository.save(copy);
        log.info("Nhân bản bài đọc hiểu: originalId={}, newId={}", id, saved.getId());
        return modelMapper.map(saved, ReadingPassageResponseDTO.class);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_TOPICS)
    public List<String> getTopics() {
        return repository.findDistinctTopics();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_TRASH)
    public long getTrashCount() {
        return repository.countTrash();
    }

    // ─── Private helpers ──────────────────────────────────────────────────────

    private ReadingPassage findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy bài đọc hiểu với id=" + id
                ));
    }

    private Sort resolveSort(String sortBy) {
        if (sortBy == null) return Sort.by(Sort.Direction.DESC, "createdAt");
        return switch (sortBy) {
            case "title_asc"    -> Sort.by(Sort.Direction.ASC,  "titleEn");
            case "title_desc"   -> Sort.by(Sort.Direction.DESC, "titleEn");
            case "created_asc"  -> Sort.by(Sort.Direction.ASC,  "createdAt");
            case "updated_desc" -> Sort.by(Sort.Direction.DESC, "updatedAt");
            case "level_asc"    -> Sort.by(Sort.Direction.ASC,  "cefrLevel");
            default             -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
    }
}
