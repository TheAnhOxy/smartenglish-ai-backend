package com.englishsmart.content.security;

public record AiChatIdentity(Long userId, String role, String plan) {
    public boolean isAdmin() {
        return "admin".equalsIgnoreCase(role) || "role_admin".equalsIgnoreCase(role);
    }
}
