package com.findback.item;

import com.findback.category.QuestionTemplate;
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
@Table(name = "item_answers")
public class ItemAnswer {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "item_id", nullable = false)
	private Item item;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "template_id")
	private QuestionTemplate template;

	@Column(name = "custom_question_text", length = 300)
	private String customQuestionText;

	@Column(name = "hard_to_guess", nullable = false)
	private boolean hardToGuess;

	@Column(name = "answer_text", nullable = false, length = 500)
	private String answerText;

	protected ItemAnswer() {
	}

	public ItemAnswer(
			Item item,
			QuestionTemplate template,
			String customQuestionText,
			boolean hardToGuess,
			String answerText) {
		this.item = item;
		this.template = template;
		this.customQuestionText = customQuestionText;
		this.hardToGuess = hardToGuess;
		this.answerText = answerText;
	}

	public Long getId() {
		return id;
	}

	public Item getItem() {
		return item;
	}

	public QuestionTemplate getTemplate() {
		return template;
	}

	public String getCustomQuestionText() {
		return customQuestionText;
	}

	public boolean isHardToGuess() {
		return hardToGuess;
	}

	public String getAnswerText() {
		return answerText;
	}

	public void setAnswerText(String answerText) {
		this.answerText = answerText;
	}
}
