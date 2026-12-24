package com.findback.category;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionTemplateRepository extends JpaRepository<QuestionTemplate, Long> {

	List<QuestionTemplate> findByActiveTrueOrderByIdAsc();
}
