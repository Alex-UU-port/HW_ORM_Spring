package com.example.demo.web;

import com.example.demo.dto.QuizAnswerRequest;
import com.example.demo.entity.QuizSubmission;
import com.example.demo.service.QuizService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/quizzes/{quizId}")
public class QuizController {

    private final QuizService quizService;

    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @PostMapping("/submit")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizSubmission takeQuiz(@PathVariable Long quizId,
                                   @Valid @RequestBody QuizAnswerRequest request) {
        return quizService.takeQuiz(request.studentId(), quizId, request.answers());
    }

    @GetMapping("/results")
    public List<QuizSubmission> results(@PathVariable Long quizId) {
        return quizService.findResultsByQuiz(quizId);
    }
}