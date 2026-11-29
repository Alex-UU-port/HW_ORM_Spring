package com.example.demo.repository;

import com.example.demo.entity.*;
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
class EnrollmentRepositoryTest {

    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private EntityManager entityManager;

    private User newStudent(String email) {
        return userRepository.save(new User("Student " + email, email, Role.STUDENT));
    }

    private Course newCourse(String title) {
        Category category = categoryRepository.save(new Category("Cat-" + title));
        Course course = new Course(title, "desc");
        course.setCategory(category);
        return courseRepository.save(course);
    }

    @Test
    void shouldEnrollStudentAndFindByCourseAndByStudent() {
        User student = newStudent("s1@example.com");
        Course course = newCourse("Java");

        Enrollment enrollment = new Enrollment(student, course);
        enrollmentRepository.saveAndFlush(enrollment);

        List<Enrollment> byCourse = enrollmentRepository.findByCourseId(course.getId());
        List<Enrollment> byStudent = enrollmentRepository.findByStudentId(student.getId());

        assertThat(byCourse).hasSize(1);
        assertThat(byStudent).hasSize(1);
        assertThat(byCourse.get(0).getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
    }

    @Test
    void shouldRejectDuplicateEnrollment() {
        User student = newStudent("s2@example.com");
        Course course = newCourse("Python");

        enrollmentRepository.saveAndFlush(new Enrollment(student, course));

        assertThatThrownBy(() -> {
            enrollmentRepository.saveAndFlush(new Enrollment(student, course));
        }).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldThrowLazyInitializationExceptionForCourseEnrollments() {
        User student = newStudent("s3@example.com");
        Course course = newCourse("Go");
        enrollmentRepository.saveAndFlush(new Enrollment(student, course));

        entityManager.clear();

        Course detached = courseRepository.findById(course.getId()).orElseThrow();
        entityManager.clear();

        assertThatThrownBy(() -> detached.getEnrollments().size())
                .isInstanceOf(org.hibernate.LazyInitializationException.class);
    }

    @Test
    void shouldDeleteEnrollmentWithoutDeletingStudentOrCourse() {
        User student = newStudent("s4@example.com");
        Course course = newCourse("Rust");
        Enrollment enrollment = enrollmentRepository.saveAndFlush(new Enrollment(student, course));

        Long studentId = student.getId();
        Long courseId = course.getId();
        Long enrollmentId = enrollment.getId();

        enrollmentRepository.delete(enrollment);
        enrollmentRepository.flush();

        assertThat(enrollmentRepository.findById(enrollmentId)).isEmpty();
        assertThat(userRepository.findById(studentId)).isPresent();
        assertThat(courseRepository.findById(courseId)).isPresent();
    }
}