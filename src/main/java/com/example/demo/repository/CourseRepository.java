package com.example.demo.repository;

import com.example.demo.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {

    List<Course> findByCategoryId(Long categoryId);
    List<Course> findByTeacherId(Long teacherId);
    List<Course> findByTagsName(String tagName);

    // JOIN FETCH — способ обойти LazyInitializationException для modules
    @Query("SELECT DISTINCT c FROM Course c LEFT JOIN FETCH c.modules WHERE c.id = :id")
    Optional<Course> findWithModulesById(@Param("id") Long id);

    @Query("SELECT DISTINCT m FROM Module m LEFT JOIN FETCH m.lessons WHERE m.course.id = :courseId")
    List<Module> findModulesWithLessonsByCourseId(@Param("courseId") Long courseId);

    // Двухуровневый JOIN FETCH: курс + модули + уроки
    @Query("SELECT DISTINCT c FROM Course c " +
            "LEFT JOIN FETCH c.modules m " +
            "LEFT JOIN FETCH m.lessons " +
            "WHERE c.id = :id")
    Optional<Course> findWithModulesAndLessonsById(@Param("id") Long id);
}