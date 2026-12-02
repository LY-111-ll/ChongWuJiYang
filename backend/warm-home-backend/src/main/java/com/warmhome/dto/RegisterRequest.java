package com.warmhome.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
		@NotBlank @Size(min = 1, max = 50) String username,
		@NotBlank @Size(min = 8, max = 72) String password,
		@Pattern(regexp = "PERSONAL|TEAM") String accountType) {
}
