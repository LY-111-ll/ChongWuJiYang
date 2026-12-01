package com.warmhome.service;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.warmhome.dto.FosterOrderRequest;
import com.warmhome.entity.FosterFamily;
import com.warmhome.entity.FosterOrder;
import com.warmhome.entity.Pet;
import com.warmhome.mapper.FosterFamilyMapper;
import com.warmhome.mapper.FosterOrderMapper;
import com.warmhome.mapper.PetMapper;
import com.warmhome.security.UserPrincipal;

@Service
public class   FosterOrderService {
	private final FosterOrderMapper orders; private final FosterFamilyMapper families; private final PetMapper pets;
	public FosterOrderService(FosterOrderMapper orders,FosterFamilyMapper families,PetMapper pets){this.orders=orders;this.families=families;this.pets=pets;}
	public List<FosterOrder> list(UserPrincipal u){return orders.selectList(Wrappers.<FosterOrder>lambdaQuery().eq(!"ADMIN".equals(u.role()),FosterOrder::getCustomerUserId,u.userId()).orderByDesc(FosterOrder::getId));}
	@Transactional public FosterOrder create(FosterOrderRequest r,UserPrincipal u){
		if(!r.endDate().isAfter(r.startDate())) throw new IllegalArgumentException("endDate must be after startDate");
		Pet p=pets.selectById(r.petId()); if(p==null) throw new ResourceNotFoundException("Pet", r.petId());
		if(!java.util.Objects.equals(p.getOwnerUserId(),u.userId())) throw new AccessDeniedException("You do not manage this pet");
		FosterFamily f=families.selectById(r.familyId()); if(f==null||!"ACTIVE".equals(f.getStatus())) throw new IllegalArgumentException("Foster service is unavailable");
		if(orders.peakOccupancyIncludingRequest(f.getId(),r.startDate(),r.endDate())>f.getCapacity()) throw new IllegalArgumentException("Foster service has no capacity for these dates");
		long nights=ChronoUnit.DAYS.between(r.startDate(),r.endDate()); BigDecimal total=f.getPricePerDay().multiply(BigDecimal.valueOf(nights));
		FosterOrder o=new FosterOrder(); o.setOrderNo("WH"+System.currentTimeMillis()+u.userId()); o.setCustomerUserId(u.userId()); o.setPetId(p.getId()); o.setFamilyId(f.getId());
		o.setStartDate(r.startDate());o.setEndDate(r.endDate());o.setPricePerDay(f.getPricePerDay());o.setTotalAmount(total);o.setStatus("PENDING");o.setSpecialRequirements(r.specialRequirements());orders.insert(o);return o;
	}
	@Transactional public FosterOrder transition(Long id,String action,UserPrincipal u){
		FosterOrder o=orders.selectById(id);if(o==null)throw new ResourceNotFoundException("Foster order", id);
		FosterFamily f=families.selectById(o.getFamilyId()); boolean admin="ADMIN".equals(u.role());
		boolean customer=o.getCustomerUserId().equals(u.userId()); boolean provider=f!=null&&f.getOwnerUserId().equals(u.userId());
		switch(action){
			case "accept" -> {if(!provider&&!admin)throw new AccessDeniedException("Provider only"); require(o,"PENDING");o.setStatus("ACCEPTED");}
			case "cancel" -> {if(!customer&&!provider&&!admin)throw new AccessDeniedException("Order participant only");if(!List.of("PENDING","ACCEPTED").contains(o.getStatus()))throw new IllegalArgumentException("Order cannot be cancelled now");o.setStatus("CANCELLED");}
			case "start" -> {if(!provider&&!admin)throw new AccessDeniedException("Provider only");require(o,"ACCEPTED");o.setStatus("IN_PROGRESS");}
			case "complete" -> {if(!provider&&!admin)throw new AccessDeniedException("Provider only");require(o,"IN_PROGRESS");o.setStatus("COMPLETED");}
			default -> throw new IllegalArgumentException("Unknown order action");
		}
		orders.updateById(o);return orders.selectById(id);
	}
	private void require(FosterOrder o,String expected){if(!expected.equals(o.getStatus()))throw new IllegalArgumentException("Invalid order status transition");}
}
