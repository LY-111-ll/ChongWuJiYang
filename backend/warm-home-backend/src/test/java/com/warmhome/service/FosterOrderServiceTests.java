package com.warmhome.service;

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

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.warmhome.entity.FosterOrder;
import com.warmhome.mapper.FosterFamilyMapper;
import com.warmhome.mapper.FosterOrderMapper;
import com.warmhome.mapper.PetMapper;
import com.warmhome.security.UserPrincipal;

@ExtendWith(MockitoExtension.class)
class FosterOrderServiceTests {
	@Mock FosterOrderMapper orders;
	@Mock FosterFamilyMapper families;
	@Mock PetMapper pets;
	@InjectMocks FosterOrderService service;

	@Test
	void userOrderListIncludesOrdersTheyPlacedOrNeedToServe() {
		UserPrincipal user = new UserPrincipal(42L, "provider", "USER");
		when(orders.selectForCustomerOrProvider(42L)).thenReturn(List.of());

		service.list(user);

		verify(orders).selectForCustomerOrProvider(42L);
		verifyNoInteractions(families, pets);
	}

	@Test
	void administratorOrderListIsNotRestrictedToCustomerOrProvider() {
		UserPrincipal admin = new UserPrincipal(1L, "admin", "ADMIN");
		when(orders.selectList(any(Wrapper.class))).thenReturn(List.of());

		service.list(admin);

		verify(orders).selectList(any(Wrapper.class));
		verifyNoInteractions(families, pets);
	}
}
