package com.warmhome.service;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.warmhome.dto.AdoptionApplicationRequest;
import com.warmhome.dto.AdoptionListing;
import com.warmhome.dto.AdoptionProfileRequest;
import com.warmhome.dto.ReviewRequest;
import com.warmhome.entity.AdoptionApplication;
import com.warmhome.entity.AdoptionProfile;
import com.warmhome.entity.Pet;
import com.warmhome.mapper.AdoptionApplicationMapper;
import com.warmhome.mapper.AdoptionProfileMapper;
import com.warmhome.mapper.PetMapper;
import com.warmhome.security.UserPrincipal;

@Service
public class AdoptionService {
	private final AdoptionProfileMapper profiles; private final AdoptionApplicationMapper applications; private final PetMapper pets;
	public AdoptionService(AdoptionProfileMapper profiles,AdoptionApplicationMapper applications,PetMapper pets){this.profiles=profiles;this.applications=applications;this.pets=pets;}
	public List<AdoptionListing> listProfiles(){return profiles.selectList(Wrappers.<AdoptionProfile>lambdaQuery().in(AdoptionProfile::getStatus,"SEEKING","APPLICATION_PENDING").orderByDesc(AdoptionProfile::getId)).stream().map(profile -> {
		Pet pet = pets.selectById(profile.getPetId());
		AdoptionListing.PetCard card = pet == null ? null : new AdoptionListing.PetCard(pet.getId(), pet.getName(), pet.getSpecies(), pet.getBreed(), pet.getGender(), pet.getBirthDate(), pet.getWeightKg());
		return new AdoptionListing(profile.getId(), profile.getPetId(), profile.getReason(), profile.getAdoptionRequirements(), profile.getStatus(), profile.getPublishedAt(), card);
	}).toList();}
	@Transactional public AdoptionProfile publish(AdoptionProfileRequest r,UserPrincipal u){
		Pet pet=pets.selectById(r.petId());if(pet==null)throw new ResourceNotFoundException("Pet", r.petId());
		if(!java.util.Objects.equals(pet.getOwnerUserId(),u.userId()))throw new AccessDeniedException("You do not manage this pet");
		if(!List.of("ACTIVE","SEEKING_ADOPTION").contains(pet.getStatus()))throw new IllegalArgumentException("Pet cannot be published for adoption in its current status");
		if(profiles.selectCount(Wrappers.<AdoptionProfile>lambdaQuery().eq(AdoptionProfile::getPetId, pet.getId()).in(AdoptionProfile::getStatus, "SEEKING", "APPLICATION_PENDING")) > 0) throw new IllegalArgumentException("Pet already has an active adoption profile");
		AdoptionProfile a=new AdoptionProfile();a.setPetId(pet.getId());a.setPublisherUserId(u.userId());a.setReason(r.reason());a.setAdoptionRequirements(r.adoptionRequirements());a.setStatus("SEEKING");a.setPublishedAt(LocalDateTime.now());profiles.insert(a);
		pet.setStatus("SEEKING_ADOPTION");pets.updateById(pet);return a;
	}
	@Transactional public void withdraw(Long id,UserPrincipal u){AdoptionProfile p=profile(id);if(!p.getPublisherUserId().equals(u.userId())&&!"ADMIN".equals(u.role()))throw new AccessDeniedException("Publisher or admin only");if(!List.of("SEEKING","APPLICATION_PENDING").contains(p.getStatus()))throw new IllegalArgumentException("Profile cannot be withdrawn now");p.setStatus("WITHDRAWN");profiles.updateById(p);applications.update(null,Wrappers.<AdoptionApplication>lambdaUpdate().eq(AdoptionApplication::getProfileId,p.getId()).eq(AdoptionApplication::getStatus,"PENDING").set(AdoptionApplication::getStatus,"WITHDRAWN").set(AdoptionApplication::getReviewedAt,LocalDateTime.now()));Pet pet=pets.selectById(p.getPetId());if(pet!=null&&"SEEKING_ADOPTION".equals(pet.getStatus())){pet.setStatus("ACTIVE");pets.updateById(pet);}}
	public List<AdoptionApplication> myApplications(UserPrincipal u){return applications.selectList(Wrappers.<AdoptionApplication>lambdaQuery().eq(AdoptionApplication::getApplicantUserId,u.userId()).orderByDesc(AdoptionApplication::getId));}
	public List<AdoptionApplication> applicationsForProfile(Long profileId, UserPrincipal user) {
		AdoptionProfile profile = profile(profileId);
		if (!profile.getPublisherUserId().equals(user.userId()) && !"ADMIN".equals(user.role())) {
			throw new AccessDeniedException("Only the publisher or an administrator may view applications for this profile");
		}
		return applications.selectList(Wrappers.<AdoptionApplication>lambdaQuery()
				.eq(AdoptionApplication::getProfileId, profileId)
				.orderByDesc(AdoptionApplication::getId));
	}
	@Transactional public void cancelApplication(Long id, UserPrincipal u) {
		AdoptionApplication application = applications.selectById(id);
		if (application == null) throw new ResourceNotFoundException("Adoption application", id);
		if (!application.getApplicantUserId().equals(u.userId())) throw new AccessDeniedException("You can only withdraw your own application");
		if (!"PENDING".equals(application.getStatus())) throw new IllegalArgumentException("Only pending applications can be withdrawn");
		application.setStatus("WITHDRAWN");
		application.setReviewedAt(LocalDateTime.now());
		applications.updateById(application);
		AdoptionProfile profile = profile(application.getProfileId());
		if ("APPLICATION_PENDING".equals(profile.getStatus()) && applications.selectCount(Wrappers.<AdoptionApplication>lambdaQuery().eq(AdoptionApplication::getProfileId, profile.getId()).eq(AdoptionApplication::getStatus, "PENDING")) == 0) {
			profile.setStatus("SEEKING"); profiles.updateById(profile);
		}
	}
	@Transactional public AdoptionApplication apply(AdoptionApplicationRequest r,UserPrincipal u){
		AdoptionProfile p=profile(r.profileId());if(!List.of("SEEKING","APPLICATION_PENDING").contains(p.getStatus()))throw new IllegalArgumentException("Adoption profile is not accepting applications");
		if(p.getPublisherUserId().equals(u.userId()))throw new IllegalArgumentException("Publisher cannot apply to their own profile");
		long existing=applications.selectCount(Wrappers.<AdoptionApplication>lambdaQuery().eq(AdoptionApplication::getProfileId,p.getId()).eq(AdoptionApplication::getApplicantUserId,u.userId()).eq(AdoptionApplication::getStatus,"PENDING"));
		if(existing>0)throw new IllegalArgumentException("You already have a pending application");
		AdoptionApplication a=new AdoptionApplication();a.setProfileId(p.getId());a.setApplicantUserId(u.userId());a.setMessage(r.message());a.setStatus("PENDING");applications.insert(a);p.setStatus("APPLICATION_PENDING");profiles.updateById(p);return a;
	}
	@Transactional public AdoptionApplication review(Long applicationId,ReviewRequest r,UserPrincipal u){
		AdoptionApplication a=applications.selectById(applicationId);if(a==null)throw new ResourceNotFoundException("Adoption application", applicationId);AdoptionProfile p=profile(a.getProfileId());
		if(!p.getPublisherUserId().equals(u.userId())&&!"ADMIN".equals(u.role()))throw new AccessDeniedException("Publisher or admin only");
		if(!"PENDING".equals(a.getStatus()))throw new IllegalArgumentException("Application has already been reviewed");
		a.setStatus(r.decision());a.setReviewedAt(LocalDateTime.now());applications.updateById(a);
		if("APPROVED".equals(r.decision())){
			p.setStatus("ADOPTED");profiles.updateById(p);Pet pet=pets.selectById(p.getPetId());pet.setStatus("ADOPTED");pets.updateById(pet);
			applications.update(null,Wrappers.<AdoptionApplication>lambdaUpdate().eq(AdoptionApplication::getProfileId,p.getId()).eq(AdoptionApplication::getStatus,"PENDING").set(AdoptionApplication::getStatus,"REJECTED").set(AdoptionApplication::getReviewedAt,LocalDateTime.now()));
		}else if(applications.selectCount(Wrappers.<AdoptionApplication>lambdaQuery().eq(AdoptionApplication::getProfileId,p.getId()).eq(AdoptionApplication::getStatus,"PENDING"))==0){p.setStatus("SEEKING");profiles.updateById(p);}
		return a;
	}
	private AdoptionProfile profile(Long id){AdoptionProfile p=profiles.selectById(id);if(p==null)throw new ResourceNotFoundException("Adoption profile", id);return p;}
}
