package com.smartenglish.auth.controller;

import com.smartenglish.auth.dto.request.TeacherApprovalRequestDTO;
import com.smartenglish.auth.dto.response.ApiResponse;
import com.smartenglish.auth.dto.response.PageResponseDTO;
import com.smartenglish.auth.dto.response.TeacherRegistrationResponseDTO;
import com.smartenglish.auth.service.AdminTeacherService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/admin/teacher-registrations")
@RequiredArgsConstructor
@Tag(name = "Admin Teacher Registration Management", description = "APIs phê duyệt và quản lý hồ sơ đăng ký giáo viên")
public class AdminTeacherRegistrationController {

    private final AdminTeacherService adminTeacherService;

    @Operation(summary = "Lấy danh sách hồ sơ đăng ký giáo viên (lọc theo status: pending, approved, rejected)")
    @GetMapping
    public ResponseEntity<ApiResponse> getRegistrations(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        PageResponseDTO<TeacherRegistrationResponseDTO> result = adminTeacherService.getRegistrations(status, page, size);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách hồ sơ đăng ký giáo viên thành công")
                .data(result)
                .build());
    }

    @Operation(summary = "Đếm số lượng hồ sơ giáo viên đang chờ duyệt (pending)")
    @GetMapping("/count-pending")
    public ResponseEntity<ApiResponse> countPendingRegistrations() {
        long count = adminTeacherService.countPendingRegistrations();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy số lượng hồ sơ chờ duyệt thành công")
                .data(Map.of("pendingCount", count))
                .build());
    }

    @Operation(summary = "Phê duyệt hồ sơ giáo viên và cấp quyền Teacher Pro")
    @PostMapping("/{id}/approve")
    public ResponseEntity<ApiResponse> approveRegistration(
            @PathVariable Long id,
            @RequestBody(required = false) TeacherApprovalRequestDTO request
    ) {
        String note = request != null ? request.getNote() : null;
        TeacherRegistrationResponseDTO updated = adminTeacherService.approveRegistration(id, note);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Phê duyệt hồ sơ và cấp tài khoản Teacher Pro thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Từ chối hồ sơ đăng ký giáo viên")
    @PostMapping("/{id}/reject")
    public ResponseEntity<ApiResponse> rejectRegistration(
            @PathVariable Long id,
            @RequestBody(required = false) TeacherApprovalRequestDTO request
    ) {
        String note = request != null ? request.getNote() : null;
        TeacherRegistrationResponseDTO updated = adminTeacherService.rejectRegistration(id, note);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã từ chối hồ sơ đăng ký giáo viên")
                .data(updated)
                .build());
    }

    @Operation(summary = "Xóa hồ sơ đăng ký giáo viên (Dành cho hồ sơ rác hoặc đã từ chối)")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteRegistration(@PathVariable Long id) {
        adminTeacherService.deleteRegistration(id);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã xóa hồ sơ đăng ký giáo viên thành công")
                .data(Map.of("deletedId", id))
                .build());
    }
}
