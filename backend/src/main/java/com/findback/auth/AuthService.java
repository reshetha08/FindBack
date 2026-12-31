package com.findback.auth;

import com.findback.auth.dto.ChangePasswordRequest;
import com.findback.auth.dto.LoginRequest;
import com.findback.auth.dto.LoginResponse;
import com.findback.auth.dto.MessageResponse;
import com.findback.auth.dto.RegisterRequest;
import com.findback.auth.dto.UserResponse;
import com.findback.auth.jwt.JwtService;
import com.findback.common.audit.AuditService;
import com.findback.common.exception.ConflictException;
import com.findback.common.exception.ForbiddenActionException;
import com.findback.common.exception.NotFoundException;
import com.findback.common.exception.RuleViolationException;
import com.findback.common.exception.UnauthorizedException;
import com.findback.common.mail.EmailService;
import com.findback.user.EmailDomainPolicy;
import com.findback.user.EmailVerificationToken;
import com.findback.user.EmailVerificationTokenRepository;
import com.findback.user.User;
import com.findback.user.UserRepository;
import com.findback.user.UserStatus;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	private final UserRepository userRepository;
	private final EmailVerificationTokenRepository tokenRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final EmailService emailService;
	private final AuditService auditService;
	private final List<String> allowedEmailDomains;
	private final String verificationBaseUrl;
	private final long tokenExpirationHours;

	public AuthService(
			UserRepository userRepository,
			EmailVerificationTokenRepository tokenRepository,
			PasswordEncoder passwordEncoder,
			JwtService jwtService,
			EmailService emailService,
			AuditService auditService,
			@Value("${app.allowed-email-domains:}") String allowedEmailDomainsRaw,
			@Value("${app.verification.base-url}") String verificationBaseUrl,
			@Value("${app.verification.token-expiration-hours}") long tokenExpirationHours) {
		this.userRepository = userRepository;
		this.tokenRepository = tokenRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.emailService = emailService;
		this.auditService = auditService;
		this.allowedEmailDomains = EmailDomainPolicy.parseDomains(allowedEmailDomainsRaw);
		this.verificationBaseUrl = verificationBaseUrl;
		this.tokenExpirationHours = tokenExpirationHours;
	}

	@Transactional
	public MessageResponse register(RegisterRequest request) {
		String email = EmailDomainPolicy.normalizeEmail(request.email());
		EmailDomainPolicy.checkAllowedDomain(email, allowedEmailDomains);

		if (userRepository.existsByEmailIgnoreCase(email)) {
			throw new ConflictException("An account with this email already exists");
		}

		String regNo = normalizeOptionalUpper(request.regNo());
		if (regNo != null && userRepository.existsByRegNoIgnoreCase(regNo)) {
			throw new ConflictException("An account with this registration number already exists");
		}

		String phone = normalizeOptional(request.phone());
		String passwordHash = passwordEncoder.encode(request.password());
		User user = new User(email, passwordHash, request.fullName().trim(), regNo, phone);
		User savedUser = userRepository.save(user);

		String rawToken = generateRawToken();
		String tokenHash = sha256Hex(rawToken);
		Instant expiresAt = Instant.now().plus(tokenExpirationHours, ChronoUnit.HOURS);
		tokenRepository.save(new EmailVerificationToken(savedUser, tokenHash, expiresAt));

		String verifyLink = verificationBaseUrl + "/api/v1/auth/verify?token=" + rawToken;
		String body = "Hello " + savedUser.getFullName() + ",\n\n"
				+ "Verify your Findback account by opening this link (valid for "
				+ tokenExpirationHours + " hours):\n" + verifyLink + "\n";
		emailService.sendEmail(savedUser.getEmail(), "Verify your Findback account", body);

		return new MessageResponse("Registration successful. Please verify your email.");
	}

	@Transactional
	public MessageResponse verifyEmail(String rawToken) {
		if (rawToken == null || rawToken.isBlank()) {
			throw new RuleViolationException("Verification token is required");
		}

		String tokenHash = sha256Hex(rawToken.trim());
		EmailVerificationToken token = tokenRepository.findByTokenHash(tokenHash)
				.orElseThrow(() -> new RuleViolationException("Invalid verification token"));

		if (token.getUsedAt() != null) {
			throw new RuleViolationException("Verification token has already been used");
		}
		if (token.getExpiresAt().isBefore(Instant.now())) {
			throw new RuleViolationException("Verification token has expired");
		}

		token.setUsedAt(Instant.now());
		token.getUser().setEmailVerified(true);
		return new MessageResponse("Email verified successfully. You can now log in.");
	}

	@Transactional(readOnly = true)
	public LoginResponse login(LoginRequest request) {
		String email = request.email().trim().toLowerCase(Locale.ROOT);
		User user = userRepository.findByEmailIgnoreCase(email)
				.orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

		if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			throw new UnauthorizedException("Invalid email or password");
		}
		if (user.getStatus() == UserStatus.BLOCKED) {
			throw new ForbiddenActionException("Your account is blocked");
		}
		if (!user.isEmailVerified()) {
			throw new ForbiddenActionException("Please verify your email before logging in");
		}

		String token = jwtService.generateToken(user);
		return new LoginResponse(token, "Bearer", jwtService.getExpirationSeconds(), UserResponse.from(user));
	}

	@Transactional(readOnly = true)
	public UserResponse getCurrentUser(Long userId) {
		User user = userRepository.findByIdWithDesk(userId)
				.orElseThrow(() -> new NotFoundException("User not found"));
		return UserResponse.from(user);
	}

	@Transactional
	public MessageResponse changePassword(Long userId, ChangePasswordRequest request) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new NotFoundException("User not found"));
		if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
			throw new RuleViolationException("Current password is incorrect");
		}
		user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
		auditService.log(user.getId(), "USER_PASSWORD_CHANGED", "USER", user.getId(), Map.of());
		return new MessageResponse("Password changed successfully.");
	}

	private String normalizeOptional(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}

	private String normalizeOptionalUpper(String value) {
		String normalized = normalizeOptional(value);
		return normalized != null ? normalized.toUpperCase(Locale.ROOT) : null;
	}

	private String generateRawToken() {
		byte[] bytes = new byte[32];
		SECURE_RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private String sha256Hex(String value) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(hash);
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 algorithm not available", ex);
		}
	}
}
