package com.englishsmart.content.security.rbac;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Thông tin định danh của người dùng trong ngữ cảnh bảo mật hiện tại.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecurityUser implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long userId;
    private UserRole role;
    private String email;
    private DataScope dataScope;

    public boolean isGuest() {
        return role == null || role == UserRole.GUEST;
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }

    public boolean isTeacher() {
        return role == UserRole.TEACHER;
    }

    public boolean isStudent() {
        return role == UserRole.STUDENT;
    }
}

