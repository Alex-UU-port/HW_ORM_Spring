package com.example.demo.service;

import com.example.demo.entity.Assignment;
import com.example.demo.entity.Submission;
import com.example.demo.entity.User;
import com.example.demo.exception.DuplicateSubmissionException;
import com.example.demo.exception.InvalidScoreException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.AssignmentRepository;
import com.example.demo.repository.SubmissionRepository;
import com.example.demo.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final AssignmentRepository assignmentRepository;
    private final UserRepository userRepository;

    public SubmissionService(SubmissionRepository submissionRepository,
                             AssignmentRepository assignmentRepository,
                             UserRepository userRepository) {
        this.submissionRepository = submissionRepository;
        this.assignmentRepository = assignmentRepository;
        this.userRepository = userRepository;
    }

    /**
     * Студент сдаёт решение по заданию.
     * Проверяет: студент существует, задание существует, повторной сдачи нет.
     */
    @Transactional
    public Submission submit(Long studentId, Long assignmentId, String content) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found: " + studentId));

        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Assignment not found: " + assignmentId));

        if (submissionRepository.existsByStudentIdAndAssignmentId(studentId, assignmentId)) {
            throw new DuplicateSubmissionException(
                    "Student " + studentId + " already submitted assignment " + assignmentId);
        }

        Submission submission = new Submission(student, content);
        submission.setAssignment(assignment);
        return submissionRepository.save(submission);
    }

    /**
     * Преподаватель выставляет оценку.
     * Проверяет, что score не превышает maxScore задания.
     */
    @Transactional
    public Submission grade(Long submissionId, Integer score, String feedback) {
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Submission not found: " + submissionId));

        Integer maxScore = submission.getAssignment().getMaxScore();
        if (score < 0 || score > maxScore) {
            throw new InvalidScoreException(
                    "Score " + score + " is out of range [0, " + maxScore + "]");
        }

        submission.setScore(score);
        submission.setFeedback(feedback);
        return submission;
    }

    public List<Submission> findByAssignment(Long assignmentId) {
        if (!assignmentRepository.existsById(assignmentId)) {
            throw new ResourceNotFoundException("Assignment not found: " + assignmentId);
        }
        return submissionRepository.findByAssignmentId(assignmentId);
    }

    public List<Submission> findByStudent(Long studentId) {
        if (!userRepository.existsById(studentId)) {
            throw new ResourceNotFoundException("User not found: " + studentId);
        }
        return submissionRepository.findByStudentId(studentId);
    }
}