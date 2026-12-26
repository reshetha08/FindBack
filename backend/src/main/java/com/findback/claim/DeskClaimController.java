package com.findback.claim;

import com.findback.auth.jwt.AuthUser;
import com.findback.claim.dto.DeskClaimPageResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/desk/claims")
@PreAuthorize("hasRole('DESK_STAFF')")
public class DeskClaimController {

	private final ClaimService claimService;

	public DeskClaimController(ClaimService claimService) {
		this.claimService = claimService;
	}

	@GetMapping
	public DeskClaimPageResponse listDeskClaims(
			@AuthenticationPrincipal AuthUser currentUser,
			@RequestParam(defaultValue = "PENDING") ClaimStatus status,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return claimService.listDeskClaims(currentUser, status, page, size);
	}
}
