package com.warmhome.dto;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;
public record ReviewRequest(@NotBlank @Pattern(regexp="APPROVED|REJECTED") String decision) { }
