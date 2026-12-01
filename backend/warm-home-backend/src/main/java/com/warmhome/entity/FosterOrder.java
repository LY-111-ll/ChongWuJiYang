package com.warmhome.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("foster_order")
public class FosterOrder {
	@TableId(type = IdType.AUTO) private Long id;
	private String orderNo;
	private Long customerUserId;
	private Long petId;
	private Long familyId;
	private LocalDate startDate;
	private LocalDate endDate;
	private BigDecimal pricePerDay;
	private BigDecimal totalAmount;
	private String status;
	private String specialRequirements;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
}
