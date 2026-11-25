package com.englishsmart.teacher.enums;

public enum ClassStatus {
    ACTIVE, ARCHIVED, SCHEDULED,
    /** Giáo viên vừa tạo, chờ quản trị viên duyệt. */
    PENDING_APPROVAL,
    /** Quản trị viên từ chối, giáo viên sửa lại để gửi duyệt lần nữa. */
    REJECTED
}
