package com.warmhome.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("foster_family")
public class FosterFamily {
	@TableId(type = IdType.AUTO) private Long id;
	private Long ownerUserId;
	private String name;
	private String address;
	private String description;
	private Integer capacity;
	private BigDecimal pricePerDay;
	private String status;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
}
