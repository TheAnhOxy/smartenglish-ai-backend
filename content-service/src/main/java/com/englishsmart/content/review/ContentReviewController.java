package com.englishsmart.content.review;

import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.exception.ForBiddenException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Quản trị viên duyệt / từ chối thay đổi học liệu; giáo viên xem và huỷ yêu cầu của mình. */
@RestController
@RequestMapping("/admin/content-reviews")
@RequiredArgsConstructor
@Tag(name = "Content Review", description = "Duyệt thay đổi học liệu của giáo viên")
public class ContentReviewController {

    private final ContentChangeService service;
    private final ContentOwnershipService ownership;

    @GetMapping("/owned")
    @Operation(summary = "Id học liệu do giáo viên hiện tại tạo, theo loại (admin nhận danh sách rỗng)")
    public ResponseEntity<ApiResponse<Map<String, List<String>>>> owned(
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String role) {
        Long teacherId = requireStaff(userId, role);
        return ResponseEntity.ok(ApiResponse.success(200, "OK", teacherId == null ? Map.of() : ownership.ownedBy(teacherId)));
    }

    @GetMapping
    @Operation(summary = "Danh sách yêu cầu duyệt (giáo viên chỉ thấy yêu cầu của mình)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> list(
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String role,
            @RequestParam(value = "status", defaultValue = "PENDING") String status,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size,
            @RequestParam(value = "withPayload", defaultValue = "false") boolean withPayload) {
        Long requesterOnly = requireStaff(userId, role);
        // withPayload: trang học liệu cần nội dung để hiển thị mục chờ duyệt như mục đã duyệt
        boolean includePayload = withPayload && type != null && !type.isBlank();
        Page<ContentChangeRequest> result = service.list(status, type, requesterOnly, page, size);
        List<Map<String, Object>> items = result.getContent().stream().map(r -> service.toView(r, includePayload)).toList();
        return ResponseEntity.ok(ApiResponse.success(200, "OK", Map.of(
                "items", items,
                "total", result.getTotalElements(),
                "page", result.getNumber(),
                "size", result.getSize(),
                "totalPages", result.getTotalPages())));
    }

    @GetMapping("/pending-count")
    @Operation(summary = "Số yêu cầu đang chờ duyệt theo loại học liệu (giáo viên chỉ đếm yêu cầu của mình)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> pendingCount(
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String role) {
        return ResponseEntity.ok(ApiResponse.success(200, "OK", service.pendingCount(requireStaff(userId, role))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> detail(
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String role,
            @PathVariable("id") Long id) {
        Long requesterOnly = requireStaff(userId, role);
        ContentChangeRequest req = service.get(id);
        if (requesterOnly != null && !requesterOnly.equals(req.getRequestedBy())) {
            throw new ForBiddenException("Bạn không có quyền xem yêu cầu này");
        }
        return ResponseEntity.ok(ApiResponse.success(200, "OK", service.toView(req, true)));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Duyệt và áp dụng thay đổi")
    public ResponseEntity<ApiResponse<Map<String, Object>>> approve(
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String role,
            @PathVariable("id") Long id,
            @RequestBody(required = false) Map<String, String> body) {
        requireAdmin(role);
        ContentChangeRequest req = service.approve(id, parseId(userId), body == null ? null : body.get("note"));
        return ResponseEntity.ok(ApiResponse.success(200, "Đã duyệt và áp dụng thay đổi", service.toView(req, false)));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Từ chối thay đổi (bắt buộc lý do)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> reject(
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String role,
            @PathVariable("id") Long id,
            @RequestBody(required = false) Map<String, String> body) {
        requireAdmin(role);
        ContentChangeRequest req = service.reject(id, parseId(userId), body == null ? null : body.get("reason"));
        return ResponseEntity.ok(ApiResponse.success(200, "Đã từ chối yêu cầu", service.toView(req, false)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Giáo viên sửa nội dung yêu cầu đang chờ của mình")
    public ResponseEntity<ApiResponse<Map<String, Object>>> revise(
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String role,
            @RequestHeader(value = "Content-Type", required = false) String contentType,
            @PathVariable("id") Long id,
            @RequestBody byte[] body) {
        if (requireStaff(userId, role) == null) {
            throw new ForBiddenException("Quản trị viên duyệt hoặc từ chối, không sửa yêu cầu của giáo viên");
        }
        ContentChangeRequest req = service.revise(id, parseId(userId), contentType, body);
        return ResponseEntity.ok(ApiResponse.success(200, "Đã cập nhật nội dung chờ duyệt", service.toView(req, true)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Giáo viên huỷ yêu cầu đang chờ của mình")
    public ResponseEntity<ApiResponse<Map<String, Object>>> cancel(
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String userId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String role,
            @PathVariable("id") Long id) {
        requireStaff(userId, role);
        ContentChangeRequest req = service.cancel(id, parseId(userId));
        return ResponseEntity.ok(ApiResponse.success(200, "Đã huỷ yêu cầu", service.toView(req, false)));
    }

    /** null = quản trị viên (xem tất cả); giá trị = id giáo viên (chỉ xem của mình). */
    private Long requireStaff(String userId, String role) {
        if (ContentGovernanceRules.isAdmin(role)) return null;
        if (ContentGovernanceRules.isTeacher(role)) return parseId(userId);
        throw new ForBiddenException("Chỉ giáo viên hoặc quản trị viên mới truy cập được");
    }

    private void requireAdmin(String role) {
        if (!ContentGovernanceRules.isAdmin(role)) {
            throw new ForBiddenException("Chỉ quản trị viên mới được duyệt thay đổi học liệu");
        }
    }

    private static Long parseId(String userId) {
        try {
            return Long.parseLong(userId);
        } catch (Exception e) {
            throw new ForBiddenException("Không xác định được tài khoản");
        }
    }
}
