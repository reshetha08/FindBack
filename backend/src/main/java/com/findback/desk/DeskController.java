package com.findback.desk;

import com.findback.auth.jwt.AuthUser;
import com.findback.desk.dto.CreateDeskRequest;
import com.findback.desk.dto.DeskResponse;
import com.findback.desk.dto.UpdateDeskRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class DeskController {

	private final DeskService deskService;

	public DeskController(DeskService deskService) {
		this.deskService = deskService;
	}

	@GetMapping("/desks")
	public List<DeskResponse> listDesks() {
		return deskService.listActiveDesks();
	}

	@PostMapping("/admin/desks")
	@PreAuthorize("hasRole('COORDINATOR')")
	public ResponseEntity<DeskResponse> createDesk(
			@AuthenticationPrincipal AuthUser currentUser,
			@Valid @RequestBody CreateDeskRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(deskService.createDesk(currentUser.id(), request));
	}

	@PatchMapping("/admin/desks/{id}")
	@PreAuthorize("hasRole('COORDINATOR')")
	public DeskResponse updateDesk(
			@AuthenticationPrincipal AuthUser currentUser,
			@PathVariable Long id,
			@Valid @RequestBody UpdateDeskRequest request) {
		return deskService.updateDesk(currentUser.id(), id, request);
	}
}
