package com.warmhome.dto;
import java.time.LocalDate;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
public record FosterOrderRequest(@NotNull @Positive Long petId, @NotNull @Positive Long familyId,
		@NotNull @FutureOrPresent LocalDate startDate, @NotNull LocalDate endDate, String specialRequirements) { }
