package com.example.demo.web;

import com.example.demo.dto.GradeRequest;
import com.example.demo.dto.SubmitRequest;
import com.example.demo.entity.Submission;
import com.example.demo.service.SubmissionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/assignments/{assignmentId}/submissions")
public class SubmissionController {

    private final SubmissionService submissionService;

    public SubmissionController(SubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @GetMapping
    public List<Submission> findByAssignment(@PathVariable Long assignmentId) {
        return submissionService.findByAssignment(assignmentId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Submission submit(@PathVariable Long assignmentId,
                             @RequestParam Long studentId,
                             @Valid @RequestBody SubmitRequest request) {
        return submissionService.submit(studentId, assignmentId, request.content());
    }

    @PatchMapping("/{submissionId}/grade")
    public Submission grade(@PathVariable Long assignmentId,
                            @PathVariable Long submissionId,
                            @Valid @RequestBody GradeRequest request) {
        return submissionService.grade(submissionId, request.score(), request.feedback());
    }
}