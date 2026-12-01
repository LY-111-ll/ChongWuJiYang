package com.warmhome.service;

public class PetNotFoundException extends RuntimeException {

	public PetNotFoundException(Long id) {
		super("Pet not found: " + id);
	}
}
