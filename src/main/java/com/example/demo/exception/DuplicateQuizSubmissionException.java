package com.example.demo.exception;

public class DuplicateQuizSubmissionException extends RuntimeException {
    public DuplicateQuizSubmissionException(String message) {
        super(message);
    }
}