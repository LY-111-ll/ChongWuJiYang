package com.warmhome.controller;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import com.warmhome.dto.PetCreateRequest;
import com.warmhome.dto.PetUpdateRequest;
import com.warmhome.entity.Pet;
import com.warmhome.security.UserPrincipal;
import com.warmhome.service.PetService;

@RestController
@RequestMapping("/api/pets")
public class PetController {

	private final PetService petService;

	public PetController(PetService petService) {
		this.petService = petService;
	}

	@GetMapping
	public List<Pet> list(@AuthenticationPrincipal UserPrincipal principal,
			@RequestParam(required = false) Long ownerUserId, @RequestParam(required = false) String status) {
		Long effectiveOwner = "ADMIN".equals(principal.role()) ? ownerUserId : principal.userId();
		return petService.list(effectiveOwner, status);
	}

	@GetMapping("/{id}")
	public Pet get(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
		return petService.getOwned(id, principal);
	}

	@PostMapping
	public ResponseEntity<Pet> create(@AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody PetCreateRequest request) {
		Pet created = petService.create(request, principal);
		return ResponseEntity.created(URI.create("/api/pets/" + created.getId())).body(created);
	}

	@PutMapping("/{id}")
	public Pet update(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id, @Valid @RequestBody PetUpdateRequest request) {
		return petService.update(id, request, principal);
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
		petService.delete(id, principal);
		return ResponseEntity.noContent().build();
	}
}
