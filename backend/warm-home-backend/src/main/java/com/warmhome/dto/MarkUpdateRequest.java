package com.warmhome.dto;

import jakarta.validation.constraints.Size;

public record MarkUpdateRequest(@Size(max = 255) String mark) { }
