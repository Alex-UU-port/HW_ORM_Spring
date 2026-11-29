package com.example.demo.service;

import com.example.demo.entity.Category;
import com.example.demo.entity.Course;
import com.example.demo.entity.Lesson;
import com.example.demo.entity.Module;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.CategoryRepository;
import com.example.demo.repository.CourseRepository;
import com.example.demo.repository.LessonRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class CourseServiceTest {

    @Autowired private CourseService courseService;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private LessonRepository lessonRepository;

    @Test
    void shouldCreateCourseWithModulesAndLessons() {
        Category category = categoryRepository.save(new Category("Programming"));

        Module module1 = new Module("Basics", 1);
        module1.addLesson(new Lesson("Intro", "Hello", 1));
        module1.addLesson(new Lesson("Variables", "Types", 2));

        Module module2 = new Module("OOP", 2);
        module2.addLesson(new Lesson("Classes", "Objects", 1));

        Course created = courseService.createCourse(
                "Java Course", "Full course", category.getId(), List.of(module1, module2));

        assertThat(created.getId()).isNotNull();
        assertThat(created.getModules()).hasSize(2);
        assertThat(lessonRepository.count()).isEqualTo(3);
    }

    @Test
    void shouldThrowWhenCategoryNotFound() {
        assertThatThrownBy(() ->
                courseService.createCourse("X", "Y", 9999L, List.of())
        ).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldLoadCourseWithModulesOutsideTransaction() {
        Category category = categoryRepository.save(new Category("Cat"));
        Course course = new Course("C1", "d");
        course.setCategory(category);
        course.addModule(new Module("M1", 1));
        course.addModule(new Module("M2", 2));
        Course saved = courseRepository.saveAndFlush(course);

        Course loaded = courseService.getCourseWithModules(saved.getId());
        assertThat(loaded.getModules()).hasSize(2);
    }

    @Test
    void shouldUpdateDescription() {
        Category category = categoryRepository.save(new Category("Cat2"));
        Course course = new Course("C2", "old");
        course.setCategory(category);
        Course saved = courseRepository.saveAndFlush(course);

        courseService.updateDescription(saved.getId(), "new description");

        Course reloaded = courseRepository.findById(saved.getId()).orElseThrow();
        assertThat(reloaded.getDescription()).isEqualTo("new description");
    }

    @Test
    void shouldCascadeDeleteCourse() {
        Category category = categoryRepository.save(new Category("Cat3"));
        Course course = new Course("C3", "d");
        course.setCategory(category);
        Module module = new Module("M", 1);
        module.addLesson(new Lesson("L", "c", 1));
        course.addModule(module);
        Course saved = courseRepository.saveAndFlush(course);

        Long courseId = saved.getId();
        courseService.deleteCourse(courseId);

        assertThat(courseRepository.findById(courseId)).isEmpty();
        assertThat(lessonRepository.count()).isZero();
    }
}