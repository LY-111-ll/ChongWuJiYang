package com.warmhome.service;

import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.warmhome.dto.FosterFamilyRequest;
import com.warmhome.entity.FosterFamily;
import com.warmhome.dto.ReviewRequest;
import com.warmhome.mapper.FosterFamilyMapper;
import com.warmhome.security.UserPrincipal;

@Service
public class FosterFamilyService {
	private final FosterFamilyMapper mapper;
	public FosterFamilyService(FosterFamilyMapper mapper) { this.mapper=mapper; }
	public List<FosterFamily> list() { return mapper.selectList(Wrappers.<FosterFamily>lambdaQuery().eq(FosterFamily::getStatus,"ACTIVE").orderByDesc(FosterFamily::getId)); }
	public List<FosterFamily> listMine(UserPrincipal user) {
		return mapper.selectList(Wrappers.<FosterFamily>lambdaQuery()
				.eq(!"ADMIN".equals(user.role()), FosterFamily::getOwnerUserId, user.userId())
				.orderByDesc(FosterFamily::getId));
	}
	@Transactional public FosterFamily create(FosterFamilyRequest r, UserPrincipal u) {
		FosterFamily f=new FosterFamily(); f.setOwnerUserId(u.userId()); f.setName(r.name().trim()); f.setAddress(r.address().trim());
		f.setDescription(r.description()); f.setCapacity(r.capacity()); f.setPricePerDay(r.pricePerDay()); f.setStatus("PENDING"); mapper.insert(f); return f;
	}
	@Transactional public FosterFamily update(Long id,FosterFamilyRequest r,UserPrincipal u) {
		FosterFamily f=mapper.selectById(id); if(f==null) throw new ResourceNotFoundException("Foster family", id);
		if(!f.getOwnerUserId().equals(u.userId()) && !"ADMIN".equals(u.role())) throw new AccessDeniedException("Cannot manage this foster service");
		f.setName(r.name().trim()); f.setAddress(r.address().trim()); f.setDescription(r.description()); f.setCapacity(r.capacity()); f.setPricePerDay(r.pricePerDay());
		mapper.updateById(f); return mapper.selectById(id);
	}
	public List<FosterFamily> pending() { return mapper.selectList(Wrappers.<FosterFamily>lambdaQuery().eq(FosterFamily::getStatus, "PENDING").orderByAsc(FosterFamily::getId)); }
	@Transactional public FosterFamily review(Long id, ReviewRequest request) {
		FosterFamily family = mapper.selectById(id);
		if (family == null) throw new ResourceNotFoundException("Foster family", id);
		if (!"PENDING".equals(family.getStatus())) throw new IllegalArgumentException("Only pending foster services can be reviewed");
		family.setStatus("APPROVED".equals(request.decision()) ? "ACTIVE" : "REJECTED");
		mapper.updateById(family);
		return mapper.selectById(id);
	}
}
