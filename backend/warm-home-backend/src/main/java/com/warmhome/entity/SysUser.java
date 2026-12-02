package com.warmhome.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("sys_user")
public class SysUser {
	@TableId(type = IdType.AUTO)
	private Long id;
	private String username;
	private String passwordHash;
	private String accountType;
	private String role;
	private String status;
	private String mark;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
}
