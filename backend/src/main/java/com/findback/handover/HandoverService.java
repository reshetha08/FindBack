package com.findback.handover;

import com.findback.auth.jwt.AuthUser;
import com.findback.claim.Claim;
import com.findback.claim.ClaimRepository;
import com.findback.common.audit.AuditService;
import com.findback.common.exception.ConflictException;
import com.findback.common.exception.ForbiddenActionException;
import com.findback.common.exception.NotFoundException;
import com.findback.common.exception.RuleViolationException;
import com.findback.handover.dto.HandoverResponse;
import com.findback.handover.dto.ReturnItemRequest;
import com.findback.item.Item;
import com.findback.item.ItemAnswerRepository;
import com.findback.item.ItemRepository;
import com.findback.item.ItemStatus;
import com.findback.item.dto.ItemAnswerResponse;
import com.findback.item.dto.StaffItemResponse;
import com.findback.user.Role;
import com.findback.user.User;
import com.findback.user.UserRepository;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HandoverService {

	private final ClaimRepository claimRepository;
	private final ItemRepository itemRepository;
	private final ItemAnswerRepository itemAnswerRepository;
	private final UserRepository userRepository;
	private final AuditService auditService;

	public HandoverService(
			ClaimRepository claimRepository,
			ItemRepository itemRepository,
			ItemAnswerRepository itemAnswerRepository,
			UserRepository userRepository,
			AuditService auditService) {
		this.claimRepository = claimRepository;
		this.itemRepository = itemRepository;
		this.itemAnswerRepository = itemAnswerRepository;
		this.userRepository = userRepository;
		this.auditService = auditService;
	}

	@Transactional(readOnly = true)
	public List<HandoverResponse> lookupHandover(AuthUser staff, String regNo) {
		Long staffDeskId = requireStaffDeskId(staff);
		String trimmed = regNo != null ? regNo.trim() : "";
		if (trimmed.isEmpty()) {
			throw new RuleViolationException("regNo is required");
		}
		return claimRepository.findAcceptedForHandover(staffDeskId, trimmed).stream()
				.map(claim -> {
					Item item = claim.getItem();
					return new HandoverResponse(
							claim.getId(),
							new HandoverResponse.ClaimantSummary(
									claim.getClaimant().getFullName(),
									claim.getClaimant().getRegNo()),
							new HandoverResponse.HandoverItemSummary(
									item.getId(),
									item.getReferenceCode(),
									item.getCategory().getName(),
									item.getPlace().getName(),
									item.getFoundDate(),
									item.getPrivateDescription(),
									item.getPrivatePhotoUrl()));
				})
				.toList();
	}

	@Transactional
	public StaffItemResponse returnItem(AuthUser staff, Long itemId, ReturnItemRequest request) {
		Long staffDeskId = requireStaffDeskId(staff);
		Item item = itemRepository.findByIdWithDetails(itemId)
				.orElseThrow(() -> new NotFoundException("Item not found"));
		if (!item.getDesk().getId().equals(staffDeskId)) {
			throw new ForbiddenActionException("You can only hand over items assigned to your own desk");
		}
		if (item.getStatus() != ItemStatus.CLAIM_ACCEPTED) {
			throw new ConflictException("Only CLAIM_ACCEPTED items can be returned");
		}
		if (item.getAcceptedClaimId() == null) {
			throw new ConflictException("Item does not have an accepted claim");
		}

		Claim acceptedClaim = claimRepository.findByIdWithDetails(item.getAcceptedClaimId())
				.orElseThrow(() -> new ConflictException("Accepted claim not found for this item"));
		if (acceptedClaim.getClaimant().getId().equals(staff.id())) {
			throw new ForbiddenActionException("You cannot hand over an item to yourself");
		}

		if (request == null || request.idVerified() == null) {
			throw new RuleViolationException("idVerified is required");
		}
		boolean idVerified = request.idVerified();
		String exceptionReason = request.exceptionReason() != null && !request.exceptionReason().isBlank()
				? request.exceptionReason().trim()
				: null;
		if (!idVerified && (exceptionReason == null || exceptionReason.length() < 5 || exceptionReason.length() > 300)) {
			throw new RuleViolationException("exceptionReason (5 to 300 characters) is required when idVerified is false");
		}

		Instant now = Instant.now();
		User staffUser = userRepository.getReferenceById(staff.id());
		item.setStatus(ItemStatus.RETURNED);
		item.setReturnedBy(staffUser);
		item.setReturnedAt(now);
		item.setClosedAt(now);

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("claimId", acceptedClaim.getId());
		details.put("idVerified", idVerified);
		details.put("exceptionReason", exceptionReason);
		auditService.log(staff.id(), "ITEM_RETURNED", "ITEM", item.getId(), details);

		List<ItemAnswerResponse> answers = itemAnswerRepository.findByItemIdWithTemplate(item.getId()).stream()
				.map(ItemAnswerResponse::from)
				.toList();
		return StaffItemResponse.from(item, answers);
	}

	private Long requireStaffDeskId(AuthUser staff) {
		if (staff.role() != Role.DESK_STAFF || staff.deskId() == null) {
			throw new ForbiddenActionException("Only assigned desk staff can perform this action");
		}
		return staff.deskId();
	}
}
