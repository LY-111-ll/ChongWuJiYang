package com.warmhome.security;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.warmhome.service.JwtTokenService;
import com.warmhome.entity.SysUser;
import com.warmhome.mapper.SysUserMapper;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
	private final JwtTokenService tokenService;
	private final SysUserMapper userMapper;
	public JwtAuthenticationFilter(JwtTokenService tokenService, SysUserMapper userMapper) { this.tokenService = tokenService; this.userMapper = userMapper; }

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String header = request.getHeader("Authorization");
		if (header != null && header.startsWith("Bearer ")) {
			JwtTokenService.Claims claims = tokenService.verify(header.substring(7));
			if (claims != null) {
				SysUser user = userMapper.selectById(claims.userId());
				if (user != null && "ACTIVE".equals(user.getStatus())) {
					UserPrincipal principal = new UserPrincipal(user.getId(), user.getUsername(), user.getRole());
					var auth = new UsernamePasswordAuthenticationToken(principal, null,
							List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())));
					SecurityContextHolder.getContext().setAuthentication(auth);
				}
			}
		}
		chain.doFilter(request, response);
	}
}
