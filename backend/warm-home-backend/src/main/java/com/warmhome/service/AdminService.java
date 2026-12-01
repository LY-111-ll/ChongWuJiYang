package com.warmhome.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.warmhome.dto.RoleUpdateRequest;
import com.warmhome.dto.UserStatusUpdateRequest;
import com.warmhome.entity.SysUser;
import com.warmhome.mapper.SysUserMapper;
import com.warmhome.security.UserPrincipal;

@Service
public class AdminService {
	private final SysUserMapper users;
	public AdminService(SysUserMapper users) { this.users = users; }

	@Transactional public AdminUserView updateRole(Long id, RoleUpdateRequest request, UserPrincipal operator) {
		SysUser user = find(id);
		if (user.getId().equals(operator.userId())) throw new IllegalArgumentException("You cannot change your own administrator role");
		user.setRole(request.role());
		users.updateById(user);
		return view(users.selectById(id));
	}

	@Transactional public AdminUserView updateStatus(Long id, UserStatusUpdateRequest request, UserPrincipal operator) {
		SysUser user = find(id);
		if (user.getId().equals(operator.userId())) throw new IllegalArgumentException("You cannot change your own account status");
		user.setStatus(request.status());
		users.updateById(user);
		return view(users.selectById(id));
	}

	public record AdminUserView(Long id, String username, String accountType, String role, String status) { }
	private SysUser find(Long id) {
		SysUser user = users.selectById(id);
		if (user == null) throw new ResourceNotFoundException("User", id);
		return user;
	}
	private AdminUserView view(SysUser user) { return new AdminUserView(user.getId(), user.getUsername(), user.getAccountType(), user.getRole(), user.getStatus()); }
}
