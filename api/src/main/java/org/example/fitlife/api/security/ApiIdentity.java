package org.example.fitlife.api.security;

public record ApiIdentity(String username, String role, String loginId, String memberId) {}
