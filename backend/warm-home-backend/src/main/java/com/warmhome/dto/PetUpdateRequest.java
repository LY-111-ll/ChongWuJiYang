package com.warmhome.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public record PetUpdateRequest(
		@NotBlank @Size(max = 100) String name,
		@NotBlank @Size(max = 30) String species,
		@Size(max = 100) String breed,
		@Size(max = 20) String gender,
		@PastOrPresent LocalDate birthDate,
		@DecimalMin("0.0") BigDecimal weightKg,
		String healthNotes) {
}
