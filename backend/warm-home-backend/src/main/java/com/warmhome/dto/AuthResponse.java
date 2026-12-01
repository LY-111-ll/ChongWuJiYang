package com.warmhome.dto;

public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserView user) {
	public record UserView(Long id, String username, String accountType, String role) { }
}
