package com.findback.desk;

import com.findback.common.audit.AuditService;
import com.findback.common.exception.ConflictException;
import com.findback.common.exception.NotFoundException;
import com.findback.common.exception.RuleViolationException;
import com.findback.desk.dto.CreateDeskRequest;
import com.findback.desk.dto.DeskResponse;
import com.findback.desk.dto.UpdateDeskRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeskService {

	private final DeskRepository deskRepository;
	private final AuditService auditService;

	public DeskService(DeskRepository deskRepository, AuditService auditService) {
		this.deskRepository = deskRepository;
		this.auditService = auditService;
	}

	@Transactional(readOnly = true)
	public List<DeskResponse> listActiveDesks() {
		return deskRepository.findByActiveTrueOrderByNameAsc().stream()
				.map(DeskResponse::from)
				.toList();
	}

	@Transactional
	public DeskResponse createDesk(Long actorId, CreateDeskRequest request) {
		String name = request.name().trim();
		if (deskRepository.existsByNameIgnoreCase(name)) {
			throw new ConflictException("A desk with this name already exists");
		}
		String locationNote = normalizeOptional(request.locationNote());
		Desk desk = deskRepository.save(new Desk(name, locationNote));

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("name", desk.getName());
		details.put("locationNote", desk.getLocationNote());
		auditService.log(actorId, "DESK_CREATED", "DESK", desk.getId(), details);

		return DeskResponse.from(desk);
	}

	@Transactional
	public DeskResponse updateDesk(Long actorId, Long deskId, UpdateDeskRequest request) {
		Desk desk = deskRepository.findById(deskId)
				.orElseThrow(() -> new NotFoundException("Desk not found"));

		Map<String, Object> details = new LinkedHashMap<>();
		if (request.name() != null) {
			String name = request.name().trim();
			if (name.isEmpty()) {
				throw new RuleViolationException("Desk name must not be blank");
			}
			if (deskRepository.existsByNameIgnoreCaseAndIdNot(name, deskId)) {
				throw new ConflictException("A desk with this name already exists");
			}
			desk.setName(name);
			details.put("name", name);
		}
		if (request.locationNote() != null) {
			String locationNote = normalizeOptional(request.locationNote());
			desk.setLocationNote(locationNote);
			details.put("locationNote", locationNote);
		}
		if (request.active() != null) {
			desk.setActive(request.active());
			details.put("active", request.active());
		}

		auditService.log(actorId, "DESK_UPDATED", "DESK", desk.getId(), details);
		return DeskResponse.from(desk);
	}

	private String normalizeOptional(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}
}
