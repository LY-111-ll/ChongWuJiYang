package com.warmhome.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("team_member")
public class TeamMember {
	@TableId(type = IdType.AUTO)
	private Long id;
	private Long teamId;
	private String name;
	private String gender;
	private String memberRole;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
}
