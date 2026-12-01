package com.warmhome.service;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.warmhome.dto.AuthResponse;
import com.warmhome.dto.LoginRequest;
import com.warmhome.dto.RegisterRequest;
import com.warmhome.entity.SysUser;
import com.warmhome.mapper.SysUserMapper;

@Service
public class AuthService {
	private final SysUserMapper userMapper;
	private final PasswordEncoder passwordEncoder;
	private final JwtTokenService tokenService;

	public AuthService(SysUserMapper userMapper, PasswordEncoder passwordEncoder, JwtTokenService tokenService) {
		this.userMapper = userMapper;
		this.passwordEncoder = passwordEncoder;
		this.tokenService = tokenService;
	}

	@Transactional
	public AuthResponse register(RegisterRequest request) {
		if (userMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, request.username().trim())) > 0) {
			throw new IllegalArgumentException("Username is already registered");
		}
		SysUser user = new SysUser();
		user.setUsername(request.username().trim());
		user.setPasswordHash(passwordEncoder.encode(request.password()));
		user.setAccountType(request.accountType() == null || request.accountType().isBlank() ? "PERSONAL" : request.accountType().trim().toUpperCase(java.util.Locale.ROOT));
		user.setRole("USER"); // Public registration can never grant administrator privileges.
		user.setStatus("ACTIVE");
		try {
			userMapper.insert(user);
		} catch (DuplicateKeyException exception) {
			throw new IllegalArgumentException("Username is already registered");
		}
		return response(user);
	}

	public AuthResponse login(LoginRequest request) {
		SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, request.username().trim()));
		if (user == null || !"ACTIVE".equals(user.getStatus()) || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			throw new InvalidCredentialsException();
		}
		return response(user);
	}

	private AuthResponse response(SysUser user) {
		return new AuthResponse(tokenService.issue(user), "Bearer", tokenService.expirationSeconds(),
				new AuthResponse.UserView(user.getId(), user.getUsername(), user.getAccountType(), user.getRole()));
	}

	public static class InvalidCredentialsException extends RuntimeException { }
}
