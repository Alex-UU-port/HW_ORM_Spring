package com.example.demo.dto;

import com.example.demo.entity.Course;

public record CourseResponse(
        Long id,
        String title,
        String description,
        String categoryName
) {
    public static CourseResponse from(Course course) {
        return new CourseResponse(
                course.getId(),
                course.getTitle(),
                course.getDescription(),
                course.getCategory() != null ? course.getCategory().getName() : null
        );
    }
}