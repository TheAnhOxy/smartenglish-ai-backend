package com.englishsmart.content.security.rbac;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * 4 Vai trò người dùng chuẩn trong hệ thống SmartEnglish (RBAC):
 * - ADMIN: Quản trị viên toàn hệ thống
 * - TEACHER: Giáo viên giảng dạy
 * - STUDENT: Học viên
 * - GUEST: Khách vãng lai / Người dùng chưa đăng nhập
 */
public enum UserRole {
    ADMIN,
    TEACHER,
    STUDENT,
    GUEST;

    @JsonValue
    public String toValue() {
        return this.name().toLowerCase();
    }

    @JsonCreator
    public static UserRole fromValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return GUEST;
        }
        String norm = value.trim().toUpperCase();
        if (norm.startsWith("ROLE_")) {
            norm = norm.substring(5);
        }
        if ("SUPER_ADMIN".equals(norm) || "ADMINISTRATOR".equals(norm)) {
            return ADMIN;
        }
        try {
            return UserRole.valueOf(norm);
        } catch (IllegalArgumentException e) {
            return GUEST;
        }
    }
}

