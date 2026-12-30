package com.findback.jobs;

import com.findback.claim.Claim;
import com.findback.claim.ClaimAnswerRepository;
import com.findback.claim.ClaimRepository;
import com.findback.claim.ClaimStatus;
import com.findback.common.audit.AuditService;
import com.findback.common.mail.EmailService;
import com.findback.common.storage.PhotoStorage;
import com.findback.item.Item;
import com.findback.item.ItemAnswerRepository;
import com.findback.item.ItemRepository;
import com.findback.item.ItemStatus;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobItemProcessor {

	private static final Logger log = LoggerFactory.getLogger(JobItemProcessor.class);

	private final ItemRepository itemRepository;
	private final ItemAnswerRepository itemAnswerRepository;
	private final ClaimRepository claimRepository;
	private final ClaimAnswerRepository claimAnswerRepository;
	private final PhotoStorage photoStorage;
	private final AuditService auditService;
	private final EmailService emailService;

	public JobItemProcessor(
			ItemRepository itemRepository,
			ItemAnswerRepository itemAnswerRepository,
			ClaimRepository claimRepository,
			ClaimAnswerRepository claimAnswerRepository,
			PhotoStorage photoStorage,
			AuditService auditService,
			EmailService emailService) {
		this.itemRepository = itemRepository;
		this.itemAnswerRepository = itemAnswerRepository;
		this.claimRepository = claimRepository;
		this.claimAnswerRepository = claimAnswerRepository;
		this.photoStorage = photoStorage;
		this.auditService = auditService;
		this.emailService = emailService;
	}

	@Transactional
	public boolean processPendingDrop(Long itemId, Instant cutoff, Instant now, int pendingDropDays) {
		Item item = itemRepository.findByIdWithDetails(itemId).orElse(null);
		if (item == null || item.getStatus() != ItemStatus.PENDING_DROP || !item.getCreatedAt().isBefore(cutoff)) {
			return false;
		}

		item.getStatus().assertCanTransitionTo(ItemStatus.CANCELLED);
		item.setStatus(ItemStatus.CANCELLED);
		item.setClosedAt(now);

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("previousStatus", ItemStatus.PENDING_DROP.name());
		details.put("newStatus", ItemStatus.CANCELLED.name());
		details.put("referenceCode", item.getReferenceCode());
		auditService.log(null, "ITEM_AUTO_CANCELLED", "ITEM", item.getId(), details);

		String body = "Hello " + item.getFinder().getFullName() + ",\n\n"
				+ "Your found item report (" + item.getReferenceCode() + ") was auto-cancelled "
				+ "because it was not dropped off within " + pendingDropDays + " days.\n";
		emailService.sendEmail(item.getFinder().getEmail(), "Found item report auto-cancelled", body);
		return true;
	}

	@Transactional
	public boolean processReminder(Long claimId, Instant cutoff, Instant now) {
		Claim claim = claimRepository.findByIdWithDetails(claimId).orElse(null);
		if (claim == null
				|| claim.getStatus() != ClaimStatus.ACCEPTED
				|| claim.getItem().getStatus() != ItemStatus.CLAIM_ACCEPTED
				|| !claim.getId().equals(claim.getItem().getAcceptedClaimId())
				|| claim.getAcceptedAt() == null
				|| !claim.getAcceptedAt().isBefore(cutoff)
				|| claim.getReminderSentAt() != null) {
			return false;
		}

		claim.setReminderSentAt(now);

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("claimId", claim.getId());
		details.put("itemId", claim.getItem().getId());
		auditService.log(null, "CLAIM_REMINDER_SENT", "CLAIM", claim.getId(), details);

		String deskName = claim.getItem().getDesk().getName();
		String body = "Hello " + claim.getClaimant().getFullName() + ",\n\n"
				+ "Reminder: please collect your accepted item from " + deskName
				+ " with your college ID card.\n";
		emailService.sendEmail(claim.getClaimant().getEmail(), "Reminder to collect your item", body);
		return true;
	}

	@Transactional
	public boolean processNotCollected(Long claimId, Instant cutoff, Instant now, int acceptedExpireDays) {
		Long itemId = claimRepository.findItemIdById(claimId).orElse(null);
		if (itemId == null) {
			return false;
		}
		Item item = itemRepository.findByIdForUpdate(itemId).orElse(null);
		Claim claim = claimRepository.findByIdWithDetails(claimId).orElse(null);
		if (item == null
				|| claim == null
				|| claim.getStatus() != ClaimStatus.ACCEPTED
				|| item.getStatus() != ItemStatus.CLAIM_ACCEPTED
				|| !claim.getId().equals(item.getAcceptedClaimId())
				|| claim.getAcceptedAt() == null
				|| !claim.getAcceptedAt().isBefore(cutoff)) {
			return false;
		}

		String reason = "Not collected within " + acceptedExpireDays + " days";
		claim.getStatus().assertCanTransitionTo(ClaimStatus.DECLINED);
		item.getStatus().assertCanTransitionTo(ItemStatus.OPEN);

		claim.setStatus(ClaimStatus.DECLINED);
		claim.setDecidedBy(null);
		claim.setDecidedAt(now);
		claim.setDeclineReason(reason);

		item.setStatus(ItemStatus.OPEN);
		item.setAcceptedClaimId(null);

		Map<String, Object> claimDetails = new LinkedHashMap<>();
		claimDetails.put("itemId", item.getId());
		claimDetails.put("reason", reason);
		auditService.log(null, "CLAIM_EXPIRED", "CLAIM", claim.getId(), claimDetails);

		Map<String, Object> itemDetails = new LinkedHashMap<>();
		itemDetails.put("claimId", claim.getId());
		itemDetails.put("reason", reason);
		auditService.log(null, "ITEM_REOPENED", "ITEM", item.getId(), itemDetails);

		String body = "Hello " + claim.getClaimant().getFullName() + ",\n\n"
				+ "Your accepted claim was declined because the item was not collected within "
				+ acceptedExpireDays + " days.\n";
		emailService.sendEmail(claim.getClaimant().getEmail(), "Claim expired — item reopened", body);
		return true;
	}

	@Transactional
	public boolean processOpenExpiry(Long itemId, Instant cutoff, Instant now) {
		Item item = itemRepository.findById(itemId).orElse(null);
		if (item == null
				|| item.getStatus() != ItemStatus.OPEN
				|| item.getReceivedAt() == null
				|| !item.getReceivedAt().isBefore(cutoff)) {
			return false;
		}
		if (claimRepository.existsByItemIdAndStatus(itemId, ClaimStatus.PENDING)) {
			return false;
		}

		item.getStatus().assertCanTransitionTo(ItemStatus.EXPIRED);
		item.setStatus(ItemStatus.EXPIRED);
		item.setClosedAt(now);

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("previousStatus", ItemStatus.OPEN.name());
		details.put("newStatus", ItemStatus.EXPIRED.name());
		auditService.log(null, "ITEM_EXPIRED", "ITEM", item.getId(), details);
		return true;
	}

	@Transactional
	public boolean processCleanup(Long itemId, Instant cutoff) {
		Item item = itemRepository.findById(itemId).orElse(null);
		if (item == null
				|| (item.getStatus() != ItemStatus.RETURNED
						&& item.getStatus() != ItemStatus.CANCELLED
						&& item.getStatus() != ItemStatus.EXPIRED)
				|| item.getClosedAt() == null
				|| !item.getClosedAt().isBefore(cutoff)) {
			return false;
		}

		// Delete claim answers first because they reference item_answers.
		int deletedClaimAnswers = claimAnswerRepository.deleteByItemId(itemId);
		int deletedItemAnswers = itemAnswerRepository.deleteByItemId(itemId);

		boolean clearedPrivateDescription = item.getPrivateDescription() != null;
		boolean clearedPrivatePhotoUrl = item.getPrivatePhotoUrl() != null;
		boolean clearedIdCardRegNo = item.getIdCardRegNo() != null;

		if (deletedClaimAnswers == 0
				&& deletedItemAnswers == 0
				&& !clearedPrivateDescription
				&& !clearedPrivatePhotoUrl
				&& !clearedIdCardRegNo) {
			return false;
		}

		if (item.getPrivatePhotoUrl() != null) {
			try {
				photoStorage.delete(item.getPrivatePhotoUrl());
			} catch (Exception ex) {
				log.warn("Failed to delete private photo during cleanup for item id={}", item.getId(), ex);
			}
		}

		item.setPrivateDescription(null);
		item.setPrivatePhotoUrl(null);
		item.setIdCardRegNo(null);

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("deletedItemAnswers", deletedItemAnswers);
		details.put("deletedClaimAnswers", deletedClaimAnswers);
		details.put("clearedPrivateDescription", clearedPrivateDescription);
		details.put("clearedPrivatePhotoUrl", clearedPrivatePhotoUrl);
		details.put("clearedIdCardRegNo", clearedIdCardRegNo);
		auditService.log(null, "ITEM_PRIVATE_DATA_PURGED", "ITEM", item.getId(), details);
		return true;
	}
}
