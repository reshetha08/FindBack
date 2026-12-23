package com.findback.category;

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
@Table(name = "question_templates")
public class QuestionTemplate {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "category_id", nullable = false)
	private Category category;

	@Column(name = "question_text", nullable = false, length = 300)
	private String questionText;

	@Column(name = "hard_to_guess", nullable = false)
	private boolean hardToGuess;

	@Column(nullable = false)
	private boolean active = true;

	protected QuestionTemplate() {
	}

	public QuestionTemplate(Category category, String questionText, boolean hardToGuess) {
		this.category = category;
		this.questionText = questionText;
		this.hardToGuess = hardToGuess;
		this.active = true;
	}

	public Long getId() {
		return id;
	}

	public Category getCategory() {
		return category;
	}

	public String getQuestionText() {
		return questionText;
	}

	public boolean isHardToGuess() {
		return hardToGuess;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}
}
