package com.smartenglish.auth.controller;

import com.smartenglish.auth.dto.request.RoleCreateRequestDTO;
import com.smartenglish.auth.dto.request.RoleUpdateRequestDTO;
import com.smartenglish.auth.dto.response.ApiResponse;
import com.smartenglish.auth.dto.response.RoleResponseDTO;
import com.smartenglish.auth.service.AdminRoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/admin/roles", "/auth/roles"})
@RequiredArgsConstructor
@Tag(name = "Admin Role & Permission Management", description = "APIs quản trị viên quản lý vai trò và phân quyền hệ thống")
public class AdminRoleController {

    private final AdminRoleService adminRoleService;

    @Operation(summary = "Lấy danh sách tất cả vai trò người dùng kèm ma trận phân quyền và số lượng user thật")
    @GetMapping
    public ResponseEntity<ApiResponse> getAllRoles() {
        List<RoleResponseDTO> roles = adminRoleService.getAllRoles();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách vai trò phân quyền thành công")
                .data(roles)
                .build());
    }

    @Operation(summary = "Xem thông tin chi tiết một vai trò theo ID")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse> getRoleById(@PathVariable String id) {
        RoleResponseDTO role = adminRoleService.getRoleById(id);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thông tin vai trò thành công")
                .data(role)
                .build());
    }

    @Operation(summary = "Lấy danh sách nhóm quyền chuẩn của hệ thống")
    @GetMapping("/permission-groups")
    public ResponseEntity<ApiResponse> getPermissionGroups() {
        List<Map<String, Object>> groups = adminRoleService.getPermissionGroups();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách nhóm quyền thành công")
                .data(groups)
                .build());
    }

    @Operation(summary = "Tạo một vai trò tùy chỉnh mới")
    @PostMapping
    public ResponseEntity<ApiResponse> createRole(
            @Valid @RequestBody RoleCreateRequestDTO request,
            @RequestHeader(value = "X-User-Id", required = false) Long actorId
    ) {
        RoleResponseDTO created = adminRoleService.createRole(request, actorId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Tạo vai trò mới thành công")
                .data(created)
                .build());
    }

    @Operation(summary = "Cập nhật cấu hình quyền hạn cho vai trò")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> updateRole(
            @PathVariable String id,
            @RequestBody RoleUpdateRequestDTO request,
            @RequestHeader(value = "X-User-Id", required = false) Long actorId
    ) {
        RoleResponseDTO updated = adminRoleService.updateRole(id, request, actorId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật phân quyền thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Xóa vai trò tùy chỉnh")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteRole(
            @PathVariable String id,
            @RequestHeader(value = "X-User-Id", required = false) Long actorId
    ) {
        adminRoleService.deleteRole(id, actorId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Xoá vai trò thành công")
                .build());
    }

    @Operation(summary = "Khôi phục quyền mặc định của hệ thống cho vai trò")
    @PostMapping("/{id}/reset-defaults")
    public ResponseEntity<ApiResponse> resetRoleDefaults(
            @PathVariable String id,
            @RequestHeader(value = "X-User-Id", required = false) Long actorId
    ) {
        RoleResponseDTO reset = adminRoleService.resetRoleDefaults(id, actorId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Khôi phục quyền mặc định thành công")
                .data(reset)
                .build());
    }
}
