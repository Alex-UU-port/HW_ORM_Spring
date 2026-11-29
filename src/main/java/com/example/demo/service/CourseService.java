package com.example.demo.service;

import com.example.demo.entity.Category;
import com.example.demo.entity.Course;
import com.example.demo.entity.Lesson;
import com.example.demo.entity.Module;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.CategoryRepository;
import com.example.demo.repository.CourseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CourseService {

    private final CourseRepository courseRepository;
    private final CategoryRepository categoryRepository;

    public CourseService(CourseRepository courseRepository,
                         CategoryRepository categoryRepository) {
        this.courseRepository = courseRepository;
        this.categoryRepository = categoryRepository;
    }

    /**
     * Создаёт курс с модулями и уроками одним вызовом.
     * Благодаря CascadeType.ALL на Course.modules и Module.lessons
     * всё дерево сохраняется одним save().
     */
    @Transactional
    public Course createCourse(String title, String description,
                               Long categoryId, List<Module> modules) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Category not found: " + categoryId));

        Course course = new Course(title, description);
        course.setCategory(category);

        if (modules != null) {
            for (Module module : modules) {
                course.addModule(module);
            }
        }

        return courseRepository.save(course);
    }

    /**
     * Возвращает курс с загруженными модулями (JOIN FETCH).
     * Используется, когда модули нужны за пределами транзакции.
     */
    public Course getCourseWithModules(Long courseId) {
        return courseRepository.findWithModulesById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Course not found: " + courseId));
    }

    /**
     * Возвращает курс с модулями и уроками (двухуровневый JOIN FETCH).
     */
    public Course getCourseWithModulesAndLessons(Long courseId) {
        return courseRepository.findWithModulesAndLessonsById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Course not found: " + courseId));
    }

    public List<Course> findAll() {
        return courseRepository.findAll();
    }

    /**
     * Обновляет описание курса.
     */
    @Transactional
    public Course updateDescription(Long courseId, String newDescription) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Course not found: " + courseId));
        course.setDescription(newDescription);
        return course;
    }

    /**
     * Удаляет курс. Благодаря CascadeType.ALL + orphanRemoval
     * каскадно удаляются модули и уроки.
     */
    @Transactional
    public void deleteCourse(Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Course not found: " + courseId));
        courseRepository.delete(course);
    }

    /**
     * Добавляет модуль к существующему курсу.
     */
    @Transactional
    public Course addModule(Long courseId, String moduleTitle, int orderIndex) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Course not found: " + courseId));
        Module module = new Module(moduleTitle, orderIndex);
        course.addModule(module);
        return course;
    }

    /**
     * Добавляет урок к модулю (демонстрация работы с вложенной коллекцией).
     * Здесь важно: course.getModules() ленивая, но внутри транзакции.
     */
    @Transactional
    public void addLesson(Long courseId, int moduleOrderIndex,
                          String lessonTitle, String content, int lessonOrderIndex) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Course not found: " + courseId));

        Module module = course.getModules().stream()
                .filter(m -> m.getOrderIndex() == moduleOrderIndex)
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Module with orderIndex " + moduleOrderIndex + " not found"));

        Lesson lesson = new Lesson(lessonTitle, content, lessonOrderIndex);
        module.addLesson(lesson);
    }
}