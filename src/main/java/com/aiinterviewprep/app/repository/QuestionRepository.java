package com.aiinterviewprep.app.repository;

import com.aiinterviewprep.app.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findByCategoryIgnoreCase(String category);
}