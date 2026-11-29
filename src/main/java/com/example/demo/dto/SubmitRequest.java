package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;

public record SubmitRequest(@NotBlank String content) {}