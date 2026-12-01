package com.warmhome.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("pet")
public class Pet {

	@TableId(type = IdType.AUTO)
	private Long id;
	private Long ownerUserId;
	private String name;
	private String species;
	private String breed;
	private String gender;
	private LocalDate birthDate;
	private BigDecimal weightKg;
	private String healthNotes;
	private String status;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	public Long getId() { return id; }
	public void setId(Long id) { this.id = id; }
	public Long getOwnerUserId() { return ownerUserId; }
	public void setOwnerUserId(Long ownerUserId) { this.ownerUserId = ownerUserId; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getSpecies() { return species; }
	public void setSpecies(String species) { this.species = species; }
	public String getBreed() { return breed; }
	public void setBreed(String breed) { this.breed = breed; }
	public String getGender() { return gender; }
	public void setGender(String gender) { this.gender = gender; }
	public LocalDate getBirthDate() { return birthDate; }
	public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }
	public BigDecimal getWeightKg() { return weightKg; }
	public void setWeightKg(BigDecimal weightKg) { this.weightKg = weightKg; }
	public String getHealthNotes() { return healthNotes; }
	public void setHealthNotes(String healthNotes) { this.healthNotes = healthNotes; }
	public String getStatus() { return status; }
	public void setStatus(String status) { this.status = status; }
	public LocalDateTime getCreatedAt() { return createdAt; }
	public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
	public LocalDateTime getUpdatedAt() { return updatedAt; }
	public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
