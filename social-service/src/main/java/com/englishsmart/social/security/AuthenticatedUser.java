package com.englishsmart.social.security;

public record AuthenticatedUser(Long id, String role, String displayName) {
    public boolean isAdmin() {
        if (role == null) return false;
        String normalized = role.trim().toUpperCase();
        return normalized.equals("ADMIN") || normalized.equals("ROLE_ADMIN");
    }
}
