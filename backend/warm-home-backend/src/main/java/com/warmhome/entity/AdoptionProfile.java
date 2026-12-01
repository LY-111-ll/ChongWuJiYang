package com.warmhome.entity;

import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("adoption_profile")
public class AdoptionProfile {
	@TableId(type = IdType.AUTO) private Long id;
	private Long petId;
	private Long publisherUserId;
	private String reason;
	private String adoptionRequirements;
	private String status;
	private LocalDateTime publishedAt;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
}
