package com.warmhome.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.warmhome.dto.ReviewRequest;
import com.warmhome.dto.RoleUpdateRequest;
import com.warmhome.dto.UserStatusUpdateRequest;
import com.warmhome.entity.FosterFamily;
import com.warmhome.security.UserPrincipal;
import com.warmhome.service.AdminService;
import com.warmhome.service.FosterFamilyService;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
	private final AdminService adminService;
	private final FosterFamilyService fosterFamilyService;
	public AdminController(AdminService adminService, FosterFamilyService fosterFamilyService) {
		this.adminService = adminService;
		this.fosterFamilyService = fosterFamilyService;
	}

	@PatchMapping("/users/{id}/role")
	public AdminService.AdminUserView updateRole(@PathVariable Long id, @Valid @RequestBody RoleUpdateRequest request,
			@AuthenticationPrincipal UserPrincipal operator) {
		return adminService.updateRole(id, request, operator);
	}

	@PatchMapping("/users/{id}/status")
	public AdminService.AdminUserView updateStatus(@PathVariable Long id, @Valid @RequestBody UserStatusUpdateRequest request,
			@AuthenticationPrincipal UserPrincipal operator) {
		return adminService.updateStatus(id, request, operator);
	}

	@PatchMapping("/foster-families/{id}/review")
	public FosterFamily reviewFosterFamily(@PathVariable Long id, @Valid @RequestBody ReviewRequest request) {
		return fosterFamilyService.review(id, request);
	}

	@GetMapping("/foster-families/pending")
	public java.util.List<FosterFamily> pendingFosterFamilies() { return fosterFamilyService.pending(); }
}
