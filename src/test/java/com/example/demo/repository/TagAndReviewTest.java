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
class TagAndReviewTest {

    @Autowired private CourseRepository courseRepository;
    @Autowired private TagRepository tagRepository;
    @Autowired private CourseReviewRepository reviewRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private EntityManager entityManager;

    private Course newCourse(String title) {
        Category category = categoryRepository.save(new Category("Cat-" + title));
        Course course = new Course(title, "desc");
        course.setCategory(category);
        return courseRepository.saveAndFlush(course);
    }

    @Test
    void shouldAddTagsAndFindCoursesByTag() {
        Course course = newCourse("Java Course");
        Tag java = tagRepository.save(new Tag("Java"));
        Tag backend = tagRepository.save(new Tag("Backend"));

        course.addTag(java);
        course.addTag(backend);
        courseRepository.saveAndFlush(course);

        List<Course> found = courseRepository.findByTagsName("Java");
        assertThat(found).hasSize(1);
        assertThat(found.get(0).getTitle()).isEqualTo("Java Course");
    }

    @Test
    void shouldThrowLazyInitializationExceptionForCourseTags() {
        Course course = newCourse("Lazy Tag Course");
        Tag tag = tagRepository.save(new Tag("Lazy"));
        course.addTag(tag);
        courseRepository.saveAndFlush(course);

        entityManager.clear();
        Course detached = courseRepository.findById(course.getId()).orElseThrow();
        entityManager.clear();

        assertThatThrownBy(() -> detached.getTags().size())
                .isInstanceOf(org.hibernate.LazyInitializationException.class);
    }

    @Test
    void shouldCreateReviewAndFindByCourse() {
        Course course = newCourse("Reviewed Course");
        User student = userRepository.save(new User("Alice", "alice@example.com", Role.STUDENT));

        CourseReview review = new CourseReview(student, 5, "Great course!");
        course.addReview(review);
        courseRepository.saveAndFlush(course);

        List<CourseReview> reviews = reviewRepository.findByCourseId(course.getId());
        assertThat(reviews).hasSize(1);
        assertThat(reviews.get(0).getRating()).isEqualTo(5);
        assertThat(reviews.get(0).getComment()).isEqualTo("Great course!");
    }

    @Test
    void shouldRejectDuplicateReview() {
        Course course = newCourse("Dup Review Course");
        User student = userRepository.save(new User("Bob", "bob@example.com", Role.STUDENT));

        CourseReview r1 = new CourseReview(student, 4, "ok");
        course.addReview(r1);
        courseRepository.saveAndFlush(course);

        CourseReview r2 = new CourseReview(student, 5, "great");
        r2.setCourse(course);

        assertThatThrownBy(() -> reviewRepository.saveAndFlush(r2))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}