package com.findback.user;

import com.findback.auth.dto.UserResponse;
import com.findback.common.audit.AuditService;
import com.findback.common.exception.NotFoundException;
import com.findback.common.exception.RuleViolationException;
import com.findback.desk.Desk;
import com.findback.desk.DeskRepository;
import com.findback.user.dto.AssignDeskRequest;
import com.findback.user.dto.UpdateUserStatusRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

	private final UserRepository userRepository;
	private final DeskRepository deskRepository;
	private final AuditService auditService;

	public UserService(
			UserRepository userRepository,
			DeskRepository deskRepository,
			AuditService auditService) {
		this.userRepository = userRepository;
		this.deskRepository = deskRepository;
		this.auditService = auditService;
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
