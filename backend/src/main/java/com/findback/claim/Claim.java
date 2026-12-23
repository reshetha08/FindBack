package com.findback.claim;

import com.findback.item.Item;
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
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "claims")
public class Claim {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "item_id", nullable = false)
	private Item item;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "claimant_id", nullable = false)
	private User claimant;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ClaimStatus status = ClaimStatus.PENDING;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "decided_by")
	private User decidedBy;

	@Column(name = "decided_at")
	private Instant decidedAt;

	@Column(name = "accepted_at")
	private Instant acceptedAt;

	@Column(name = "reminder_sent_at")
	private Instant reminderSentAt;

	@Column(name = "decline_reason", length = 500)
	private String declineReason;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt = Instant.now();

	protected Claim() {
	}

	public Claim(Item item, User claimant) {
		this.item = item;
		this.claimant = claimant;
		this.status = ClaimStatus.PENDING;
		this.createdAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public Item getItem() {
		return item;
	}

	public User getClaimant() {
		return claimant;
	}

	public ClaimStatus getStatus() {
		return status;
	}

	public void setStatus(ClaimStatus status) {
		this.status = status;
	}

	public User getDecidedBy() {
		return decidedBy;
	}

	public void setDecidedBy(User decidedBy) {
		this.decidedBy = decidedBy;
	}

	public Instant getDecidedAt() {
		return decidedAt;
	}

	public void setDecidedAt(Instant decidedAt) {
		this.decidedAt = decidedAt;
	}

	public Instant getAcceptedAt() {
		return acceptedAt;
	}

	public void setAcceptedAt(Instant acceptedAt) {
		this.acceptedAt = acceptedAt;
	}

	public Instant getReminderSentAt() {
		return reminderSentAt;
	}

	public void setReminderSentAt(Instant reminderSentAt) {
		this.reminderSentAt = reminderSentAt;
	}

	public String getDeclineReason() {
		return declineReason;
	}

	public void setDeclineReason(String declineReason) {
		this.declineReason = declineReason;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
