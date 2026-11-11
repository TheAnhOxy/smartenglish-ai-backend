package com.englishsmart.content.security.rbac;

/**
 * Phạm vi dữ liệu (Data Scope) cho phân quyền RBAC:
 * - ALL: Toàn bộ dữ liệu hệ thống (Quản trị viên / Admin)
 * - SELF: Chỉ dữ liệu thuộc sở hữu của chính người dùng / giáo viên phụ trách
 * - CLASS: Dữ liệu thuộc về lớp học / nhóm học tập mà người dùng tham gia
 * - PUBLIC: Dữ liệu công khai cho mọi đối tượng (kể cả Khách vãng lai / GUEST)
 * - DEFAULT: Theo phạm vi mặc định quy định trong Ma trận phân quyền của Role
 */
public enum DataScope {
    ALL,
    SELF,
    CLASS,
    PUBLIC,
    DEFAULT
}

