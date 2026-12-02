package com.warmhome.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("team")
public class Team {
	@TableId(type = IdType.AUTO)
	private Long id;
	private Long userId;
	private String teamName;
	private String description;
	private String contactName;
	private String contactPhone;
	private Boolean isPublicWelfare;
	private String status;
	private String mark;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
}
