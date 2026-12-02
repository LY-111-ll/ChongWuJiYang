package com.warmhome.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OrgStatusUpdateRequest(@NotBlank @Pattern(regexp = "PENDING|ACTIVE|DISABLED") String status) { }
