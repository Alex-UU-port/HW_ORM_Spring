package com.example.demo.service;

import com.example.demo.entity.*;
import com.example.demo.exception.DuplicateEnrollmentException;
import com.example.demo.repository.CategoryRepository;
import com.example.demo.repository.CourseRepository;
import com.example.demo.repository.EnrollmentRepository;
import com.example.demo.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class EnrollmentServiceTest {

    @Autowired private EnrollmentService enrollmentService;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private CategoryRepository categoryRepository;

    private User newStudent(String email) {
        return userRepository.save(new User("Student", email, Role.STUDENT));
    }

    private Course newCourse(String title) {
        Category category = categoryRepository.save(new Category("Cat-" + title));
        Course course = new Course(title, "desc");
        course.setCategory(category);
        return courseRepository.saveAndFlush(course);
    }

    @Test
    void shouldEnrollStudent() {
        User student = newStudent("e1@example.com");
        Course course = newCourse("Java");

        Enrollment enrollment = enrollmentService.enrollStudent(course.getId(), student.getId());

        assertThat(enrollment.getId()).isNotNull();
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
    }

    @Test
    void shouldRejectDuplicateEnrollment() {
        User student = newStudent("e2@example.com");
        Course course = newCourse("Python");

        enrollmentService.enrollStudent(course.getId(), student.getId());

        assertThatThrownBy(() ->
                enrollmentService.enrollStudent(course.getId(), student.getId())
        ).isInstanceOf(DuplicateEnrollmentException.class);
    }

    @Test
    void shouldFindStudentsByCourse() {
        User s1 = newStudent("e3@example.com");
        User s2 = newStudent("e4@example.com");
        Course course = newCourse("Go");

        enrollmentService.enrollStudent(course.getId(), s1.getId());
        enrollmentService.enrollStudent(course.getId(), s2.getId());

        List<User> students = enrollmentService.findStudentsByCourse(course.getId());
        assertThat(students).hasSize(2);
    }

    @Test
    void shouldFindCoursesByStudent() {
        User student = newStudent("e5@example.com");
        Course c1 = newCourse("Rust");
        Course c2 = newCourse("Kotlin");

        enrollmentService.enrollStudent(c1.getId(), student.getId());
        enrollmentService.enrollStudent(c2.getId(), student.getId());

        List<Course> courses = enrollmentService.findCoursesByStudent(student.getId());
        assertThat(courses).hasSize(2);
    }

    @Test
    void shouldUnenrollStudent() {
        User student = newStudent("e6@example.com");
        Course course = newCourse("Swift");

        enrollmentService.enrollStudent(course.getId(), student.getId());
        enrollmentService.unenrollStudent(course.getId(), student.getId());

        assertThat(enrollmentRepository
                .findByStudentIdAndCourseId(student.getId(), course.getId())).isEmpty();
    }

    @Test
    void shouldUpdateStatus() {
        User student = newStudent("e7@example.com");
        Course course = newCourse("Scala");

        Enrollment enrollment = enrollmentService.enrollStudent(course.getId(), student.getId());
        enrollmentService.updateStatus(enrollment.getId(), EnrollmentStatus.COMPLETED);

        Enrollment reloaded = enrollmentRepository.findById(enrollment.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(EnrollmentStatus.COMPLETED);
    }
}