package com.englishsmart.notification.security;

public record AuthenticatedUser(Long id, String role, String displayName) {}
