package com.englishsmart.learning.security;

/** plan: gói hiệu lực trong JWT (FREE khi gói trả phí đã hết hạn). */
public record AuthenticatedUser(Long id, String role, String displayName, String plan) {
    /** Không rõ gói thì coi như FREE (an toàn: không mở nội dung Premium). */
    public AuthenticatedUser(Long id, String role, String displayName) {
        this(id, role, displayName, "FREE");
    }
}
