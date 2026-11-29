package com.example.demo.repository;

import com.example.demo.entity.*;
import com.example.demo.entity.Module;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AssignmentSubmissionTest {

    @Autowired private AssignmentRepository assignmentRepository;
    @Autowired private SubmissionRepository submissionRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private EntityManager entityManager;

    private Assignment newAssignment(String title) {
        Category category = categoryRepository.save(new Category("Cat-" + title));
        Course course = new Course("Course-" + title, "desc");
        course.setCategory(category);

        Module module = new Module("Module", 1);
        Lesson lesson = new Lesson("Lesson", "content", 1);
        module.addLesson(lesson);
        course.addModule(module);

        Assignment assignment = new Assignment(title, "Do it", 100);
        lesson.addAssignment(assignment);

        courseRepository.saveAndFlush(course);
        return assignment;
    }

    private User newStudent(String email) {
        return userRepository.save(new User("Student " + email, email, Role.STUDENT));
    }

    @Test
    void shouldSubmitAssignmentAndFindSubmissions() {
        Assignment assignment = newAssignment("HW1");
        User student = newStudent("a1@example.com");

        Submission submission = new Submission(student, "My answer");
        submission.setAssignment(assignment);
        submissionRepository.saveAndFlush(submission);

        List<Submission> byAssignment = submissionRepository.findByAssignmentId(assignment.getId());
        List<Submission> byStudent = submissionRepository.findByStudentId(student.getId());

        assertThat(byAssignment).hasSize(1);
        assertThat(byStudent).hasSize(1);
        assertThat(byAssignment.get(0).getScore()).isNull();
    }

    @Test
    void shouldRejectDuplicateSubmission() {
        Assignment assignment = newAssignment("HW2");
        User student = newStudent("a2@example.com");

        Submission s1 = new Submission(student, "first");
        s1.setAssignment(assignment);
        submissionRepository.saveAndFlush(s1);

        Submission s2 = new Submission(student, "second");
        s2.setAssignment(assignment);

        assertThatThrownBy(() -> submissionRepository.saveAndFlush(s2))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldGradeSubmission() {
        Assignment assignment = newAssignment("HW3");
        User student = newStudent("a3@example.com");

        Submission submission = new Submission(student, "answer");
        submission.setAssignment(assignment);
        submissionRepository.saveAndFlush(submission);

        submission.setScore(85);
        submission.setFeedback("Good job");
        submissionRepository.saveAndFlush(submission);

        Submission reloaded = submissionRepository.findById(submission.getId()).orElseThrow();
        assertThat(reloaded.getScore()).isEqualTo(85);
        assertThat(reloaded.getFeedback()).isEqualTo("Good job");
    }

    @Test
    void shouldThrowLazyInitializationExceptionForSubmissions() {
        Assignment assignment = newAssignment("HW4");
        User student = newStudent("a4@example.com");

        Submission submission = new Submission(student, "answer");
        submission.setAssignment(assignment);
        submissionRepository.saveAndFlush(submission);

        entityManager.clear();

        Assignment detached = assignmentRepository.findById(assignment.getId()).orElseThrow();
        entityManager.clear();

        assertThatThrownBy(() -> detached.getSubmissions().size())
                .isInstanceOf(org.hibernate.LazyInitializationException.class);
    }
}