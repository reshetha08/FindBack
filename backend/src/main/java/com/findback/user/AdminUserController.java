package com.findback.user;

import com.findback.auth.dto.UserResponse;
import com.findback.auth.jwt.AuthUser;
import com.findback.user.dto.AssignDeskRequest;
import com.findback.user.dto.CreateDeskStaffRequest;
import com.findback.user.dto.UpdateUserStatusRequest;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('COORDINATOR')")
public class AdminUserController {

	private final UserService userService;

	public AdminUserController(UserService userService) {
		this.userService = userService;
	}

	@GetMapping
	public List<UserResponse> listUsers(@RequestParam(required = false) Role role) {
		return userService.listUsers(role);
	}

	@PostMapping
	public ResponseEntity<UserResponse> createDeskStaff(
			@AuthenticationPrincipal AuthUser currentUser,
			@Valid @RequestBody CreateDeskStaffRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(userService.createDeskStaff(currentUser.id(), request));
	}

	@PatchMapping("/{id}/assign-desk")
	public UserResponse assignDesk(
			@AuthenticationPrincipal AuthUser currentUser,
			@PathVariable Long id,
			@Valid @RequestBody AssignDeskRequest request) {
		return userService.assignDesk(currentUser.id(), id, request);
	}

	@PatchMapping("/{id}/status")
	public UserResponse updateStatus(
			@AuthenticationPrincipal AuthUser currentUser,
			@PathVariable Long id,
			@Valid @RequestBody UpdateUserStatusRequest request) {
		return userService.updateStatus(currentUser.id(), id, request);
	}
}
