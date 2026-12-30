package com.findback.item;

import com.findback.auth.jwt.AuthUser;
import com.findback.category.Category;
import com.findback.category.CategoryRepository;
import com.findback.category.QuestionTemplate;
import com.findback.category.QuestionTemplateRepository;
import com.findback.category.RiskLevel;
import com.findback.claim.Claim;
import com.findback.claim.ClaimRepository;
import com.findback.claim.ClaimStatus;
import com.findback.common.audit.AuditService;
import com.findback.common.exception.ConflictException;
import com.findback.common.exception.ForbiddenActionException;
import com.findback.common.exception.NotFoundException;
import com.findback.common.exception.RuleViolationException;
import com.findback.common.mail.EmailService;
import com.findback.common.storage.PhotoStorage;
import com.findback.desk.Desk;
import com.findback.desk.DeskRepository;
import com.findback.item.dto.CancelItemRequest;
import com.findback.item.dto.CreateItemRequest;
import com.findback.item.dto.FinderItemResponse;
import com.findback.item.dto.IdCardNoticeResponse;
import com.findback.item.dto.ItemAnswerRequest;
import com.findback.item.dto.ItemAnswerResponse;
import com.findback.item.dto.PublicItemPageResponse;
import com.findback.item.dto.PublicItemResponse;
import com.findback.item.dto.StaffItemResponse;
import com.findback.item.dto.TransferItemRequest;
import com.findback.place.Place;
import com.findback.place.PlaceRepository;
import com.findback.user.Role;
import com.findback.user.User;
import com.findback.user.UserRepository;
import com.findback.user.UserStatus;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ItemService {

	private static final Logger log = LoggerFactory.getLogger(ItemService.class);
	private static final long MAX_PHOTO_BYTES = 5L * 1024 * 1024;
	private static final Set<String> ALLOWED_PHOTO_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
	private static final int MAX_SEARCH_QUERY_LENGTH = 100;
	private static final int MAX_PAGE_SIZE = 50;

	private final ItemRepository itemRepository;
	private final ItemAnswerRepository itemAnswerRepository;
	private final CategoryRepository categoryRepository;
	private final QuestionTemplateRepository questionTemplateRepository;
	private final PlaceRepository placeRepository;
	private final DeskRepository deskRepository;
	private final UserRepository userRepository;
	private final ClaimRepository claimRepository;
	private final PhotoStorage photoStorage;
	private final EmailService emailService;
	private final AuditService auditService;
	private final ZoneId appZoneId;

	public ItemService(
			ItemRepository itemRepository,
			ItemAnswerRepository itemAnswerRepository,
			CategoryRepository categoryRepository,
			QuestionTemplateRepository questionTemplateRepository,
			PlaceRepository placeRepository,
			DeskRepository deskRepository,
			UserRepository userRepository,
			ClaimRepository claimRepository,
			PhotoStorage photoStorage,
			EmailService emailService,
			AuditService auditService,
			@Value("${app.timezone:Asia/Kolkata}") String appTimezone) {
		this.itemRepository = itemRepository;
		this.itemAnswerRepository = itemAnswerRepository;
		this.categoryRepository = categoryRepository;
		this.questionTemplateRepository = questionTemplateRepository;
		this.placeRepository = placeRepository;
		this.deskRepository = deskRepository;
		this.userRepository = userRepository;
		this.claimRepository = claimRepository;
		this.photoStorage = photoStorage;
		this.emailService = emailService;
		this.auditService = auditService;
		this.appZoneId = ZoneId.of(appTimezone);
	}

	@Transactional
	public FinderItemResponse createItem(AuthUser currentUser, CreateItemRequest request) {
		User finder = userRepository.findById(currentUser.id())
				.orElseThrow(() -> new NotFoundException("User not found"));
		if (finder.getStatus() != UserStatus.ACTIVE || !finder.isEmailVerified()) {
			throw new ForbiddenActionException("Only verified active users can post found items");
		}

		String finderNote = normalizeOptional(request.finderNote());
		if (finderNote != null && currentUser.role() != Role.DESK_STAFF) {
			throw new ForbiddenActionException("Only desk staff can add a visitor finderNote");
		}

		LocalDate today = LocalDate.now(appZoneId);
		if (request.foundDate().isAfter(today)) {
			throw new RuleViolationException("Found date cannot be in the future");
		}

		Category category = categoryRepository.findById(request.categoryId())
				.orElseThrow(() -> new NotFoundException("Category not found"));
		Place place = placeRepository.findById(request.placeId())
				.orElseThrow(() -> new NotFoundException("Place not found"));
		if (!place.isActive()) {
			throw new RuleViolationException("Selected place is inactive");
		}
		Desk desk = deskRepository.findById(request.deskId())
				.orElseThrow(() -> new NotFoundException("Desk not found"));
		if (!desk.isActive()) {
			throw new RuleViolationException("Selected desk is inactive");
		}

		List<ItemAnswerRequest> answerRequests = request.answers() != null ? request.answers() : List.of();
		String idCardRegNo = normalizeOptionalUpper(request.idCardRegNo());
		validateCategoryRules(category, idCardRegNo, answerRequests);

		// Per project rule: HIGH items (including ID_CARD) never store a finder-supplied public description.
		String publicDescription = category.getRiskLevel() == RiskLevel.HIGH
				? null
				: normalizeOptional(request.publicDescription());
		String privateDescription = normalizeOptional(request.privateDescription());

		String referenceCode = "F-" + itemRepository.nextReferenceNumber();
		Item item = new Item(
				referenceCode,
				finder,
				finderNote,
				category,
				place,
				desk,
				request.foundDate(),
				publicDescription,
				privateDescription,
				idCardRegNo);
		Item savedItem = itemRepository.save(item);

		List<ItemAnswer> answersToSave = buildItemAnswers(savedItem, category, answerRequests);
		if (!answersToSave.isEmpty()) {
			itemAnswerRepository.saveAll(answersToSave);
		}

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("referenceCode", savedItem.getReferenceCode());
		details.put("categoryId", category.getId());
		details.put("riskLevel", category.getRiskLevel().name());
		details.put("deskId", desk.getId());
		details.put("status", savedItem.getStatus().name());
		auditService.log(currentUser.id(), "ITEM_CREATED", "ITEM", savedItem.getId(), details);

		return FinderItemResponse.from(savedItem, answersToSave.size());
	}

	@Transactional
	public FinderItemResponse uploadPhoto(
			AuthUser currentUser,
			Long itemId,
			PhotoType photoType,
			MultipartFile file) {
		Item item = findItemOrThrow(itemId);
		boolean isFinder = item.getFinder().getId().equals(currentUser.id());
		boolean isOwnDeskStaff = currentUser.role() == Role.DESK_STAFF
				&& currentUser.deskId() != null
				&& currentUser.deskId().equals(item.getDesk().getId());

		if (!isFinder && !isOwnDeskStaff) {
			throw new ForbiddenActionException("You are not allowed to upload photos for this item");
		}
		if (isFinder && !isOwnDeskStaff && item.getStatus() != ItemStatus.PENDING_DROP) {
			throw new RuleViolationException("Finders can only upload photos while the item is PENDING_DROP");
		}
		if (item.getStatus() != ItemStatus.PENDING_DROP && item.getStatus() != ItemStatus.OPEN) {
			throw new RuleViolationException("Photos cannot be uploaded in status " + item.getStatus());
		}

		if (photoType == PhotoType.PUBLIC && !item.getCategory().isRequiresPublicPhoto()) {
			throw new RuleViolationException("This category does not allow a public photo");
		}

		byte[] bytes = validateAndReadPhoto(file);
		String contentType = file.getContentType().toLowerCase(Locale.ROOT);
		String url = photoStorage.upload(bytes, contentType, "findback/items/" + item.getReferenceCode());

		String oldUrl = photoType == PhotoType.PUBLIC ? item.getPublicPhotoUrl() : item.getPrivatePhotoUrl();
		if (photoType == PhotoType.PUBLIC) {
			item.setPublicPhotoUrl(url);
		} else {
			item.setPrivatePhotoUrl(url);
		}
		if (oldUrl != null) {
			try {
				photoStorage.delete(oldUrl);
			} catch (Exception ex) {
				log.warn("Failed to delete replaced {} photo for item id={}", photoType, item.getId(), ex);
			}
		}

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("photoType", photoType.name());
		auditService.log(currentUser.id(), "ITEM_PHOTO_UPLOADED", "ITEM", item.getId(), details);

		int questionCount = itemAnswerRepository.findByItemIdWithTemplate(item.getId()).size();
		return FinderItemResponse.from(item, questionCount);
	}

	@Transactional(readOnly = true)
	public PublicItemPageResponse searchPublicItems(
			Long categoryId,
			Long placeId,
			Long deskId,
			LocalDate from,
			LocalDate to,
			String q,
			int page,
			int size) {
		if (page < 0) {
			throw new RuleViolationException("page must be greater than or equal to 0");
		}
		if (size < 1) {
			throw new RuleViolationException("size must be greater than or equal to 1");
		}
		if (from != null && to != null && from.isAfter(to)) {
			throw new RuleViolationException("from date cannot be after to date");
		}

		String trimmedQuery = q != null ? q.trim() : null;
		if (trimmedQuery != null && trimmedQuery.length() > MAX_SEARCH_QUERY_LENGTH) {
			throw new RuleViolationException("Search query must not exceed " + MAX_SEARCH_QUERY_LENGTH + " characters");
		}

		int effectiveSize = Math.min(size, MAX_PAGE_SIZE);
		Pageable pageable = PageRequest.of(
				page,
				effectiveSize,
				Sort.by(Sort.Order.desc("foundDate"), Sort.Order.desc("id")));

		Specification<Item> spec = (root, query, cb) -> {
			Join<Item, Category> category = root.join("category");
			List<Predicate> predicates = new ArrayList<>();
			predicates.add(cb.equal(root.get("status"), ItemStatus.OPEN));
			predicates.add(cb.isFalse(category.get("idCard")));

			if (categoryId != null) {
				predicates.add(cb.equal(category.get("id"), categoryId));
			}
			if (placeId != null) {
				predicates.add(cb.equal(root.get("place").get("id"), placeId));
			}
			if (deskId != null) {
				predicates.add(cb.equal(root.get("desk").get("id"), deskId));
			}
			if (from != null) {
				predicates.add(cb.greaterThanOrEqualTo(root.<LocalDate>get("foundDate"), from));
			}
			if (to != null) {
				predicates.add(cb.lessThanOrEqualTo(root.<LocalDate>get("foundDate"), to));
			}
			if (trimmedQuery != null && !trimmedQuery.isEmpty()) {
				String pattern = "%" + escapeLike(trimmedQuery.toLowerCase(Locale.ROOT)) + "%";
				predicates.add(cb.or(
						cb.like(cb.lower(cb.coalesce(root.<String>get("publicDescription"), "")), pattern, '\\'),
						cb.like(cb.lower(cb.coalesce(root.<String>get("privateDescription"), "")), pattern, '\\'),
						cb.like(cb.lower(category.<String>get("name")), pattern, '\\')));
			}
			return cb.and(predicates.toArray(new Predicate[0]));
		};

		Page<PublicItemResponse> results = itemRepository.findAll(spec, pageable).map(PublicItemResponse::from);
		return PublicItemPageResponse.from(results);
	}

	@Transactional(readOnly = true)
	public PublicItemResponse getPublicItem(Long itemId) {
		Item item = findItemOrThrow(itemId);
		if (item.getStatus() != ItemStatus.OPEN || item.getCategory().isIdCard()) {
			throw new NotFoundException("Item not found");
		}
		return PublicItemResponse.from(item);
	}

	@Transactional(readOnly = true)
	public List<IdCardNoticeResponse> getMyIdCardNotices(Long userId) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new NotFoundException("User not found"));
		String regNo = normalizeOptionalUpper(user.getRegNo());
		if (regNo == null) {
			return List.of();
		}
		return itemRepository.findOpenIdCardNoticesByRegNo(regNo).stream()
				.map(IdCardNoticeResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<FinderItemResponse> listMyItems(Long userId) {
		List<Item> items = itemRepository.findByFinderIdWithDetails(userId);
		Map<Long, List<ItemAnswer>> answersByItem = loadAnswersByItem(items);
		return items.stream()
				.map(item -> FinderItemResponse.from(item, answersByItem.getOrDefault(item.getId(), List.of()).size()))
				.toList();
	}

	@Transactional
	public FinderItemResponse cancelByFinder(AuthUser currentUser, Long itemId) {
		Item item = findItemOrThrow(itemId);
		if (!item.getFinder().getId().equals(currentUser.id())) {
			throw new ForbiddenActionException("You can only cancel your own found item");
		}
		if (item.getStatus() != ItemStatus.PENDING_DROP) {
			throw new RuleViolationException("You can only cancel an item while it is PENDING_DROP");
		}
		item.getStatus().assertCanTransitionTo(ItemStatus.CANCELLED);

		ItemStatus previousStatus = item.getStatus();
		item.setStatus(ItemStatus.CANCELLED);
		item.setClosedAt(Instant.now());

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("previousStatus", previousStatus.name());
		details.put("newStatus", item.getStatus().name());
		auditService.log(currentUser.id(), "ITEM_CANCELLED_BY_FINDER", "ITEM", item.getId(), details);

		int questionCount = itemAnswerRepository.findByItemIdWithTemplate(item.getId()).size();
		return FinderItemResponse.from(item, questionCount);
	}

	@Transactional(readOnly = true)
	public List<StaffItemResponse> listDeskItems(AuthUser staff, ItemStatus status) {
		Long staffDeskId = requireStaffDeskId(staff);
		List<Item> items = status != null
				? itemRepository.findByDeskIdAndStatusWithDetails(staffDeskId, status)
				: itemRepository.findByDeskIdWithDetails(staffDeskId);
		Map<Long, List<ItemAnswer>> answersByItem = loadAnswersByItem(items);
		return items.stream()
				.map(item -> StaffItemResponse.from(
						item,
						answersByItem.getOrDefault(item.getId(), List.of()).stream()
								.map(ItemAnswerResponse::from)
								.toList()))
				.toList();
	}

	@Transactional
	public StaffItemResponse receiveItem(AuthUser staff, Long itemId) {
		Item item = findItemOrThrow(itemId);
		requireSameDesk(staff, item);

		if (item.getStatus() != ItemStatus.PENDING_DROP) {
			throw new ConflictException("Only PENDING_DROP items can be received");
		}
		item.getStatus().assertCanTransitionTo(ItemStatus.OPEN, "Only PENDING_DROP items can be received");
		if (item.getCategory().isRequiresPublicPhoto() && item.getPublicPhotoUrl() == null) {
			throw new RuleViolationException("A public photo must be uploaded before receiving this item");
		}

		User staffUser = userRepository.getReferenceById(staff.id());
		ItemStatus previousStatus = item.getStatus();
		item.setStatus(ItemStatus.OPEN);
		item.setReceivedBy(staffUser);
		item.setReceivedAt(Instant.now());

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("previousStatus", previousStatus.name());
		details.put("newStatus", item.getStatus().name());
		details.put("deskId", item.getDesk().getId());
		auditService.log(staff.id(), "ITEM_RECEIVED", "ITEM", item.getId(), details);

		if (item.getCategory().isIdCard() && item.getIdCardRegNo() != null) {
			userRepository.findByRegNoIgnoreCase(item.getIdCardRegNo()).ifPresent(owner -> {
				String deskName = item.getDesk().getName();
				String body = "Hello " + owner.getFullName() + ",\n\n"
						+ "Your ID card was found and is held at " + deskName + ".\n"
						+ "Please collect it from " + deskName + ".\n";
				emailService.sendEmail(owner.getEmail(), "Your ID card was found", body);
			});
		}

		return toStaffResponse(item);
	}

	@Transactional
	public StaffItemResponse cancelByStaff(AuthUser staff, Long itemId, CancelItemRequest request) {
		Item item = findItemOrThrow(itemId);
		requireSameDesk(staff, item);

		item.getStatus().assertCanTransitionTo(
				ItemStatus.CANCELLED,
				"Only PENDING_DROP or OPEN items can be cancelled by staff");

		ItemStatus previousStatus = item.getStatus();
		Instant now = Instant.now();
		item.setStatus(ItemStatus.CANCELLED);
		item.setClosedAt(now);

		List<Claim> pendingClaims = claimRepository.findByItemIdAndStatus(item.getId(), ClaimStatus.PENDING);
		User staffUser = userRepository.getReferenceById(staff.id());
		for (Claim claim : pendingClaims) {
			claim.getStatus().assertCanTransitionTo(ClaimStatus.NOT_SELECTED);
			claim.setStatus(ClaimStatus.NOT_SELECTED);
			claim.setDecidedBy(staffUser);
			claim.setDecidedAt(now);

			Map<String, Object> claimDetails = new LinkedHashMap<>();
			claimDetails.put("itemId", item.getId());
			claimDetails.put("reason", "ITEM_CANCELLED");
			auditService.log(staff.id(), "CLAIM_NOT_SELECTED", "CLAIM", claim.getId(), claimDetails);
		}

		String reason = request != null ? normalizeOptional(request.reason()) : null;
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("previousStatus", previousStatus.name());
		details.put("newStatus", item.getStatus().name());
		details.put("reason", reason);
		details.put("claimsNotSelected", pendingClaims.size());
		auditService.log(staff.id(), "ITEM_CANCELLED_BY_STAFF", "ITEM", item.getId(), details);

		return toStaffResponse(item);
	}

	@Transactional
	public StaffItemResponse transferItem(AuthUser staff, Long itemId, TransferItemRequest request) {
		Item item = findItemOrThrow(itemId);
		requireSameDesk(staff, item);

		if (item.getStatus() == ItemStatus.CLAIM_ACCEPTED) {
			throw new ConflictException("Items with an accepted claim cannot be transferred");
		}
		if (item.getStatus() != ItemStatus.PENDING_DROP && item.getStatus() != ItemStatus.OPEN) {
			throw new RuleViolationException("Items in status " + item.getStatus() + " cannot be transferred");
		}

		Long fromDeskId = item.getDesk().getId();
		if (fromDeskId.equals(request.targetDeskId())) {
			throw new RuleViolationException("Target desk must be different from the current desk");
		}

		Desk targetDesk = deskRepository.findById(request.targetDeskId())
				.orElseThrow(() -> new NotFoundException("Target desk not found"));
		if (!targetDesk.isActive()) {
			throw new RuleViolationException("Cannot transfer item to an inactive desk");
		}

		item.setDesk(targetDesk);

		String reason = normalizeOptional(request.reason());
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("fromDeskId", fromDeskId);
		details.put("toDeskId", targetDesk.getId());
		details.put("reason", reason);
		auditService.log(staff.id(), "ITEM_TRANSFERRED", "ITEM", item.getId(), details);

		return toStaffResponse(item);
	}

	private void validateCategoryRules(
			Category category,
			String idCardRegNo,
			List<ItemAnswerRequest> answers) {
		if (category.isIdCard()) {
			if (idCardRegNo == null) {
				throw new RuleViolationException("idCardRegNo is required for ID card items");
			}
			if (!answers.isEmpty()) {
				throw new RuleViolationException("ID card items must not include verification questions");
			}
			return;
		}

		if (idCardRegNo != null) {
			throw new RuleViolationException("idCardRegNo is only allowed for ID card items");
		}
		if (category.getRiskLevel() == RiskLevel.LOW && !answers.isEmpty()) {
			throw new RuleViolationException("LOW risk items must not include verification questions");
		}
		if (answers.size() < category.getMinQuestions()) {
			throw new RuleViolationException(
					category.getName() + " requires at least " + category.getMinQuestions() + " verification questions");
		}
	}

	private List<ItemAnswer> buildItemAnswers(
			Item item,
			Category category,
			List<ItemAnswerRequest> answerRequests) {
		List<ItemAnswer> result = new ArrayList<>();
		int hardToGuessCount = 0;

		for (ItemAnswerRequest req : answerRequests) {
			String customText = normalizeOptional(req.customQuestionText());
			boolean hasTemplate = req.templateId() != null;
			boolean hasCustom = customText != null;
			if (hasTemplate == hasCustom) {
				throw new RuleViolationException("Each answer must specify either templateId or customQuestionText");
			}

			String answerText = req.answerText().trim();
			if (hasTemplate) {
				QuestionTemplate template = questionTemplateRepository.findById(req.templateId())
						.orElseThrow(() -> new RuleViolationException("Unknown question template: " + req.templateId()));
				if (!template.isActive() || !template.getCategory().getId().equals(category.getId())) {
					throw new RuleViolationException("Question template does not belong to this category");
				}
				if (template.isHardToGuess()) {
					hardToGuessCount++;
				}
				result.add(new ItemAnswer(item, template, null, template.isHardToGuess(), answerText));
			} else {
				boolean hardToGuess = Boolean.TRUE.equals(req.hardToGuess());
				if (hardToGuess) {
					hardToGuessCount++;
				}
				result.add(new ItemAnswer(item, null, customText, hardToGuess, answerText));
			}
		}

		if (category.getRiskLevel() == RiskLevel.HIGH && !category.isIdCard() && hardToGuessCount < 1) {
			throw new RuleViolationException("HIGH risk items require at least 1 hard-to-guess question");
		}
		return result;
	}

	private byte[] validateAndReadPhoto(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new RuleViolationException("Photo file is required");
		}
		if (file.getSize() > MAX_PHOTO_BYTES) {
			throw new RuleViolationException("Uploaded photo must not exceed 5 MB");
		}
		String contentType = file.getContentType();
		if (contentType == null || !ALLOWED_PHOTO_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
			throw new RuleViolationException("Only jpeg, png, and webp images are allowed");
		}
		byte[] bytes;
		try {
			bytes = file.getBytes();
		} catch (IOException ex) {
			throw new IllegalStateException("Could not read uploaded photo", ex);
		}
		if (!matchesImageSignature(bytes, contentType.toLowerCase(Locale.ROOT))) {
			throw new RuleViolationException("File content does not match an allowed image format");
		}
		return bytes;
	}

	private boolean matchesImageSignature(byte[] bytes, String contentType) {
		return switch (contentType) {
			case "image/jpeg" -> bytes.length >= 3
					&& (bytes[0] & 0xFF) == 0xFF
					&& (bytes[1] & 0xFF) == 0xD8
					&& (bytes[2] & 0xFF) == 0xFF;
			case "image/png" -> bytes.length >= 8
					&& (bytes[0] & 0xFF) == 0x89
					&& bytes[1] == 0x50
					&& bytes[2] == 0x4E
					&& bytes[3] == 0x47
					&& bytes[4] == 0x0D
					&& bytes[5] == 0x0A
					&& bytes[6] == 0x1A
					&& bytes[7] == 0x0A;
			case "image/webp" -> bytes.length >= 12
					&& bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
					&& bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
			default -> false;
		};
	}

	private Item findItemOrThrow(Long itemId) {
		return itemRepository.findByIdWithDetails(itemId)
				.orElseThrow(() -> new NotFoundException("Item not found"));
	}

	private Long requireStaffDeskId(AuthUser staff) {
		if (staff.role() != Role.DESK_STAFF || staff.deskId() == null) {
			throw new ForbiddenActionException("Only assigned desk staff can perform this action");
		}
		return staff.deskId();
	}

	private void requireSameDesk(AuthUser staff, Item item) {
		Long staffDeskId = requireStaffDeskId(staff);
		if (!item.getDesk().getId().equals(staffDeskId)) {
			throw new ForbiddenActionException("You can only access items assigned to your own desk");
		}
	}

	private Map<Long, List<ItemAnswer>> loadAnswersByItem(List<Item> items) {
		if (items.isEmpty()) {
			return Map.of();
		}
		List<Long> itemIds = items.stream().map(Item::getId).toList();
		Map<Long, List<ItemAnswer>> result = new LinkedHashMap<>();
		for (ItemAnswer answer : itemAnswerRepository.findByItemIdInWithTemplate(itemIds)) {
			result.computeIfAbsent(answer.getItem().getId(), ignored -> new ArrayList<>()).add(answer);
		}
		return result;
	}

	private StaffItemResponse toStaffResponse(Item item) {
		List<ItemAnswerResponse> answers = itemAnswerRepository.findByItemIdWithTemplate(item.getId()).stream()
				.map(ItemAnswerResponse::from)
				.toList();
		return StaffItemResponse.from(item, answers);
	}

	private String escapeLike(String value) {
		return value
				.replace("\\", "\\\\")
				.replace("%", "\\%")
				.replace("_", "\\_");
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
}
