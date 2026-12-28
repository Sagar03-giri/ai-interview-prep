package com.aiinterviewprep.app.controller;

import com.aiinterviewprep.app.dto.AnswerEvaluationRequest;
import com.aiinterviewprep.app.dto.DashboardSummaryResponse;
import com.aiinterviewprep.app.entity.InterviewSession;
import com.aiinterviewprep.app.entity.Question;
import com.aiinterviewprep.app.repository.QuestionRepository;
import com.aiinterviewprep.app.service.InterviewEvaluationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class InterviewApiController {

    private final QuestionRepository questionRepository;
    private final InterviewEvaluationService evaluationService;

    public InterviewApiController(QuestionRepository questionRepository,
                                  InterviewEvaluationService evaluationService) {
        this.questionRepository = questionRepository;
        this.evaluationService = evaluationService;
    }

    @GetMapping("/questions")
    public List<Question> getQuestions(@RequestParam(required = false) String category) {
        if (category == null || category.isBlank() || category.equalsIgnoreCase("All")) {
            return questionRepository.findAll();
        }
        return questionRepository.findByCategoryIgnoreCase(category.trim());
    }

    @PostMapping("/evaluate")
    public InterviewSession evaluateAnswer(@RequestBody AnswerEvaluationRequest request) {
        return evaluationService.evaluateAndSave(request);
    }

    @GetMapping("/sessions")
    public List<InterviewSession> getRecentSessions() {
        return evaluationService.getRecentSessions();
    }

    @GetMapping("/dashboard")
    public DashboardSummaryResponse getDashboardSummary() {
        return evaluationService.getDashboardSummary();
    }
}