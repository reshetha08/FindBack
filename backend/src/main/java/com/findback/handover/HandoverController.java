package com.findback.handover;

import com.findback.auth.jwt.AuthUser;
import com.findback.handover.dto.HandoverResponse;
import com.findback.handover.dto.ReturnItemRequest;
import com.findback.item.dto.StaffItemResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/desk")
@PreAuthorize("hasRole('DESK_STAFF')")
public class HandoverController {

	private final HandoverService handoverService;

	public HandoverController(HandoverService handoverService) {
		this.handoverService = handoverService;
	}

	@GetMapping("/handover")
	public List<HandoverResponse> lookupHandover(
			@AuthenticationPrincipal AuthUser currentUser,
			@RequestParam String regNo) {
		return handoverService.lookupHandover(currentUser, regNo);
	}

	@PostMapping("/items/{id}/return")
	public StaffItemResponse returnItem(
			@AuthenticationPrincipal AuthUser currentUser,
			@PathVariable Long id,
			@Valid @RequestBody ReturnItemRequest request) {
		return handoverService.returnItem(currentUser, id, request);
	}
}
