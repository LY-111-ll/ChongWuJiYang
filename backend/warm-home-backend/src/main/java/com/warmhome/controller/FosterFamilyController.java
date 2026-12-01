package com.warmhome.controller;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.warmhome.dto.FosterFamilyRequest;
import com.warmhome.entity.FosterFamily;
import com.warmhome.security.UserPrincipal;
import com.warmhome.service.FosterFamilyService;
@RestController @RequestMapping("/api/foster-families")
public class FosterFamilyController {
	private final FosterFamilyService service;
	public FosterFamilyController(FosterFamilyService service){this.service=service;}
	@GetMapping public List<FosterFamily> list(){return service.list();}
	@GetMapping("/mine") public List<FosterFamily> mine(@AuthenticationPrincipal UserPrincipal u){return service.listMine(u);}
	@PostMapping public FosterFamily create(@AuthenticationPrincipal UserPrincipal u,@Valid @RequestBody FosterFamilyRequest r){return service.create(r,u);}
	@PutMapping("/{id}") public FosterFamily update(@AuthenticationPrincipal UserPrincipal u,@PathVariable Long id,@Valid @RequestBody FosterFamilyRequest r){return service.update(id,r,u);}
}
