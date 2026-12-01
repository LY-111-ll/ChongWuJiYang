package com.warmhome.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record AdoptionListing(Long profileId, Long petId, String reason, String adoptionRequirements,
		String status, LocalDateTime publishedAt, PetCard pet) {
	public record PetCard(Long id, String name, String species, String breed, String gender,
			LocalDate birthDate, BigDecimal weightKg, String healthNotes) { }
}
