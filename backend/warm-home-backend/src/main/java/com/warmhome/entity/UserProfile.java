package com.warmhome.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("user_profile")
public class UserProfile {
	@TableId
	private Long userId;
	private String name;
	private String gender;
	private String phone;
	private String email;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
}
