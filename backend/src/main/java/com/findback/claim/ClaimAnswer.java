package com.findback.claim;

import com.findback.item.ItemAnswer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "claim_answers")
public class ClaimAnswer {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "claim_id", nullable = false)
	private Claim claim;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "item_answer_id", nullable = false)
	private ItemAnswer itemAnswer;

	@Column(name = "answer_text", nullable = false, length = 500)
	private String answerText;

	protected ClaimAnswer() {
	}

	public ClaimAnswer(Claim claim, ItemAnswer itemAnswer, String answerText) {
		this.claim = claim;
		this.itemAnswer = itemAnswer;
		this.answerText = answerText;
	}

	public Long getId() {
		return id;
	}

	public Claim getClaim() {
		return claim;
	}

	public ItemAnswer getItemAnswer() {
		return itemAnswer;
	}

	public String getAnswerText() {
		return answerText;
	}
}
