package com.englishsmart.payment.security;

public record AuthenticatedUser(Long id, String role, String displayName) {
    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(role);
    }

    public boolean isTeacher() {
        return "TEACHER".equalsIgnoreCase(role) || isAdmin();
    }
}
