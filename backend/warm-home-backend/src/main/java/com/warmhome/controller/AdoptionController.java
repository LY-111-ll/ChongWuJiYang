package com.warmhome.controller;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.warmhome.dto.AdoptionApplicationRequest;
import com.warmhome.dto.AdoptionListing;
import com.warmhome.dto.AdoptionProfileRequest;
import com.warmhome.dto.ReviewRequest;
import com.warmhome.entity.AdoptionApplication;
import com.warmhome.entity.AdoptionProfile;
import com.warmhome.security.UserPrincipal;
import com.warmhome.service.AdoptionService;
@RestController @RequestMapping("/api/adoptions")
public class AdoptionController {
	private final AdoptionService service;
	public AdoptionController(AdoptionService service){this.service=service;}
	@GetMapping("/profiles") public List<AdoptionListing> profiles(){return service.listProfiles();}
	@PostMapping("/profiles") public AdoptionProfile publish(@AuthenticationPrincipal UserPrincipal u,@Valid @RequestBody AdoptionProfileRequest r){return service.publish(r,u);}
	@DeleteMapping("/profiles/{id}") public void withdraw(@AuthenticationPrincipal UserPrincipal u,@PathVariable Long id){service.withdraw(id,u);}
	@PostMapping("/applications") public AdoptionApplication apply(@AuthenticationPrincipal UserPrincipal u,@Valid @RequestBody AdoptionApplicationRequest r){return service.apply(r,u);}
	@GetMapping("/applications/mine") public List<AdoptionApplication> mine(@AuthenticationPrincipal UserPrincipal u){return service.myApplications(u);}
	@GetMapping("/profiles/{profileId}/applications") public List<AdoptionApplication> applicationsForProfile(@AuthenticationPrincipal UserPrincipal u,@PathVariable Long profileId){return service.applicationsForProfile(profileId,u);}
	@DeleteMapping("/applications/{id}") public void cancelApplication(@AuthenticationPrincipal UserPrincipal u,@PathVariable Long id){service.cancelApplication(id,u);}
	@PostMapping("/applications/{id}/review") public AdoptionApplication review(@AuthenticationPrincipal UserPrincipal u,@PathVariable Long id,@Valid @RequestBody ReviewRequest r){return service.review(id,r,u);}
}
