package com.findback.user;

import com.findback.auth.dto.UserResponse;
import com.findback.common.audit.AuditService;
import com.findback.common.exception.ConflictException;
import com.findback.common.exception.NotFoundException;
import com.findback.common.exception.RuleViolationException;
import com.findback.desk.Desk;
import com.findback.desk.DeskRepository;
import com.findback.user.dto.AssignDeskRequest;
import com.findback.user.dto.CreateDeskStaffRequest;
import com.findback.user.dto.UpdateUserStatusRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

	private final UserRepository userRepository;
	private final DeskRepository deskRepository;
	private final PasswordEncoder passwordEncoder;
	private final AuditService auditService;
	private final List<String> allowedEmailDomains;

	public UserService(
			UserRepository userRepository,
			DeskRepository deskRepository,
			PasswordEncoder passwordEncoder,
			AuditService auditService,
			@Value("${app.allowed-email-domains:}") String allowedEmailDomainsRaw) {
		this.userRepository = userRepository;
		this.deskRepository = deskRepository;
		this.passwordEncoder = passwordEncoder;
		this.auditService = auditService;
		this.allowedEmailDomains = EmailDomainPolicy.parseDomains(allowedEmailDomainsRaw);
	}

	@Transactional
	public UserResponse createDeskStaff(Long actorId, CreateDeskStaffRequest request) {
		String email = EmailDomainPolicy.normalizeEmail(request.email());
		EmailDomainPolicy.checkAllowedDomain(email, allowedEmailDomains);

		if (userRepository.existsByEmailIgnoreCase(email)) {
			throw new ConflictException("An account with this email already exists");
		}

		Desk desk = deskRepository.findById(request.deskId())
				.orElseThrow(() -> new NotFoundException("Desk not found"));
		if (!desk.isActive()) {
			throw new RuleViolationException("Cannot assign staff to an inactive desk");
		}

		String phone = request.phone() != null && !request.phone().isBlank() ? request.phone().trim() : null;
		String passwordHash = passwordEncoder.encode(request.temporaryPassword());
		User user = new User(email, passwordHash, request.fullName().trim(), null, phone);
		user.setRole(Role.DESK_STAFF);
		user.setDesk(desk);
		user.setEmailVerified(true);
		user.setStatus(UserStatus.ACTIVE);
		User savedUser = userRepository.save(user);

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("email", savedUser.getEmail());
		details.put("role", savedUser.getRole().name());
		details.put("deskId", desk.getId());
		auditService.log(actorId, "USER_DESK_STAFF_CREATED", "USER", savedUser.getId(), details);

		return UserResponse.from(savedUser);
	}

	@Transactional(readOnly = true)
	public List<UserResponse> listUsers(Role role) {
		List<User> users = role != null
				? userRepository.findByRoleWithDeskOrderByIdAsc(role)
				: userRepository.findAllWithDeskOrderByIdAsc();
		return users.stream().map(UserResponse::from).toList();
	}

	@Transactional
	public UserResponse assignDesk(Long actorId, Long userId, AssignDeskRequest request) {
		if (request.role() == Role.COORDINATOR) {
			throw new RuleViolationException("COORDINATOR role cannot be assigned through this endpoint");
		}

		User user = userRepository.findByIdWithDesk(userId)
				.orElseThrow(() -> new NotFoundException("User not found"));
		if (user.getRole() == Role.COORDINATOR) {
			throw new RuleViolationException("Cannot change desk assignment of a COORDINATOR");
		}

		Role previousRole = user.getRole();
		Long previousDeskId = user.getDesk() != null ? user.getDesk().getId() : null;

		if (request.role() == Role.DESK_STAFF) {
			if (request.deskId() == null) {
				throw new RuleViolationException("deskId is required when assigning DESK_STAFF");
			}
			Desk desk = deskRepository.findById(request.deskId())
					.orElseThrow(() -> new NotFoundException("Desk not found"));
			if (!desk.isActive()) {
				throw new RuleViolationException("Cannot assign staff to an inactive desk");
			}
			user.setRole(Role.DESK_STAFF);
			user.setDesk(desk);
		} else {
			if (request.deskId() != null) {
				throw new RuleViolationException("deskId must be null when role is USER");
			}
			user.setRole(Role.USER);
			user.setDesk(null);
		}

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("previousRole", previousRole.name());
		details.put("previousDeskId", previousDeskId);
		details.put("newRole", user.getRole().name());
		details.put("newDeskId", user.getDesk() != null ? user.getDesk().getId() : null);
		auditService.log(actorId, "USER_DESK_ASSIGNED", "USER", user.getId(), details);

		return UserResponse.from(user);
	}

	@Transactional
	public UserResponse updateStatus(Long actorId, Long userId, UpdateUserStatusRequest request) {
		if (actorId.equals(userId) && request.status() == UserStatus.BLOCKED) {
			throw new RuleViolationException("You cannot block your own account");
		}

		User user = userRepository.findByIdWithDesk(userId)
				.orElseThrow(() -> new NotFoundException("User not found"));
		UserStatus previousStatus = user.getStatus();
		user.setStatus(request.status());

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("previousStatus", previousStatus.name());
		details.put("newStatus", request.status().name());
		auditService.log(actorId, "USER_STATUS_UPDATED", "USER", user.getId(), details);

		return UserResponse.from(user);
	}
}
