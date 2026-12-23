package com.findback.item;

import com.findback.category.Category;
import com.findback.desk.Desk;
import com.findback.place.Place;
import com.findback.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "items")
public class Item {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "reference_code", nullable = false, unique = true, length = 20)
	private String referenceCode;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "finder_id", nullable = false)
	private User finder;

	@Column(name = "finder_note", length = 500)
	private String finderNote;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "category_id", nullable = false)
	private Category category;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "place_id", nullable = false)
	private Place place;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "desk_id", nullable = false)
	private Desk desk;

	@Column(name = "found_date", nullable = false)
	private LocalDate foundDate;

	@Column(name = "public_description", length = 500)
	private String publicDescription;

	@Column(name = "private_description", length = 1000)
	private String privateDescription;

	@Column(name = "public_photo_url", length = 500)
	private String publicPhotoUrl;

	@Column(name = "private_photo_url", length = 500)
	private String privatePhotoUrl;

	@Column(name = "id_card_reg_no", length = 50)
	private String idCardRegNo;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ItemStatus status = ItemStatus.PENDING_DROP;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "received_by")
	private User receivedBy;

	@Column(name = "received_at")
	private Instant receivedAt;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "returned_by")
	private User returnedBy;

	@Column(name = "returned_at")
	private Instant returnedAt;

	@Column(name = "closed_at")
	private Instant closedAt;

	@Column(name = "accepted_claim_id")
	private Long acceptedClaimId;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt = Instant.now();

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt = Instant.now();

	protected Item() {
	}

	public Item(
			String referenceCode,
			User finder,
			String finderNote,
			Category category,
			Place place,
			Desk desk,
			LocalDate foundDate,
			String publicDescription,
			String privateDescription,
			String idCardRegNo) {
		this.referenceCode = referenceCode;
		this.finder = finder;
		this.finderNote = finderNote;
		this.category = category;
		this.place = place;
		this.desk = desk;
		this.foundDate = foundDate;
		this.publicDescription = publicDescription;
		this.privateDescription = privateDescription;
		this.idCardRegNo = idCardRegNo;
		this.status = ItemStatus.PENDING_DROP;
		Instant now = Instant.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	@PreUpdate
	void onUpdate() {
		this.updatedAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public String getReferenceCode() {
		return referenceCode;
	}

	public User getFinder() {
		return finder;
	}

	public String getFinderNote() {
		return finderNote;
	}

	public void setFinderNote(String finderNote) {
		this.finderNote = finderNote;
	}

	public Category getCategory() {
		return category;
	}

	public Place getPlace() {
		return place;
	}

	public Desk getDesk() {
		return desk;
	}

	public void setDesk(Desk desk) {
		this.desk = desk;
	}

	public LocalDate getFoundDate() {
		return foundDate;
	}

	public String getPublicDescription() {
		return publicDescription;
	}

	public void setPublicDescription(String publicDescription) {
		this.publicDescription = publicDescription;
	}

	public String getPrivateDescription() {
		return privateDescription;
	}

	public void setPrivateDescription(String privateDescription) {
		this.privateDescription = privateDescription;
	}

	public String getPublicPhotoUrl() {
		return publicPhotoUrl;
	}

	public void setPublicPhotoUrl(String publicPhotoUrl) {
		this.publicPhotoUrl = publicPhotoUrl;
	}

	public String getPrivatePhotoUrl() {
		return privatePhotoUrl;
	}

	public void setPrivatePhotoUrl(String privatePhotoUrl) {
		this.privatePhotoUrl = privatePhotoUrl;
	}

	public String getIdCardRegNo() {
		return idCardRegNo;
	}

	public void setIdCardRegNo(String idCardRegNo) {
		this.idCardRegNo = idCardRegNo;
	}

	public ItemStatus getStatus() {
		return status;
	}

	public void setStatus(ItemStatus status) {
		this.status = status;
	}

	public User getReceivedBy() {
		return receivedBy;
	}

	public void setReceivedBy(User receivedBy) {
		this.receivedBy = receivedBy;
	}

	public Instant getReceivedAt() {
		return receivedAt;
	}

	public void setReceivedAt(Instant receivedAt) {
		this.receivedAt = receivedAt;
	}

	public User getReturnedBy() {
		return returnedBy;
	}

	public void setReturnedBy(User returnedBy) {
		this.returnedBy = returnedBy;
	}

	public Instant getReturnedAt() {
		return returnedAt;
	}

	public void setReturnedAt(Instant returnedAt) {
		this.returnedAt = returnedAt;
	}

	public Instant getClosedAt() {
		return closedAt;
	}

	public void setClosedAt(Instant closedAt) {
		this.closedAt = closedAt;
	}

	public Long getAcceptedClaimId() {
		return acceptedClaimId;
	}

	public void setAcceptedClaimId(Long acceptedClaimId) {
		this.acceptedClaimId = acceptedClaimId;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
