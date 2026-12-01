package com.warmhome.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;

public record UserStatusUpdateRequest(@NotBlank @Pattern(regexp = "ACTIVE|SUSPENDED") String status) { }
