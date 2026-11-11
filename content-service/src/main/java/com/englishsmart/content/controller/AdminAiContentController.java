package com.englishsmart.content.controller;

import com.englishsmart.content.dto.request.AiContentRequestDTO;
import com.englishsmart.content.dto.request.AiContentUpdateDTO;
import com.englishsmart.content.dto.response.AiContentResponseDTO;
import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.service.AiContentService;
import com.englishsmart.content.security.AiChatIdentity;
import com.englishsmart.content.security.AiChatIdentityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/ai/contents")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Admin AI Content Controller", description = "Quản lý kho học liệu do AI sinh ra (AI Content Studio)")
public class AdminAiContentController {

    private final AiContentService aiContentService;
    private final AiChatIdentityService identityService;

    @GetMapping
    @Operation(summary = "Lấy danh sách học liệu AI có phân trang, bộ lọc và tìm kiếm")
    public ResponseEntity<ApiResponse<PageResponseDTO<AiContentResponseDTO>>> getAiContents(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String gatewayUserId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String gatewayUserRole,
            @RequestParam(value = "page", required = false, defaultValue = "1") int page,
            @RequestParam(value = "size", required = false, defaultValue = "10") int size,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "createdBy", required = false) String createdBy,
            @RequestParam(value = "trash", required = false, defaultValue = "false") boolean trash
    ) {
        identityService.requireAdminOrTeacher(authorization, gatewayUserId, gatewayUserRole);
        int pageIndex = Math.max(0, page - 1);
        Pageable pageable = PageRequest.of(pageIndex, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        PageResponseDTO<AiContentResponseDTO> result = aiContentService.findAll(
                type, status, search, createdBy, trash, pageable
        );

        return ResponseEntity.ok(ApiResponse.<PageResponseDTO<AiContentResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách học liệu AI thành công")
                .data(result)
                .build());
    }

    @GetMapping("/statistics")
    @Operation(summary = "Lấy số liệu thống kê (tổng số, chờ duyệt, đã duyệt, thùng rác)")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getStatistics(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String gatewayUserId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String gatewayUserRole
    ) {
        identityService.requireAdminOrTeacher(authorization, gatewayUserId, gatewayUserRole);
        Map<String, Long> stats = aiContentService.getStatistics();
        return ResponseEntity.ok(ApiResponse.<Map<String, Long>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thống kê học liệu AI thành công")
                .data(stats)
                .build());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết một bài học liệu AI theo ID")
    public ResponseEntity<ApiResponse<AiContentResponseDTO>> getById(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String gatewayUserId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String gatewayUserRole,
            @PathVariable("id") String id
    ) {
        identityService.requireAdminOrTeacher(authorization, gatewayUserId, gatewayUserRole);
        AiContentResponseDTO dto = aiContentService.getById(id);
        return ResponseEntity.ok(ApiResponse.<AiContentResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết học liệu AI thành công")
                .data(dto)
                .build());
    }

    @PostMapping
    @Operation(summary = "Lưu bài học liệu mới sinh từ AI vào cơ sở dữ liệu")
    public ResponseEntity<ApiResponse<AiContentResponseDTO>> create(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String gatewayUserId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String gatewayUserRole,
            @Valid @RequestBody AiContentRequestDTO request,
            @RequestParam(value = "currentUser", required = false, defaultValue = "Admin") String currentUser
    ) {
        AiChatIdentity actor = identityService.requireAdminOrTeacher(authorization, gatewayUserId, gatewayUserRole);
        log.info("📝 Lưu học liệu AI mới: title='{}', type='{}', createdBy='{}'",
                request.getTitle(), request.getType(), request.getCreatedBy());
        AiContentResponseDTO created = aiContentService.create(request, String.valueOf(actor.userId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<AiContentResponseDTO>builder()
                .status(HttpStatus.CREATED.value())
                .message("Lưu học liệu AI thành công")
                .data(created)
                .build());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật chỉnh sửa học liệu AI")
    public ResponseEntity<ApiResponse<AiContentResponseDTO>> update(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String gatewayUserId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String gatewayUserRole,
            @PathVariable("id") String id,
            @Valid @RequestBody AiContentUpdateDTO request
    ) {
        identityService.requireAdminOrTeacher(authorization, gatewayUserId, gatewayUserRole);
        AiContentResponseDTO updated = aiContentService.update(id, request);
        return ResponseEntity.ok(ApiResponse.<AiContentResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật học liệu AI thành công")
                .data(updated)
                .build());
    }

    @PutMapping("/{id}/approve")
    @Operation(summary = "Duyệt học liệu AI để sẵn sàng đưa vào chương trình học")
    public ResponseEntity<ApiResponse<AiContentResponseDTO>> approve(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String gatewayUserId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String gatewayUserRole,
            @PathVariable("id") String id,
            @RequestParam(value = "reviewer", required = false, defaultValue = "Admin") String reviewer
    ) {
        AiChatIdentity actor = identityService.requireAdminOrTeacher(authorization, gatewayUserId, gatewayUserRole);
        AiContentResponseDTO dto = aiContentService.approve(id, String.valueOf(actor.userId()));
        return ResponseEntity.ok(ApiResponse.<AiContentResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Đã duyệt học liệu AI thành công")
                .data(dto)
                .build());
    }

    @PutMapping("/{id}/reject")
    @Operation(summary = "Từ chối học liệu AI")
    public ResponseEntity<ApiResponse<AiContentResponseDTO>> reject(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String gatewayUserId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String gatewayUserRole,
            @PathVariable("id") String id,
            @RequestParam(value = "reason", required = false) String reason,
            @RequestParam(value = "reviewer", required = false, defaultValue = "Admin") String reviewer
    ) {
        AiChatIdentity actor = identityService.requireAdminOrTeacher(authorization, gatewayUserId, gatewayUserRole);
        AiContentResponseDTO dto = aiContentService.reject(id, reason, String.valueOf(actor.userId()));
        return ResponseEntity.ok(ApiResponse.<AiContentResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Đã từ chối học liệu AI")
                .data(dto)
                .build());
    }

    @PutMapping("/{id}/revoke")
    @Operation(summary = "Hủy duyệt / chuyển trạng thái học liệu AI về chờ duyệt")
    public ResponseEntity<ApiResponse<AiContentResponseDTO>> revoke(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String gatewayUserId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String gatewayUserRole,
            @PathVariable("id") String id,
            @RequestParam(value = "reviewer", required = false, defaultValue = "Admin") String reviewer
    ) {
        AiChatIdentity actor = identityService.requireAdminOrTeacher(authorization, gatewayUserId, gatewayUserRole);
        AiContentResponseDTO dto = aiContentService.revoke(id, String.valueOf(actor.userId()));
        return ResponseEntity.ok(ApiResponse.<AiContentResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Đã chuyển học liệu về trạng thái chờ duyệt")
                .data(dto)
                .build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Chuyển học liệu AI vào thùng rác (soft delete)")
    public ResponseEntity<ApiResponse<Void>> softDelete(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String gatewayUserId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String gatewayUserRole,
            @PathVariable("id") String id,
            @RequestParam(value = "currentUser", required = false, defaultValue = "Admin") String currentUser
    ) {
        AiChatIdentity actor = identityService.requireAdminOrTeacher(authorization, gatewayUserId, gatewayUserRole);
        aiContentService.softDelete(id, String.valueOf(actor.userId()));
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Đã chuyển học liệu vào thùng rác")
                .build());
    }

    @PutMapping("/{id}/restore")
    @Operation(summary = "Khôi phục học liệu AI từ thùng rác")
    public ResponseEntity<ApiResponse<AiContentResponseDTO>> restore(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String gatewayUserId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String gatewayUserRole,
            @PathVariable("id") String id) {
        identityService.requireAdminOrTeacher(authorization, gatewayUserId, gatewayUserRole);
        AiContentResponseDTO restored = aiContentService.restore(id);
        return ResponseEntity.ok(ApiResponse.<AiContentResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Đã khôi phục học liệu thành công")
                .data(restored)
                .build());
    }

    @PostMapping("/bulk-approve")
    @Operation(summary = "Duyệt hàng loạt học liệu AI")
    public ResponseEntity<ApiResponse<Map<String, Object>>> bulkApprove(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String gatewayUserId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String gatewayUserRole,
            @RequestBody Map<String, Object> request
    ) {
        AiChatIdentity actor = identityService.requireAdminOrTeacher(authorization, gatewayUserId, gatewayUserRole);
        @SuppressWarnings("unchecked")
        List<String> ids = (List<String>) request.get("ids");
        if (ids == null || ids.isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResponse.<Map<String, Object>>builder()
                    .status(HttpStatus.BAD_REQUEST.value())
                    .message("Danh sách ID không được để trống")
                    .build());
        }

        aiContentService.bulkApprove(ids, String.valueOf(actor.userId()));
        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .status(HttpStatus.OK.value())
                .message("Đã duyệt " + ids.size() + " bài học liệu")
                .data(Map.of("approvedCount", ids.size()))
                .build());
    }
}
