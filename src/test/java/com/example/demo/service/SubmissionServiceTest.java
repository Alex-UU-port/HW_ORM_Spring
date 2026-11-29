package com.example.demo.service;

import com.example.demo.entity.*;
import com.example.demo.exception.DuplicateSubmissionException;
import com.example.demo.exception.InvalidScoreException;
import com.example.demo.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import com.example.demo.entity.Module;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class SubmissionServiceTest {

    @Autowired private SubmissionService submissionService;
    @Autowired private SubmissionRepository submissionRepository;
    @Autowired private AssignmentRepository assignmentRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private UserRepository userRepository;

    private Assignment newAssignment(String title, int maxScore) {
        Category category = categoryRepository.save(new Category("Cat-" + title));
        Course course = new Course("Course-" + title, "desc");
        course.setCategory(category);
        Module module = new Module("M", 1);
        Lesson lesson = new Lesson("L", "c", 1);
        module.addLesson(lesson);
        course.addModule(module);
        Assignment assignment = new Assignment(title, "Do it", maxScore);
        lesson.addAssignment(assignment);
        courseRepository.saveAndFlush(course);
        return assignment;
    }

    private User newStudent(String email) {
        return userRepository.save(new User("Student", email, Role.STUDENT));
    }

    @Test
    void shouldSubmitAssignment() {
        Assignment assignment = newAssignment("HW1", 100);
        User student = newStudent("s1@example.com");

        Submission submission = submissionService.submit(
                student.getId(), assignment.getId(), "My answer");

        assertThat(submission.getId()).isNotNull();
        assertThat(submission.getScore()).isNull();

        List<Submission> byAssignment = submissionService.findByAssignment(assignment.getId());
        assertThat(byAssignment).hasSize(1);
    }

    @Test
    void shouldRejectDuplicateSubmission() {
        Assignment assignment = newAssignment("HW2", 100);
        User student = newStudent("s2@example.com");

        submissionService.submit(student.getId(), assignment.getId(), "first");

        assertThatThrownBy(() ->
                submissionService.submit(student.getId(), assignment.getId(), "second")
        ).isInstanceOf(DuplicateSubmissionException.class);
    }

    @Test
    void shouldGradeSubmission() {
        Assignment assignment = newAssignment("HW3", 100);
        User student = newStudent("s3@example.com");
        Submission submission = submissionService.submit(
                student.getId(), assignment.getId(), "answer");

        Submission graded = submissionService.grade(submission.getId(), 85, "Good job");

        assertThat(graded.getScore()).isEqualTo(85);
        assertThat(graded.getFeedback()).isEqualTo("Good job");
    }

    @Test
    void shouldRejectInvalidScore() {
        Assignment assignment = newAssignment("HW4", 100);
        User student = newStudent("s4@example.com");
        Submission submission = submissionService.submit(
                student.getId(), assignment.getId(), "answer");

        assertThatThrownBy(() ->
                submissionService.grade(submission.getId(), 150, "Too much")
        ).isInstanceOf(InvalidScoreException.class);
    }

    @Test
    void shouldFindSubmissionsByStudent() {
        Assignment a1 = newAssignment("HW5", 100);
        Assignment a2 = newAssignment("HW6", 50);
        User student = newStudent("s5@example.com");

        submissionService.submit(student.getId(), a1.getId(), "a1");
        submissionService.submit(student.getId(), a2.getId(), "a2");

        assertThat(submissionService.findByStudent(student.getId())).hasSize(2);
    }
}