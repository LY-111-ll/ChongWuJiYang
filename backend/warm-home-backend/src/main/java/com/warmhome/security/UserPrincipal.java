package com.warmhome.security;

public record UserPrincipal(Long userId, String username, String role) {
}
