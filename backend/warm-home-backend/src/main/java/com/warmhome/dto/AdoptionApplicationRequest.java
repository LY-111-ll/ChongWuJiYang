package com.warmhome.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
public record AdoptionApplicationRequest(@NotNull @Positive Long profileId, String message) { }
