package com.warmhome.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;

public record RoleUpdateRequest(@NotBlank @Pattern(regexp = "USER|ADMIN") String role) { }
