package com.englishsmart.teacher.security;

public record AuthenticatedUser(Long id, String role, String displayName) {}
