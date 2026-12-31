package com.findback.auth;

import com.findback.auth.dto.ChangePasswordRequest;
import com.findback.auth.dto.LoginRequest;
import com.findback.auth.dto.LoginResponse;
import com.findback.auth.dto.MessageResponse;
import com.findback.auth.dto.RegisterRequest;
import com.findback.auth.dto.UserResponse;
import com.findback.auth.jwt.AuthUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/auth/register")
	public ResponseEntity<MessageResponse> register(@Valid @RequestBody RegisterRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
	}

	@GetMapping("/auth/verify")
	public MessageResponse verify(@RequestParam String token) {
		return authService.verifyEmail(token);
	}

	@PostMapping("/auth/login")
	public LoginResponse login(@Valid @RequestBody LoginRequest request) {
		return authService.login(request);
	}

	@GetMapping("/me")
	public UserResponse me(@AuthenticationPrincipal AuthUser currentUser) {
		return authService.getCurrentUser(currentUser.id());
	}

	@PostMapping("/me/password")
	public MessageResponse changePassword(
			@AuthenticationPrincipal AuthUser currentUser,
			@Valid @RequestBody ChangePasswordRequest request) {
		return authService.changePassword(currentUser.id(), request);
	}
}
