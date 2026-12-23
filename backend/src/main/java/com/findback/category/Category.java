package com.findback.category;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "categories")
public class Category {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 100)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(name = "risk_level", nullable = false, length = 10)
	private RiskLevel riskLevel;

	@Column(name = "is_id_card", nullable = false)
	private boolean idCard;

	@Column(name = "min_questions", nullable = false)
	private int minQuestions;

	@Column(name = "requires_public_photo", nullable = false)
	private boolean requiresPublicPhoto;

	protected Category() {
	}

	public Category(String name, RiskLevel riskLevel, boolean idCard, int minQuestions, boolean requiresPublicPhoto) {
		this.name = name;
		this.riskLevel = riskLevel;
		this.idCard = idCard;
		this.minQuestions = minQuestions;
		this.requiresPublicPhoto = requiresPublicPhoto;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public RiskLevel getRiskLevel() {
		return riskLevel;
	}

	public boolean isIdCard() {
		return idCard;
	}

	public int getMinQuestions() {
		return minQuestions;
	}

	public boolean isRequiresPublicPhoto() {
		return requiresPublicPhoto;
	}
}
