package com.example.demo.config;

import com.example.demo.entity.*;
import com.example.demo.entity.Module;
import com.example.demo.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Profile("!test")
public class DataInitializer implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final TagRepository tagRepository;
    private final QuizRepository quizRepository;

    public DataInitializer(CategoryRepository categoryRepository,
                           UserRepository userRepository,
                           CourseRepository courseRepository,
                           TagRepository tagRepository,
                           QuizRepository quizRepository) {
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.tagRepository = tagRepository;
        this.quizRepository = quizRepository;
    }

    @Override
    public void run(String... args) {
        if (categoryRepository.count() > 0) {
            System.out.println(">>> Данные уже есть, инициализация пропущена.");
            return;
        }

        System.out.println(">>> Инициализация тестовых данных...");

        // 1. Категории
        Category programming = categoryRepository.save(new Category("Программирование"));
        Category databases = categoryRepository.save(new Category("Базы данных"));

        // 2. Пользователи
        User teacher = userRepository.save(
                new User("Иван Петров", "teacher@example.com", Role.TEACHER));
        User student = userRepository.save(
                new User("Анна Смирнова", "student@example.com", Role.STUDENT));

        // 3. Теги
        Tag javaTag = tagRepository.save(new Tag("Java"));
        Tag springTag = tagRepository.save(new Tag("Spring"));
        Tag sqlTag = tagRepository.save(new Tag("SQL"));

        // 4. Курс «Основы Java» с модулями, уроками, тегами и тестом
        Course javaCourse = new Course("Основы Java", "Введение в язык Java и ООП");
        javaCourse.setCategory(programming);
        javaCourse.setTeacher(teacher);
        javaCourse.addTag(javaTag);
        javaCourse.addTag(springTag);

        Module module1 = new Module("Введение в Java", 1);
        Lesson lesson1 = new Lesson("Что такое Java?",
                "Java — объектно-ориентированный язык программирования.", 1);
        Lesson lesson2 = new Lesson("Установка JDK",
                "Скачайте JDK 17+ и настройте переменные окружения.", 2);
        module1.addLesson(lesson1);
        module1.addLesson(lesson2);
        javaCourse.addModule(module1);

        Module module2 = new Module("Основы ООП", 2);
        Lesson lesson3 = new Lesson("Классы и объекты",
                "Класс — шаблон, объект — экземпляр класса.", 1);
        module2.addLesson(lesson3);
        javaCourse.addModule(module2);

        // Тест к первому модулю: один модуль — один тест
        Quiz quiz = new Quiz("Тест по модулю «Введение в Java»", 15);
        module1.setQuiz(quiz);

        Question q1 = new Question("Что такое JVM?", QuestionType.SINGLE_CHOICE, 1);
        q1.addOption(new AnswerOption("Виртуальная машина Java", true));
        q1.addOption(new AnswerOption("Редактор кода", false));
        q1.addOption(new AnswerOption("База данных", false));

        Question q2 = new Question("Какой тип данных хранит целые числа?",
                QuestionType.SINGLE_CHOICE, 2);
        q2.addOption(new AnswerOption("String", false));
        q2.addOption(new AnswerOption("int", true));
        q2.addOption(new AnswerOption("boolean", false));

        Question q3 = new Question("Что означает ООП?",
                QuestionType.SINGLE_CHOICE, 3);
        q3.addOption(new AnswerOption("Объектно-ориентированное программирование", true));
        q3.addOption(new AnswerOption("Общая операционная платформа", false));

        quiz.addQuestion(q1);
        quiz.addQuestion(q2);
        quiz.addQuestion(q3);

        courseRepository.save(javaCourse);

        // 5. Курс «Базы данных» — без модулей, для разнообразия
        Course dbCourse = new Course("Базы данных",
                "Реляционные СУБД и язык SQL");
        dbCourse.setCategory(databases);
        dbCourse.setTeacher(teacher);
        dbCourse.addTag(sqlTag);
        courseRepository.save(dbCourse);

        System.out.println(">>> Тестовые данные успешно созданы.");
        System.out.println(">>> Преподаватель: teacher@example.com");
        System.out.println(">>> Студент: student@example.com");
    }
}