package com.warmhome.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.warmhome.entity.AdoptionApplication;
import com.warmhome.entity.AdoptionProfile;
import com.warmhome.mapper.AdoptionApplicationMapper;
import com.warmhome.mapper.AdoptionProfileMapper;
import com.warmhome.mapper.PetMapper;
import com.warmhome.security.UserPrincipal;

@ExtendWith(MockitoExtension.class)
class AdoptionServiceTests {
	@Mock AdoptionProfileMapper profiles;
	@Mock AdoptionApplicationMapper applications;
	@Mock PetMapper pets;
	@InjectMocks AdoptionService service;

	@Test
	void publisherCanListApplicationsForTheirProfile() {
		AdoptionProfile profile = new AdoptionProfile();
		profile.setId(9L);
		profile.setPublisherUserId(42L);
		when(profiles.selectById(9L)).thenReturn(profile);
		when(applications.selectList(any(Wrapper.class))).thenReturn(List.of(new AdoptionApplication()));

		service.applicationsForProfile(9L, new UserPrincipal(42L, "publisher", "USER"));

		verify(applications).selectList(any(Wrapper.class));
		verifyNoInteractions(pets);
	}

	@Test
	void unrelatedUserCannotListApplicationsForAProfile() {
		AdoptionProfile profile = new AdoptionProfile();
		profile.setId(9L);
		profile.setPublisherUserId(42L);
		when(profiles.selectById(9L)).thenReturn(profile);

		assertThrows(AccessDeniedException.class, () -> service.applicationsForProfile(
				9L, new UserPrincipal(77L, "other", "USER")));

		verifyNoInteractions(applications, pets);
	}
}
