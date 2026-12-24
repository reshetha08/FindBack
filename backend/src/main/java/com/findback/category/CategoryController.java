package com.findback.category;

import com.findback.category.dto.CategoryResponse;
import com.findback.category.dto.QuestionTemplateResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {

	private final CategoryRepository categoryRepository;
	private final QuestionTemplateRepository questionTemplateRepository;

	public CategoryController(
			CategoryRepository categoryRepository,
			QuestionTemplateRepository questionTemplateRepository) {
		this.categoryRepository = categoryRepository;
		this.questionTemplateRepository = questionTemplateRepository;
	}

	@GetMapping
	@Transactional(readOnly = true)
	public List<CategoryResponse> listCategories() {
		List<Category> categories = categoryRepository.findAllByOrderByIdAsc();
		Map<Long, List<QuestionTemplateResponse>> templatesByCategory = new LinkedHashMap<>();
		for (QuestionTemplate template : questionTemplateRepository.findByActiveTrueOrderByIdAsc()) {
			Long categoryId = template.getCategory().getId();
			templatesByCategory
					.computeIfAbsent(categoryId, ignored -> new ArrayList<>())
					.add(QuestionTemplateResponse.from(template));
		}

		return categories.stream()
				.map(category -> CategoryResponse.from(
						category,
						templatesByCategory.getOrDefault(category.getId(), List.of())))
				.toList();
	}
}
