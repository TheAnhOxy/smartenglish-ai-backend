package com.englishsmart.content.controller;

import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.security.rbac.RolePermissionMatrix;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin/permissions")
@RequiredArgsConstructor
@Tag(name = "RBAC Security Matrix Controller", description = "API cung cấp Ma trận Phân quyền & Data Scope cho 4 vai trò hệ thống")
public class RbacSecurityMatrixController {

    @GetMapping("/matrix")
    @Operation(summary = "Lấy toàn bộ ma trận phân quyền hệ thống cho 4 vai trò (Guest, Student, Teacher, Admin)")
    public ResponseEntity<ApiResponse<List<RolePermissionMatrix.PermissionRule>>> getSecurityMatrix() {
        List<RolePermissionMatrix.PermissionRule> matrix = RolePermissionMatrix.getMatrix();
        return ResponseEntity.ok(ApiResponse.<List<RolePermissionMatrix.PermissionRule>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy ma trận phân quyền RBAC & Data Scope thành công")
                .data(matrix)
                .build());
    }
}

