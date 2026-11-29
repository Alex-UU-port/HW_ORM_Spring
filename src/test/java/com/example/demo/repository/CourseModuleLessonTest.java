package com.example.demo.repository;

import com.example.demo.entity.Category;
import com.example.demo.entity.Course;
import com.example.demo.entity.Lesson;
import com.example.demo.entity.Module;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import com.example.demo.entity.Module;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CourseModuleLessonTest {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ModuleRepository moduleRepository;

    @Autowired
    private LessonRepository lessonRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldCascadePersistCourseModulesAndLessons() {
        Category category = categoryRepository.save(new Category("Programming"));

        Course course = new Course("Java Full Course", "From zero to hero");
        course.setCategory(category);

        Module module1 = new Module("Basics", 1);
        Lesson lesson1 = new Lesson("Intro", "Hello world", 1);
        Lesson lesson2 = new Lesson("Variables", "Types and variables", 2);
        module1.addLesson(lesson1);
        module1.addLesson(lesson2);

        Module module2 = new Module("OOP", 2);
        Lesson lesson3 = new Lesson("Classes", "Classes and objects", 1);
        module2.addLesson(lesson3);

        course.addModule(module1);
        course.addModule(module2);

        Course saved = courseRepository.saveAndFlush(course);

        // Всё сохранено одним save() благодаря CascadeType.ALL
        assertThat(saved.getId()).isNotNull();
        assertThat(moduleRepository.findByCourseIdOrderByOrderIndexAsc(saved.getId())).hasSize(2);
        assertThat(lessonRepository.count()).isEqualTo(3);
    }

    @Test
    void shouldThrowLazyInitializationExceptionForModulesCollection() {
        Category category = categoryRepository.save(new Category("Design"));
        Course course = new Course("UI/UX", "Design course");
        course.setCategory(category);
        Module module = new Module("Intro", 1);
        course.addModule(module);

        Course saved = courseRepository.saveAndFlush(course);
        entityManager.clear();

        Course detached = courseRepository.findById(saved.getId()).orElseThrow();
        entityManager.clear();

        // Коллекция @OneToMany(LAZY) — прокси создаётся всегда, исключение гарантировано
        assertThatThrownBy(() -> detached.getModules().size())
                .isInstanceOf(org.hibernate.LazyInitializationException.class);
    }

    @Test
    void shouldLoadModulesWithJoinFetch() {
        Category category = categoryRepository.save(new Category("Marketing"));
        Course course = new Course("SEO Course", "Search optimization");
        course.setCategory(category);
        course.addModule(new Module("Intro", 1));
        course.addModule(new Module("Advanced", 2));
        Course saved = courseRepository.saveAndFlush(course);

        entityManager.clear();

        // JOIN FETCH подтягивает модули сразу, без LazyInitializationException
        Course loaded = courseRepository.findWithModulesById(saved.getId()).orElseThrow();
        entityManager.clear();

        assertThat(loaded.getModules()).hasSize(2);
    }

    @Test
    void shouldLoadModulesAndLessonsWithTwoLevelJoinFetch() {
        Category category = categoryRepository.save(new Category("Data Science"));
        Course course = new Course("ML Course", "Machine learning");
        course.setCategory(category);

        Module module = new Module("Intro", 1);
        module.addLesson(new Lesson("What is ML", "Overview", 1));
        module.addLesson(new Lesson("Linear Regression", "Math", 2));
        course.addModule(module);

        Course saved = courseRepository.saveAndFlush(course);
        entityManager.clear();

        Course loaded = courseRepository.findWithModulesById(saved.getId()).orElseThrow();
// Инициализация уроков для каждого модуля
        for (Module m : loaded.getModules()) {
            m.getLessons().size(); // или Hibernate.initialize(m.getLessons());
        }
        entityManager.clear();

        assertThat(loaded.getModules().get(0).getLessons()).hasSize(2);
        assertThat(loaded.getModules()).hasSize(1);
    }

    @Test
    void shouldCascadeDeleteModulesAndLessonsWhenCourseDeleted() {
        Category category = categoryRepository.save(new Category("Temporary"));
        Course course = new Course("To Delete", "Will be removed");
        course.setCategory(category);
        Module module = new Module("Module", 1);
        module.addLesson(new Lesson("Lesson", "Content", 1));
        course.addModule(module);
        Course saved = courseRepository.saveAndFlush(course);

        Long courseId = saved.getId();
        Long moduleId = module.getId();

        courseRepository.delete(saved);
        courseRepository.flush();

        // Каскад удалил модули и уроки
        assertThat(moduleRepository.findById(moduleId)).isEmpty();
        assertThat(lessonRepository.count()).isZero();
    }
}