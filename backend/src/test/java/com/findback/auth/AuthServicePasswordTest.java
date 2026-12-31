package com.findback.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.findback.auth.dto.ChangePasswordRequest;
import com.findback.auth.dto.MessageResponse;
import com.findback.auth.jwt.JwtService;
import com.findback.common.audit.AuditService;
import com.findback.common.exception.RuleViolationException;
import com.findback.common.mail.EmailService;
import com.findback.user.EmailVerificationTokenRepository;
import com.findback.user.User;
import com.findback.user.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuthServicePasswordTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private EmailVerificationTokenRepository tokenRepository;

	@Mock
	private JwtService jwtService;

	@Mock
	private EmailService emailService;

	@Mock
	private AuditService auditService;

	private PasswordEncoder passwordEncoder;
	private AuthService authService;

	@BeforeEach
	void setUp() {
		passwordEncoder = new BCryptPasswordEncoder();
		authService = new AuthService(
				userRepository,
				tokenRepository,
				passwordEncoder,
				jwtService,
				emailService,
				auditService,
				"",
				"http://localhost:5173",
				24);
	}

	@Test
	void changePasswordUpdatesHashAndWritesAuditRow() {
		User user = new User("user@college.edu", passwordEncoder.encode("OldPass123"), "Student", "23CSE001", null);
		ReflectionTestUtils.setField(user, "id", 7L);
		when(userRepository.findById(7L)).thenReturn(Optional.of(user));

		MessageResponse response = authService.changePassword(7L, new ChangePasswordRequest("OldPass123", "NewPass456"));

		assertEquals("Password changed successfully.", response.message());
		assertTrue(passwordEncoder.matches("NewPass456", user.getPasswordHash()));
		assertFalse(passwordEncoder.matches("OldPass123", user.getPasswordHash()));
		verify(auditService).log(eq(7L), eq("USER_PASSWORD_CHANGED"), eq("USER"), eq(7L), any());
	}

	@Test
	void changePasswordRejectsWrongCurrentPasswordWithRuleViolation() {
		User user = new User("user@college.edu", passwordEncoder.encode("OldPass123"), "Student", "23CSE001", null);
		ReflectionTestUtils.setField(user, "id", 7L);
		when(userRepository.findById(7L)).thenReturn(Optional.of(user));

		RuleViolationException ex = assertThrows(
				RuleViolationException.class,
				() -> authService.changePassword(7L, new ChangePasswordRequest("WrongPass!", "NewPass456")));

		assertEquals("Current password is incorrect", ex.getMessage());
		assertTrue(passwordEncoder.matches("OldPass123", user.getPasswordHash()));
		verify(auditService, never()).log(any(), any(), any(), any(), any());
	}
}
