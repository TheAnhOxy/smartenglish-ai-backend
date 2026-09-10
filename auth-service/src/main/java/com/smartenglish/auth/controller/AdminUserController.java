package com.smartenglish.auth.controller;

import com.smartenglish.auth.dto.request.UserCreateRequestDTO;
import com.smartenglish.auth.dto.request.UserUpdateRequestDTO;
import com.smartenglish.auth.dto.response.ApiResponse;
import com.smartenglish.auth.dto.response.PageResponseDTO;
import com.smartenglish.auth.dto.response.UserResponseDTO;
import com.smartenglish.auth.service.AdminUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/users")
@RequiredArgsConstructor
@Tag(name = "Admin User Management", description = "APIs quản trị viên quản lý danh sách và tài khoản người dùng")
public class AdminUserController {

    private final AdminUserService adminUserService;

    @Operation(summary = "Lấy danh sách người dùng (tìm kiếm, lọc vai trò, phân trang, sắp xếp)")
    @GetMapping
    public ResponseEntity<ApiResponse> getUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String plan,
            @RequestParam(required = false, defaultValue = "createdAt") String sortBy,
            @RequestParam(required = false, defaultValue = "desc") String sortDir
    ) {
        PageResponseDTO<UserResponseDTO> response = adminUserService.getUsers(
                page, size, search, role, plan, sortBy, sortDir
        );
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách người dùng thành công")
                .data(response)
                .build());
    }

    @Operation(summary = "Xem thông tin chi tiết người dùng theo ID")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse> getUserById(@PathVariable Long id) {
        UserResponseDTO user = adminUserService.getUserById(id);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thông tin người dùng thành công")
                .data(user)
                .build());
    }

    @Operation(summary = "Tạo tài khoản người dùng mới")
    @PostMapping
    public ResponseEntity<ApiResponse> createUser(@Valid @RequestBody UserCreateRequestDTO request) {
        UserResponseDTO created = adminUserService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Tạo tài khoản người dùng thành công")
                .data(created)
                .build());
    }

    @Operation(summary = "Cập nhật thông tin người dùng (PUT)")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> updateUser(
            @PathVariable Long id,
            @RequestBody UserUpdateRequestDTO request
    ) {
        UserResponseDTO updated = adminUserService.updateUser(id, request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật thông tin người dùng thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Cập nhật thông tin người dùng (PATCH)")
    @PatchMapping("/{id}")
    public ResponseEntity<ApiResponse> patchUser(
            @PathVariable Long id,
            @RequestBody UserUpdateRequestDTO request
    ) {
        UserResponseDTO updated = adminUserService.updateUser(id, request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật thông tin người dùng thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Khoá tài khoản người dùng")
    @PostMapping("/{id}/lock")
    public ResponseEntity<ApiResponse> lockUser(@PathVariable Long id) {
        UserResponseDTO updated = adminUserService.toggleLockUser(id, true);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã khoá tài khoản thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Mở khoá tài khoản người dùng")
    @PostMapping("/{id}/unlock")
    public ResponseEntity<ApiResponse> unlockUser(@PathVariable Long id) {
        UserResponseDTO updated = adminUserService.toggleLockUser(id, false);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã mở khoá tài khoản thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Xoá tài khoản người dùng")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteUser(@PathVariable Long id) {
        adminUserService.deleteUser(id);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã xoá tài khoản thành công")
                .build());
    }
}
