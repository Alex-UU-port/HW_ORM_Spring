package com.example.demo.dto;

import jakarta.validation.constraints.NotNull;
import java.util.Map;

public record QuizAnswerRequest(
        @NotNull Long studentId,
        @NotNull Map<Long, Long> answers // questionId -> answerOptionId
) {}