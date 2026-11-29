package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateCourseRequest(
        @NotBlank(message = "Title is required") String title,
        String description,
        @NotNull(message = "Category ID is required") Long categoryId
) {}