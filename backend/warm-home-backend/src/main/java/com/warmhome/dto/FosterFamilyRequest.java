package com.warmhome.dto;
import java.math.BigDecimal;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
public record FosterFamilyRequest(@NotBlank @Size(max=150) String name, @NotBlank @Size(max=500) String address,
		String description, @NotNull @Positive Integer capacity, @NotNull @DecimalMin("0.0") BigDecimal pricePerDay) { }
