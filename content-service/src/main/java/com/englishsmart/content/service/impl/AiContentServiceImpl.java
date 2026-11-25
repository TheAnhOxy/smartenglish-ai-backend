package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.request.AiContentRequestDTO;
import com.englishsmart.content.dto.request.AiContentUpdateDTO;
import com.englishsmart.content.dto.response.AiContentResponseDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.entity.AiContent;
import com.englishsmart.content.entity.Exam;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.englishsmart.content.repository.AiContentRepository;
import com.englishsmart.content.repository.ExamRepository;
import com.englishsmart.content.service.AiContentService;
import java.math.BigDecimal;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiContentServiceImpl implements AiContentService {

    private final AiContentRepository aiContentRepository;
    private final ExamRepository examRepository;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "aicontent_page", key = "{#type, #status, #search, #createdBy, #trash, #pageable.pageNumber, #pageable.pageSize, #pageable.sort.toString()}")
    public PageResponseDTO<AiContentResponseDTO> findAll(
            String type,
            String status,
            String search,
            String createdBy,
            boolean trash,
            Pageable pageable
    ) {
        Page<AiContent> page = aiContentRepository.findWithFilters(
                search,
                type,
                status,
                createdBy,
                trash,
                pageable
        );

        List<AiContentResponseDTO> contentList = page.getContent().stream()
                .map(AiContentResponseDTO::fromEntity)
                .toList();

        return PageResponseDTO.<AiContentResponseDTO>builder()
                .items(contentList)
                .page(page.getNumber() + 1)
                .size(page.getSize())
                .total(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "aicontent_detail", key = "#id")
    public AiContentResponseDTO getById(String id) {
        AiContent entity = aiContentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy học liệu AI với ID: " + id));
        return AiContentResponseDTO.fromEntity(entity);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "aicontent_page", allEntries = true),
            @CacheEvict(value = "aicontent_detail", allEntries = true),
            @CacheEvict(value = "aicontent_stats", allEntries = true)
    })
    public AiContentResponseDTO create(AiContentRequestDTO dto, String currentUser) {
        String finalId = (dto.getId() != null && !dto.getId().isBlank())
                ? dto.getId()
                : "AIC-" + System.currentTimeMillis();

        String author = (dto.getCreatedBy() != null && !dto.getCreatedBy().isBlank())
                ? dto.getCreatedBy()
                : (currentUser != null ? currentUser : "Admin");

        AiContent entity = AiContent.builder()
                .id(finalId)
                .type(dto.getType())
                .title(dto.getTitle())
                .content(dto.getContent())
                .definition(dto.getDefinition() != null ? dto.getDefinition() : dto.getContent())
                .level(dto.getLevel() != null ? dto.getLevel() : "B2")
                .questions(dto.getQuestions())
                .geminiPrompt(dto.getGeminiPrompt())
                .status("PENDING_REVIEW")
                .confidenceScore(dto.getConfidenceScore() != null ? dto.getConfidenceScore() : 95)
                .createdBy(author)
                .build();

        AiContent saved = aiContentRepository.save(entity);
        log.info("Đã tạo học liệu AI mới: id={}, type={}, title='{}', by={}", saved.getId(), saved.getType(), saved.getTitle(), author);
        return AiContentResponseDTO.fromEntity(saved);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "aicontent_page", allEntries = true),
            @CacheEvict(value = "aicontent_detail", allEntries = true),
            @CacheEvict(value = "aicontent_stats", allEntries = true)
    })
    public AiContentResponseDTO update(String id, AiContentUpdateDTO dto) {
        AiContent entity = aiContentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy học liệu AI với ID: " + id));

        if ("APPROVED".equalsIgnoreCase(entity.getStatus())) {
            throw new IllegalArgumentException("Không thể chỉnh sửa học liệu đã được duyệt xuất bản.");
        }
        if (entity.isDeleted()) {
            throw new IllegalArgumentException("Không thể chỉnh sửa học liệu trong thùng rác.");
        }

        if (dto.getTitle() != null && !dto.getTitle().isBlank()) {
            entity.setTitle(dto.getTitle());
        }
        if (dto.getContent() != null) {
            entity.setContent(dto.getContent());
        }
        if (dto.getDefinition() != null) {
            entity.setDefinition(dto.getDefinition());
        }
        if (dto.getLevel() != null && !dto.getLevel().isBlank()) {
            entity.setLevel(dto.getLevel());
        }
        if (dto.getQuestions() != null) {
            entity.setQuestions(dto.getQuestions());
        }

        entity.setStatus("PENDING_REVIEW");
        AiContent updated = aiContentRepository.save(entity);
        log.info("Đã cập nhật học liệu AI: id={}, title='{}'", updated.getId(), updated.getTitle());
        return AiContentResponseDTO.fromEntity(updated);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "aicontent_page", allEntries = true),
            @CacheEvict(value = "aicontent_detail", allEntries = true),
            @CacheEvict(value = "aicontent_stats", allEntries = true),
            // Duyệt, thu hồi, xóa, khôi phục ghi thẳng vào bảng đề thi: xóa luôn cache đề thi để app thấy ngay
            @CacheEvict(value = "exam_page", allEntries = true),
            @CacheEvict(value = "exam_detail", allEntries = true),
            @CacheEvict(value = "exam_categories", allEntries = true),
            @CacheEvict(value = "public_exam_page", allEntries = true),
            @CacheEvict(value = "public_exam_detail", allEntries = true),
            @CacheEvict(value = "public_exam_placement", allEntries = true),
            @CacheEvict(value = "public_exam_categories", allEntries = true)
    })
    public AiContentResponseDTO approve(String id, String currentUser) {
        AiContent entity = aiContentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy học liệu AI với ID: " + id));

        if (entity.isDeleted()) {
            throw new IllegalArgumentException("Không thể duyệt học liệu trong thùng rác.");
        }

        entity.setStatus("APPROVED");
        entity.setApprovedBy(currentUser != null ? currentUser : "Admin");
        entity.setApprovedAt(OffsetDateTime.now());
        entity.setRejectionReason(null);

        AiContent approved = aiContentRepository.save(entity);
        log.info("Đã duyệt học liệu AI: id={}, by={}", approved.getId(), currentUser);

        // Tự động đồng bộ sang bảng Ngân hàng Đề thi & Quiz học viên (content.exams)
        syncAiContentToExam(approved, currentUser);

        return AiContentResponseDTO.fromEntity(approved);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "aicontent_page", allEntries = true),
            @CacheEvict(value = "aicontent_detail", allEntries = true),
            @CacheEvict(value = "aicontent_stats", allEntries = true)
    })
    public AiContentResponseDTO reject(String id, String reason, String currentUser) {
        AiContent entity = aiContentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy học liệu AI với ID: " + id));

        entity.setStatus("REJECTED");
        entity.setApprovedBy(currentUser != null ? currentUser : "Admin");
        entity.setRejectionReason(reason != null && !reason.isBlank() ? reason : "Nội dung chưa đạt tiêu chuẩn chất lượng.");

        AiContent rejected = aiContentRepository.save(entity);
        log.info("Đã từ chối học liệu AI: id={}, reason='{}'", rejected.getId(), reason);
        return AiContentResponseDTO.fromEntity(rejected);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "aicontent_page", allEntries = true),
            @CacheEvict(value = "aicontent_detail", allEntries = true),
            @CacheEvict(value = "aicontent_stats", allEntries = true),
            // Duyệt, thu hồi, xóa, khôi phục ghi thẳng vào bảng đề thi: xóa luôn cache đề thi để app thấy ngay
            @CacheEvict(value = "exam_page", allEntries = true),
            @CacheEvict(value = "exam_detail", allEntries = true),
            @CacheEvict(value = "exam_categories", allEntries = true),
            @CacheEvict(value = "public_exam_page", allEntries = true),
            @CacheEvict(value = "public_exam_detail", allEntries = true),
            @CacheEvict(value = "public_exam_placement", allEntries = true),
            @CacheEvict(value = "public_exam_categories", allEntries = true)
    })
    public AiContentResponseDTO revoke(String id, String currentUser) {
        AiContent entity = aiContentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy học liệu AI với ID: " + id));

        entity.setStatus("PENDING_REVIEW");
        entity.setApprovedBy(null);
        entity.setApprovedAt(null);
        entity.setRejectionReason("Thu hồi để kiểm tra lại");

        AiContent revoked = aiContentRepository.save(entity);
        log.info("Đã thu hồi học liệu AI: id={}", revoked.getId());

        // Thu hồi trạng thái published của đề thi liên quan trong Ngân hàng đề thi
        try {
            examRepository.findFirstByTitleAndDeletedAtIsNull(entity.getTitle())
                    .ifPresent(ex -> {
                        ex.setStatus("draft");
                        examRepository.save(ex);
                        log.info("↩ Đã chuyển Exam '{}' về draft do thu hồi AI Content", ex.getTitle());
                    });
        } catch (Exception e) {
            log.warn("Lỗi khi thu hồi Exam: {}", e.getMessage());
        }

        return AiContentResponseDTO.fromEntity(revoked);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "aicontent_page", allEntries = true),
            @CacheEvict(value = "aicontent_detail", allEntries = true),
            @CacheEvict(value = "aicontent_stats", allEntries = true),
            // Duyệt, thu hồi, xóa, khôi phục ghi thẳng vào bảng đề thi: xóa luôn cache đề thi để app thấy ngay
            @CacheEvict(value = "exam_page", allEntries = true),
            @CacheEvict(value = "exam_detail", allEntries = true),
            @CacheEvict(value = "exam_categories", allEntries = true),
            @CacheEvict(value = "public_exam_page", allEntries = true),
            @CacheEvict(value = "public_exam_detail", allEntries = true),
            @CacheEvict(value = "public_exam_placement", allEntries = true),
            @CacheEvict(value = "public_exam_categories", allEntries = true)
    })
    public void softDelete(String id, String currentUser) {
        AiContent entity = aiContentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy học liệu AI với ID: " + id));

        entity.setStatus("DELETED");
        entity.setDeletedBy(currentUser != null ? currentUser : "Admin");
        entity.setDeletedAt(OffsetDateTime.now());

        aiContentRepository.save(entity);
        log.info("Đã xóa mềm học liệu AI vào thùng rác: id={}", id);

        try {
            examRepository.findFirstByTitleAndDeletedAtIsNull(entity.getTitle())
                    .ifPresent(ex -> {
                        ex.setDeletedAt(OffsetDateTime.now());
                        examRepository.save(ex);
                        log.info("🗑️ Đã xóa mềm Exam '{}' theo AI Content", ex.getTitle());
                    });
        } catch (Exception e) {
            log.warn("Lỗi khi xóa mềm Exam: {}", e.getMessage());
        }
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "aicontent_page", allEntries = true),
            @CacheEvict(value = "aicontent_detail", allEntries = true),
            @CacheEvict(value = "aicontent_stats", allEntries = true),
            // Duyệt, thu hồi, xóa, khôi phục ghi thẳng vào bảng đề thi: xóa luôn cache đề thi để app thấy ngay
            @CacheEvict(value = "exam_page", allEntries = true),
            @CacheEvict(value = "exam_detail", allEntries = true),
            @CacheEvict(value = "exam_categories", allEntries = true),
            @CacheEvict(value = "public_exam_page", allEntries = true),
            @CacheEvict(value = "public_exam_detail", allEntries = true),
            @CacheEvict(value = "public_exam_placement", allEntries = true),
            @CacheEvict(value = "public_exam_categories", allEntries = true)
    })
    public AiContentResponseDTO restore(String id) {
        AiContent entity = aiContentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy học liệu AI với ID: " + id));

        entity.setStatus("PENDING_REVIEW");
        entity.setDeletedBy(null);
        entity.setDeletedAt(null);

        AiContent restored = aiContentRepository.save(entity);
        log.info("Đã khôi phục học liệu AI từ thùng rác: id={}", restored.getId());
        return AiContentResponseDTO.fromEntity(restored);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "aicontent_page", allEntries = true),
            @CacheEvict(value = "aicontent_detail", allEntries = true),
            @CacheEvict(value = "aicontent_stats", allEntries = true),
            // Duyệt, thu hồi, xóa, khôi phục ghi thẳng vào bảng đề thi: xóa luôn cache đề thi để app thấy ngay
            @CacheEvict(value = "exam_page", allEntries = true),
            @CacheEvict(value = "exam_detail", allEntries = true),
            @CacheEvict(value = "exam_categories", allEntries = true),
            @CacheEvict(value = "public_exam_page", allEntries = true),
            @CacheEvict(value = "public_exam_detail", allEntries = true),
            @CacheEvict(value = "public_exam_placement", allEntries = true),
            @CacheEvict(value = "public_exam_categories", allEntries = true)
    })
    public void bulkApprove(List<String> ids, String currentUser) {
        if (ids == null || ids.isEmpty()) return;

        List<AiContent> list = aiContentRepository.findAllById(ids);
        OffsetDateTime now = OffsetDateTime.now();
        String approver = currentUser != null ? currentUser : "Admin";

        for (AiContent item : list) {
            if (!item.isDeleted() && !"APPROVED".equalsIgnoreCase(item.getStatus())) {
                item.setStatus("APPROVED");
                item.setApprovedBy(approver);
                item.setApprovedAt(now);
                item.setRejectionReason(null);
            }
        }

        aiContentRepository.saveAll(list);
        log.info("Đã duyệt hàng loạt {} học liệu AI", list.size());
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "aicontent_stats")
    public Map<String, Long> getStatistics() {
        Map<String, Long> stats = new HashMap<>();
        stats.put("total", aiContentRepository.count());
        stats.put("trash", aiContentRepository.countTrash());
        stats.put("pending", aiContentRepository.countPending());
        stats.put("approved", aiContentRepository.countApproved());
        return stats;
    }

    private void syncAiContentToExam(AiContent aiContent, String currentUser) {
        if (aiContent == null) return;
        List<Map<String, Object>> questions = aiContent.getQuestions();
        if (questions == null || questions.isEmpty()) {
            return;
        }

        try {
            String title = aiContent.getTitle();
            String rawType = aiContent.getType() != null ? aiContent.getType().toLowerCase() : "";

            // Map danh mục đề thi chuẩn theo đúng các chủ đề học tập của học viên
            String category = "GENERAL";
            if (rawType.contains("grammar")) {
                category = "GRAMMAR";
            } else if (rawType.contains("vocab")) {
                category = "VOCABULARY";
            } else if (rawType.contains("toeic") || rawType.contains("cloze")) {
                category = "TOEIC_MINI";
            } else if (rawType.contains("placement")) {
                category = "PLACEMENT";
            } else if ("reading".equals(rawType)) {
                category = "READING";
            }

            int partNumber = 5;
            if (rawType.contains("part_6")) partNumber = 6;
            else if (rawType.contains("part_7") || "reading".equals(rawType)) partNumber = 7;

            String passage = (aiContent.getContent() != null && !aiContent.getContent().isBlank())
                    ? aiContent.getContent()
                    : aiContent.getDefinition();

            List<Map<String, Object>> examQuestions = new ArrayList<>();
            for (int i = 0; i < questions.size(); i++) {
                Map<String, Object> q = questions.get(i);
                Map<String, Object> eq = new HashMap<>();
                eq.put("id", i + 1);
                eq.put("part", partNumber);
                eq.put("questionNumber", i + 1);
                eq.put("questionText", q.getOrDefault("questionText", q.getOrDefault("question", "Câu hỏi " + (i + 1))));
                if (partNumber == 6 || partNumber == 7 || "reading".equals(rawType)) {
                    eq.put("passageText", passage);
                }
                eq.put("options", q.getOrDefault("options", List.of("A", "B", "C", "D")));
                eq.put("correctAnswer", q.getOrDefault("correctAnswer", "A"));
                eq.put("explanation", q.getOrDefault("explanationVi", q.getOrDefault("explanation", "")));
                eq.put("point", 10);
                examQuestions.add(eq);
            }

            // Tìm exam đã tồn tại theo tiêu đề hoặc tạo mới
            Exam exam = examRepository.findFirstByTitleAndDeletedAtIsNull(title)
                    .orElse(new Exam());

            exam.setTitle(title);
            exam.setDescription((passage != null && passage.length() > 250) ? passage.substring(0, 247) + "..." : passage);
            exam.setCategory(category);
            exam.setCefrLevel(aiContent.getLevel() != null ? aiContent.getLevel() : "B2");
            exam.setDurationMinutes(Math.max(10, questions.size() * 2));
            exam.setTotalQuestions(questions.size());
            exam.setPassingScore(BigDecimal.valueOf(Math.round(questions.size() * 10 * 0.7))); // 70% đạt
            exam.setXpReward(Math.min(100, Math.max(30, questions.size() * 10)));
            exam.setQuestions(examQuestions);
            exam.setStatus("published");
            exam.setAuthorName((aiContent.getApprovedBy() != null && !aiContent.getApprovedBy().isBlank())
                    ? aiContent.getApprovedBy()
                    : (aiContent.getCreatedBy() != null ? aiContent.getCreatedBy() : "Admin"));
            exam.setAuthorEmail("ai.tutor@smartenglish.edu.vn");

            Exam saved = examRepository.save(exam);
            log.info("✅ [AiContent Sync] Đã đồng bộ bài kiểm tra AI sang Ngân hàng đề thi (Exam ID: {}, Category: {}, Title: '{}')",
                    saved.getId(), saved.getCategory(), saved.getTitle());
        } catch (Exception e) {
            log.error("⚠️ [AiContent Sync] Lỗi khi đồng bộ sang Exam: {}", e.getMessage(), e);
        }
    }
}
