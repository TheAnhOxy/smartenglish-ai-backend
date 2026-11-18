package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.request.ExamFilterDTO;
import com.englishsmart.content.dto.request.ExamRequestDTO;
import com.englishsmart.content.dto.request.PublicExamFilterDTO;
import com.englishsmart.content.dto.response.ExamResponseDTO;
import com.englishsmart.content.dto.response.ExamValidationResponseDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.dto.response.PublicExamDetailResponseDTO;
import com.englishsmart.content.dto.response.PublicExamSectionResponseDTO;
import com.englishsmart.content.dto.response.PublicExamSummaryResponseDTO;
import com.englishsmart.content.entity.Exam;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.englishsmart.content.repository.ExamRepository;
import com.englishsmart.content.service.ExamService;
import com.englishsmart.content.service.exam.ExamQuestionNormalizer;
import com.englishsmart.content.service.exam.ToeicExamValidator;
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
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
    private static final String CACHE_PUBLIC_PAGE       = "public_exam_page";
    private static final String CACHE_PUBLIC_DETAIL     = "public_exam_detail";
    private static final String CACHE_PUBLIC_PLACEMENT  = "public_exam_placement";
    private static final String CACHE_PUBLIC_CATEGORIES = "public_exam_categories";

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

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_PUBLIC_PAGE, key = "{#filter != null ? #filter.search : '', #filter != null ? #filter.category : '', #filter != null ? #filter.cefrLevel : '', #filter != null ? #filter.sortBy : '', #filter != null ? #filter.page : 1, #filter != null ? #filter.size : 20}")
    public PageResponseDTO<PublicExamSummaryResponseDTO> getPublicExams(PublicExamFilterDTO filter) {
        if (filter == null) {
            filter = PublicExamFilterDTO.builder().build();
        }

        int page = Math.max(1, filter.getPage());
        int size = Math.min(50, Math.max(1, filter.getSize()));
        Pageable pageable = PageRequest.of(page - 1, size, resolveSort(filter.getSortBy()));

        String search = normalizeFilter(filter.getSearch());
        String category = normalizeFilter(filter.getCategory());
        String cefrLevel = normalizeFilter(filter.getCefrLevel());

        Page<Exam> pageData = repository.findWithFilters(
                search,
                category,
                cefrLevel,
                "published",
                false,
                pageable
        );

        List<PublicExamSummaryResponseDTO> items = pageData.getContent().stream()
                .map(entity -> modelMapper.map(entity, PublicExamSummaryResponseDTO.class))
                .toList();

        return PageResponseDTO.<PublicExamSummaryResponseDTO>builder()
                .items(items)
                .total(pageData.getTotalElements())
                .page(page)
                .size(size)
                .totalPages(pageData.getTotalPages())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_PUBLIC_DETAIL, key = "#id")
    public PublicExamDetailResponseDTO getPublicExamById(Long id) {
        Exam entity = repository.findByIdAndStatusIgnoreCaseAndDeletedAtIsNull(id, "published")
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài thi đã xuất bản với ID: " + id));

        PublicExamSummaryResponseDTO summary = modelMapper.map(entity, PublicExamSummaryResponseDTO.class);
        return PublicExamDetailResponseDTO.builder()
                .id(summary.getId())
                .title(summary.getTitle())
                .description(summary.getDescription())
                .category(summary.getCategory())
                .cefrLevel(summary.getCefrLevel())
                .durationMinutes(summary.getDurationMinutes())
                .totalQuestions(summary.getTotalQuestions())
                .passingScore(summary.getPassingScore())
                .xpReward(summary.getXpReward())
                .sections(toPublicSections(entity))
                .questions(sanitizePublicQuestions(entity.getQuestions()))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_PUBLIC_PLACEMENT)
    public PublicExamDetailResponseDTO getPublicPlacementExam() {
        Exam entity = repository.findFirstByCategoryIgnoreCaseAndStatusIgnoreCaseAndDeletedAtIsNullOrderByIdDesc("PLACEMENT", "published")
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài thi Placement Test đã xuất bản"));

        PublicExamSummaryResponseDTO summary = modelMapper.map(entity, PublicExamSummaryResponseDTO.class);
        return PublicExamDetailResponseDTO.builder()
                .id(summary.getId())
                .title(summary.getTitle())
                .description(summary.getDescription())
                .category(summary.getCategory())
                .cefrLevel(summary.getCefrLevel())
                .durationMinutes(summary.getDurationMinutes())
                .totalQuestions(summary.getTotalQuestions())
                .passingScore(summary.getPassingScore())
                .xpReward(summary.getXpReward())
                .sections(toPublicSections(entity))
                .questions(sanitizePublicQuestions(entity.getQuestions()))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ExamResponseDTO getInternalPlacementExam() {
        Exam entity = repository.findFirstByCategoryIgnoreCaseAndStatusIgnoreCaseAndDeletedAtIsNullOrderByIdDesc("PLACEMENT", "published")
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài thi Placement Test đã xuất bản"));
        return modelMapper.map(entity, ExamResponseDTO.class);
    }

    @Override
    @Transactional(readOnly = true)
    public ExamResponseDTO getInternalExamById(Long id) {
        return getExamById(id);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_PUBLIC_CATEGORIES)
    public List<String> getPublicCategories() {
        return repository.findDistinctPublishedCategories();
    }

    private List<Map<String, Object>> sanitizePublicQuestions(List<Map<String, Object>> questions) {
        if (questions == null || questions.isEmpty()) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> sanitized = new ArrayList<>(questions.size());
        for (Map<String, Object> question : questions) {
            Map<String, Object> cleanQuestion = new LinkedHashMap<>(question);
            cleanQuestion.remove("correctAnswer");
            cleanQuestion.remove("explanation");
            cleanQuestion.remove("explanationVi");
            sanitized.add(cleanQuestion);
        }
        return sanitized;
    }

    @Override
    @Transactional(readOnly = true)
    public ExamValidationResponseDTO validateExam(ExamRequestDTO request, Long excludeId) {
        List<Map<String, Object>> questions = ExamQuestionNormalizer.normalize(request.getQuestions(), request.getCategory());
        ToeicExamValidator.Report report = ToeicExamValidator.validate(request.getCategory(), questions);
        return ExamValidationResponseDTO.builder()
                .valid(!report.hasErrors())
                .totalQuestions(report.totalQuestions())
                .errors(report.errors())
                .warnings(report.warnings())
                .partCounts(report.partCounts())
                .answerCounts(report.answerCounts())
                .duplicates(findOverlappingExams(questions, excludeId))
                .questions(questions)
                .build();
    }

    /** Đề khác có từ 10 câu trùng nội dung (cùng câu hỏi, lời thoại, đoạn văn và đáp án) trở lên. */
    private List<ExamValidationResponseDTO.DuplicateExam> findOverlappingExams(List<Map<String, Object>> questions, Long excludeId) {
        Set<String> mine = questionSignatures(questions);
        if (mine.size() < 10) return List.of();
        List<ExamValidationResponseDTO.DuplicateExam> out = new ArrayList<>();
        for (Exam other : repository.findByDeletedAtIsNull()) {
            if (other.getId() != null && other.getId().equals(excludeId)) continue;
            Set<String> shared = questionSignatures(ExamQuestionNormalizer.normalize(other.getQuestions(), other.getCategory()));
            shared.retainAll(mine);
            if (shared.size() >= 10) {
                out.add(ExamValidationResponseDTO.DuplicateExam.builder()
                        .id(other.getId())
                        .title(other.getTitle())
                        .status(other.getStatus())
                        .sharedQuestions(shared.size())
                        .build());
            }
        }
        out.sort((a, b) -> Integer.compare(b.getSharedQuestions(), a.getSharedQuestions()));
        return out;
    }

    private Set<String> questionSignatures(List<Map<String, Object>> questions) {
        Set<String> out = new HashSet<>();
        if (questions == null) return out;
        for (Map<String, Object> q : questions) {
            StringBuilder sig = new StringBuilder();
            for (String field : List.of("questionText", "audioScript", "passageText")) {
                Object v = q.get(field);
                sig.append(v == null ? "" : String.valueOf(v).strip().toLowerCase(Locale.ROOT)).append('#');
            }
            if (q.get("options") instanceof List<?> options) {
                for (Object o : options) {
                    Object text = o instanceof Map<?, ?> m ? m.get("text") : o;
                    sig.append(text == null ? "" : String.valueOf(text).strip().toLowerCase(Locale.ROOT)).append('|');
                }
            }
            if (sig.toString().replaceAll("[#|]", "").isBlank()) continue;
            out.add(sig.toString());
        }
        return out;
    }

    /** Chuẩn hoá câu hỏi; nếu đề sẽ ở trạng thái xuất bản thì chặn khi còn lỗi. Bản nháp được lưu dù chưa hoàn chỉnh. */
    private List<Map<String, Object>> prepareQuestions(List<Map<String, Object>> raw, String category, String targetStatus) {
        List<Map<String, Object>> questions = ExamQuestionNormalizer.normalize(raw, category);
        if ("published".equalsIgnoreCase(targetStatus)) {
            assertPublishable(category, questions);
        }
        return questions;
    }

    private void assertPublishable(String category, List<Map<String, Object>> questions) {
        ToeicExamValidator.Report report = ToeicExamValidator.validate(category, questions);
        if (report.hasErrors()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Đề chưa thể xuất bản (" + report.errors().size() + " lỗi): " + report.summary(5));
        }
    }

    // ─── Write Operations ─────────────────────────────────────────────────────

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE,       allEntries = true),
            @CacheEvict(value = CACHE_DETAIL,     allEntries = true),
            @CacheEvict(value = CACHE_CATEGORIES, allEntries = true),
            @CacheEvict(value = CACHE_TRASH,      allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_PAGE,       allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_DETAIL,     allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_PLACEMENT,  allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_CATEGORIES, allEntries = true)
    })
    public ExamResponseDTO createExam(ExamRequestDTO request) {
        Exam entity = modelMapper.map(request, Exam.class);
        if (request.getSections() != null) {
            entity.setSections(request.getSections());
        }
        // Đề mới mặc định là bản nháp: quản trị viên xem lại rồi mới xuất bản
        entity.setStatus(request.getStatus() == null || request.getStatus().isBlank() ? "draft" : request.getStatus());
        entity.setQuestions(prepareQuestions(request.getQuestions(), request.getCategory(), entity.getStatus()));

        // Số câu lấy theo dữ liệu thật để không lệch với con số nhập tay
        int actualCount = entity.getQuestions().size();
        if (actualCount > 0 || entity.getTotalQuestions() == null || entity.getTotalQuestions() <= 0) {
            entity.setTotalQuestions(actualCount);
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
            @CacheEvict(value = CACHE_TRASH,      allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_PAGE,       allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_DETAIL,     allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_PLACEMENT,  allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_CATEGORIES, allEntries = true)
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
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            entity.setStatus(request.getStatus());
        }
        entity.setQuestions(prepareQuestions(request.getQuestions(), request.getCategory(), entity.getStatus()));

        int calculatedTotal = entity.getQuestions().size();
        entity.setTotalQuestions(calculatedTotal > 0 ? calculatedTotal
                : (request.getTotalQuestions() != null && request.getTotalQuestions() > 0 ? request.getTotalQuestions() : 0));

        Exam updated = repository.save(entity);
        log.info("Đã cập nhật bài thi: ID={}, Title='{}'", updated.getId(), updated.getTitle());
        return modelMapper.map(updated, ExamResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE,   allEntries = true),
            @CacheEvict(value = CACHE_DETAIL, key = "#id"),
            @CacheEvict(value = CACHE_PUBLIC_PAGE,       allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_DETAIL,     allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_PLACEMENT,  allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_CATEGORIES, allEntries = true)
    })
    public ExamResponseDTO togglePublish(Long id) {
        Exam entity = findOrThrow(id);
        String nextStatus = "published".equalsIgnoreCase(entity.getStatus()) ? "draft" : "published";
        if ("published".equals(nextStatus)) {
            assertPublishable(entity.getCategory(), ExamQuestionNormalizer.normalize(entity.getQuestions(), entity.getCategory()));
        }
        entity.setStatus(nextStatus);
        Exam saved = repository.save(entity);
        log.info("Đã đổi trạng thái bài thi ID={} sang '{}'", id, nextStatus);
        return modelMapper.map(saved, ExamResponseDTO.class);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_PAGE,       allEntries = true),
            @CacheEvict(value = CACHE_CATEGORIES, allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_PAGE,       allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_DETAIL,     allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_PLACEMENT,  allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_CATEGORIES, allEntries = true)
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
            @CacheEvict(value = CACHE_TRASH,      allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_PAGE,       allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_DETAIL,     allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_PLACEMENT,  allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_CATEGORIES, allEntries = true)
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
            @CacheEvict(value = CACHE_TRASH,      allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_PAGE,       allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_DETAIL,     allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_PLACEMENT,  allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_CATEGORIES, allEntries = true)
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
            @CacheEvict(value = CACHE_TRASH,      allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_PAGE,       allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_DETAIL,     allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_PLACEMENT,  allEntries = true),
            @CacheEvict(value = CACHE_PUBLIC_CATEGORIES, allEntries = true)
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

    private String normalizeFilter(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private List<PublicExamSectionResponseDTO> toPublicSections(Exam exam) {
        List<Map<String, Object>> rawSections = exam.getSections();
        if (rawSections == null || rawSections.isEmpty()) {
            return List.of();
        }

        Map<Integer, Integer> questionCountsByPart = new HashMap<>();
        if (exam.getQuestions() != null) {
            for (Map<String, Object> question : exam.getQuestions()) {
                Integer partNumber = asInteger(firstNonNull(question.get("partNumber"), question.get("part")));
                if (partNumber != null) {
                    questionCountsByPart.merge(partNumber, 1, Integer::sum);
                }
            }
        }

        List<PublicExamSectionResponseDTO> result = new ArrayList<>();
        for (int index = 0; index < rawSections.size(); index++) {
            Map<String, Object> section = rawSections.get(index);
            Integer partNumber = asInteger(firstNonNull(section.get("partNumber"), section.get("part")));
            int nestedQuestionCount = countNestedQuestions(section);
            int questionCount = nestedQuestionCount > 0
                    ? nestedQuestionCount
                    : asInteger(section.get("questionCount"), questionCountsByPart.getOrDefault(partNumber, 0));

            if (questionCount == 0 && rawSections.size() == 1 && exam.getTotalQuestions() != null) {
                questionCount = exam.getTotalQuestions();
            }

            result.add(PublicExamSectionResponseDTO.builder()
                    .id(asLong(section.get("id")))
                    .sectionName(asString(section.get("sectionName")))
                    .partNumber(partNumber != null ? partNumber : index + 1)
                    .title(asString(section.get("title")))
                    .instructions(asString(section.get("instructions")))
                    .questionCount(questionCount)
                    .build());
        }
        return result;
    }

    private int countNestedQuestions(Map<String, Object> section) {
        int count = listSize(section.get("questions"));
        Object groupsValue = section.get("groups");
        if (groupsValue instanceof List<?> groups) {
            for (Object groupValue : groups) {
                if (groupValue instanceof Map<?, ?> group) {
                    count += listSize(group.get("questions"));
                }
            }
        }
        return count;
    }

    private int listSize(Object value) {
        return value instanceof List<?> list ? list.size() : 0;
    }

    private Object firstNonNull(Object first, Object second) {
        return first != null ? first : second;
    }

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Long asLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return value == null ? null : Long.valueOf(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private Integer asInteger(Object value) {
        return asInteger(value, null);
    }

    private Integer asInteger(Object value, Integer fallback) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return value == null ? fallback : Integer.valueOf(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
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

