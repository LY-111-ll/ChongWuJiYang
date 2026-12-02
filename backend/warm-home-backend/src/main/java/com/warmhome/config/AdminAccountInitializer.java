package com.warmhome.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.warmhome.entity.SysUser;
import com.warmhome.mapper.SysUserMapper;

/**
 * 启动时确保固定系统管理员账号存在：LY / qweasdzxc。
 * 已存在时同步角色与状态，不覆盖用户自行修改的密码以外的信息。
 */
@Component
public class AdminAccountInitializer implements CommandLineRunner {
	private static final String ADMIN_USERNAME = "LY";
	private static final String ADMIN_PASSWORD = "qweasdzxc";

	private final SysUserMapper userMapper;
	private final PasswordEncoder passwordEncoder;

	public AdminAccountInitializer(SysUserMapper userMapper, PasswordEncoder passwordEncoder) {
		this.userMapper = userMapper;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public void run(String... args) {
		SysUser existing = userMapper.selectOne(
				Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, ADMIN_USERNAME));
		if (existing == null) {
			SysUser admin = new SysUser();
			admin.setUsername(ADMIN_USERNAME);
			admin.setPasswordHash(passwordEncoder.encode(ADMIN_PASSWORD));
			admin.setAccountType("PERSONAL");
			admin.setRole("ADMIN");
			admin.setStatus("ACTIVE");
			userMapper.insert(admin);
		} else {
			existing.setRole("ADMIN");
			existing.setStatus("ACTIVE");
			existing.setPasswordHash(passwordEncoder.encode(ADMIN_PASSWORD));
			userMapper.updateById(existing);
		}
	}
}
