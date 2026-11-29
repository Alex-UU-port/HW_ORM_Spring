package com.example.demo.repository;

import com.example.demo.entity.Category;
import com.example.demo.entity.Course;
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
class CourseRepositoryTest {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldSaveCourseWithCategoryAndFindByCategoryId() {
        Category category = categoryRepository.save(new Category("Programming"));

        Course course = new Course("Java Basics", "Intro to Java");
        course.setCategory(category);
        courseRepository.save(course);

        List<Course> found = courseRepository.findByCategoryId(category.getId());
        assertThat(found).hasSize(1);
        assertThat(found.get(0).getTitle()).isEqualTo("Java Basics");
    }

    @Test
    void shouldThrowLazyInitializationExceptionForLazyManyToOne() {
        Category category = categoryRepository.save(new Category("Design"));
        Course course = new Course("UI/UX", "Design course");
        course.setCategory(category);
        Course saved = courseRepository.saveAndFlush(course);

        entityManager.clear();

        Course detached = courseRepository.findById(saved.getId()).orElseThrow();
        entityManager.clear();

        // @ManyToOne(LAZY) должен создать прокси и бросить исключение вне сессии
        assertThatThrownBy(() -> detached.getCategory().getName())
                .isInstanceOf(org.hibernate.LazyInitializationException.class);
    }

    @Test
    void shouldPreventDeletingCategoryWithCourses() {
        Category category = new Category("Marketing");
        categoryRepository.saveAndFlush(category);

        Course course = new Course("SEO", "Search engine optimization");
        course.setCategory(category);
        courseRepository.saveAndFlush(course);

        assertThatThrownBy(() -> {
            entityManager.createQuery("DELETE FROM Category c WHERE c.id = :id")
                    .setParameter("id", category.getId())
                    .executeUpdate();
            entityManager.flush();
        }).isInstanceOfAny(
                org.springframework.dao.DataIntegrityViolationException.class,
                org.hibernate.exception.ConstraintViolationException.class
        );
    }
}