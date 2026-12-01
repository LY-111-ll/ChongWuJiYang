package com.warmhome.controller;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.warmhome.dto.FosterOrderRequest;
import com.warmhome.entity.FosterOrder;
import com.warmhome.security.UserPrincipal;
import com.warmhome.service.FosterOrderService;
@RestController @RequestMapping("/api/foster-orders")
public class FosterOrderController {
	private final FosterOrderService service;
	public FosterOrderController(FosterOrderService service){this.service=service;}
	@GetMapping public List<FosterOrder> list(@AuthenticationPrincipal UserPrincipal u){return service.list(u);}
	@PostMapping public FosterOrder create(@AuthenticationPrincipal UserPrincipal u,@Valid @RequestBody FosterOrderRequest r){return service.create(r,u);}
	@PostMapping("/{id}/{action}") public FosterOrder transition(@AuthenticationPrincipal UserPrincipal u,@PathVariable Long id,@PathVariable String action){return service.transition(id,action,u);}
}
