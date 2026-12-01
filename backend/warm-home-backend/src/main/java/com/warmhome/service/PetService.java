package com.warmhome.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.warmhome.dto.PetCreateRequest;
import com.warmhome.dto.PetUpdateRequest;
import com.warmhome.entity.Pet;
import com.warmhome.mapper.PetMapper;
import com.warmhome.security.UserPrincipal;

@Service
public class PetService {

	private final PetMapper petMapper;

	public PetService(PetMapper petMapper) {
		this.petMapper = petMapper;
	}

	public List<Pet> list(Long ownerUserId, String status) {
		return petMapper.selectList(Wrappers.<Pet>lambdaQuery()
				.eq(ownerUserId != null, Pet::getOwnerUserId, ownerUserId)
				.eq(status != null && !status.isBlank(), Pet::getStatus, status)
				.orderByDesc(Pet::getId));
	}

	public Pet get(Long id) {
		Pet pet = petMapper.selectById(id);
		if (pet == null) {
			throw new PetNotFoundException(id);
		}
		return pet;
	}

	public Pet getOwned(Long id, UserPrincipal principal) {
		Pet pet = get(id);
		if (!"ADMIN".equals(principal.role()) && !java.util.Objects.equals(pet.getOwnerUserId(), principal.userId())) {
			throw new org.springframework.security.access.AccessDeniedException("You cannot access this pet");
		}
		return pet;
	}

	@Transactional
	public Pet create(PetCreateRequest request, UserPrincipal principal) {
		Pet pet = new Pet();
		pet.setOwnerUserId(principal.userId());
		apply(pet, request.name(), request.species(), request.breed(), request.gender(),
				request.birthDate(), request.weightKg(), request.healthNotes());
		pet.setStatus("ACTIVE");
		petMapper.insert(pet);
		return pet;
	}

	@Transactional
	public Pet update(Long id, PetUpdateRequest request, UserPrincipal principal) {
		Pet pet = getOwned(id, principal);
		apply(pet, request.name(), request.species(), request.breed(), request.gender(),
				request.birthDate(), request.weightKg(), request.healthNotes());
		// Let the database's ON UPDATE clause maintain updated_at.
		pet.setUpdatedAt(null);
		petMapper.updateById(pet);
		return get(id);
	}

	@Transactional
	public void delete(Long id, UserPrincipal principal) {
		getOwned(id, principal);
		petMapper.deleteById(id);
	}

	private void apply(Pet pet, String name, String species, String breed, String gender,
			java.time.LocalDate birthDate, java.math.BigDecimal weightKg, String healthNotes) {
		pet.setName(name.trim());
		pet.setSpecies(species.trim().toUpperCase());
		pet.setBreed(breed);
		pet.setGender(gender);
		pet.setBirthDate(birthDate);
		pet.setWeightKg(weightKg);
		pet.setHealthNotes(healthNotes);
	}
}
