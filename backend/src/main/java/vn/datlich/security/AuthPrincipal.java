package vn.datlich.security;

public record AuthPrincipal(Long userId, Long shopId, String email, String role) {}
