package com.findback.claim;

import com.findback.auth.jwt.AuthUser;
import com.findback.claim.dto.ClaimResponse;
import com.findback.claim.dto.CreateClaimRequest;
import com.findback.claim.dto.ItemQuestionResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ClaimController {

	private final ClaimService claimService;

	public ClaimController(ClaimService claimService) {
		this.claimService = claimService;
	}

	@GetMapping("/items/{id}/questions")
	@Operation(summary = "Get verification questions for an open item (no answers)")
	public List<ItemQuestionResponse> getQuestions(@PathVariable Long id) {
		return claimService.getItemQuestions(id);
	}

	@PostMapping("/items/{id}/claims")
	@Operation(summary = "Submit a claim for an open item")
	public ResponseEntity<ClaimResponse> createClaim(
			@AuthenticationPrincipal AuthUser currentUser,
			@PathVariable Long id,
			@Valid @RequestBody(required = false) CreateClaimRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(claimService.createClaim(currentUser, id, request));
	}

	@GetMapping("/claims/mine")
	@Operation(summary = "List claims submitted by the logged-in user")
	public List<ClaimResponse> listMyClaims(@AuthenticationPrincipal AuthUser currentUser) {
		return claimService.listMyClaims(currentUser.id());
	}

	@PostMapping("/claims/{id}/withdraw")
	@Operation(summary = "Withdraw a pending claim")
	public ClaimResponse withdrawClaim(
			@AuthenticationPrincipal AuthUser currentUser,
			@PathVariable Long id) {
		return claimService.withdrawClaim(currentUser, id);
	}
}
