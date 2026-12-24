package com.findback.common.audit;

import com.findback.user.User;
import com.findback.user.UserRepository;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

	private final AuditLogRepository auditLogRepository;
	private final UserRepository userRepository;

	public AuditService(AuditLogRepository auditLogRepository, UserRepository userRepository) {
		this.auditLogRepository = auditLogRepository;
		this.userRepository = userRepository;
	}

	@Transactional
	public void log(Long actorId, String action, String entityType, Long entityId, Map<String, Object> details) {
		User actor = actorId != null ? userRepository.getReferenceById(actorId) : null;
		auditLogRepository.save(new AuditLog(actor, action, entityType, entityId, details));
	}
}
