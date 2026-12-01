package com.warmhome.entity;

import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("adoption_application")
public class AdoptionApplication {
	@TableId(type = IdType.AUTO) private Long id;
	private Long profileId;
	private Long applicantUserId;
	private String message;
	private String status;
	private LocalDateTime reviewedAt;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
}
