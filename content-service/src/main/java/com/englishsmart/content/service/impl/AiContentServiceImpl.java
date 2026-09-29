package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.request.AiContentRequestDTO;
import com.englishsmart.content.dto.request.AiContentUpdateDTO;
import com.englishsmart.content.dto.response.AiContentResponseDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.entity.AiContent;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.englishsmart.content.repository.AiContentRepository;
import com.englishsmart.content.service.AiContentService;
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
            @CacheEvict(value = "aicontent_stats", allEntries = true)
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
            @CacheEvict(value = "aicontent_stats", allEntries = true)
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
        return AiContentResponseDTO.fromEntity(revoked);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "aicontent_page", allEntries = true),
            @CacheEvict(value = "aicontent_detail", allEntries = true),
            @CacheEvict(value = "aicontent_stats", allEntries = true)
    })
    public void softDelete(String id, String currentUser) {
        AiContent entity = aiContentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy học liệu AI với ID: " + id));

        entity.setStatus("DELETED");
        entity.setDeletedBy(currentUser != null ? currentUser : "Admin");
        entity.setDeletedAt(OffsetDateTime.now());

        aiContentRepository.save(entity);
        log.info("Đã xóa mềm học liệu AI vào thùng rác: id={}", id);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "aicontent_page", allEntries = true),
            @CacheEvict(value = "aicontent_detail", allEntries = true),
            @CacheEvict(value = "aicontent_stats", allEntries = true)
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
            @CacheEvict(value = "aicontent_stats", allEntries = true)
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
}
