package com.warmhome.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
public record AdoptionProfileRequest(@NotNull @Positive Long petId, String reason, String adoptionRequirements) { }
