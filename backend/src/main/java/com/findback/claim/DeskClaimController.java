package com.findback.claim;

import com.findback.auth.jwt.AuthUser;
import com.findback.claim.dto.DeclineClaimRequest;
import com.findback.claim.dto.DeskClaimPageResponse;
import com.findback.claim.dto.DeskClaimResponse;
import jakarta.validation.Valid;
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
@RequestMapping("/api/v1/desk/claims")
@PreAuthorize("hasRole('DESK_STAFF')")
public class DeskClaimController {

	private final ClaimService claimService;
	private final ClaimReviewService claimReviewService;

	public DeskClaimController(ClaimService claimService, ClaimReviewService claimReviewService) {
		this.claimService = claimService;
		this.claimReviewService = claimReviewService;
	}

	@GetMapping
	public DeskClaimPageResponse listDeskClaims(
			@AuthenticationPrincipal AuthUser currentUser,
			@RequestParam(defaultValue = "PENDING") ClaimStatus status,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return claimService.listDeskClaims(currentUser, status, page, size);
	}

	@PostMapping("/{id}/accept")
	public DeskClaimResponse acceptClaim(
			@AuthenticationPrincipal AuthUser currentUser,
			@PathVariable Long id) {
		return claimReviewService.acceptClaim(currentUser, id);
	}

	@PostMapping("/{id}/decline")
	public DeskClaimResponse declineClaim(
			@AuthenticationPrincipal AuthUser currentUser,
			@PathVariable Long id,
			@Valid @RequestBody DeclineClaimRequest request) {
		return claimReviewService.declineClaim(currentUser, id, request);
	}
}
