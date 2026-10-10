package com.englishsmart.learning.security;

public record AuthenticatedUser(Long id, String role, String displayName) {}
