# Учебная платформа (Learning Platform)

Учебное веб-приложение на Spring Boot для управления курсами, записи студентов, сдачи домашних заданий и прохождения тестов. Проект демонстрирует полноценную ORM-модель с 15 сущностями, все типы связей (1-1, 1-M, M-M), ленивую загрузку с демонстрацией LazyInitializationException, сервисный слой с бизнес-логикой и REST API с документацией Swagger.

## Стек технологий

- Java 17+
- Spring Boot 4.2.0 (Spring Web MVC, Spring Data JPA)
- Hibernate ORM 7.4.x
- PostgreSQL 17
- Gradle (Kotlin DSL)
- springdoc-openapi 3.2.0 (Swagger UI)
- JUnit 5 + AssertJ + MockMvc

## Запуск проекта

### Вариант A. Одной командой (Docker) — рекомендуется

Нужны только Docker и Docker Compose. Сборка и запуск приложения и PostgreSQL:

    cp .env.example .env
    docker compose up -d --build

Перед запуском откройте `.env` и задайте свой пароль в `DB_PASSWORD` (в `.env.example` стоит заглушка `change-me`). Файл `.env` не попадает в git.

После старта (около минуты на первую сборку):

- приложение: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- PostgreSQL с хоста: `localhost:5433` (логин и пароль из `.env`)

Docker сам создаёт базы `learning_platform` (для приложения) и `learning_platform_test` (для тестов) и заполняет `learning_platform` тестовыми данными.

Остановить: `docker compose down`. Чтобы удалить данные БД: `docker compose down -v`.

### Вариант B. Локально (без Docker)

Нужен PostgreSQL 17 на порту 5432. Значения берутся из `.env` (`DB_USERNAME`, `DB_PASSWORD`, при необходимости `DB_URL`):

    cp .env.example .env

Создайте базы:

    CREATE DATABASE learning_platform;
    CREATE DATABASE learning_platform_test;

#### Сборка и запуск

    ./gradlew clean build
    ./gradlew bootRun

Приложение будет доступно по адресу http://localhost:8080.

#### Тестовые данные

При первом запуске DataInitializer (профиль !test) автоматически создаёт:

- Категории: «Программирование», «Базы данных»
- Пользователи: teacher@example.com (Иван Петров, TEACHER), student@example.com (Анна Смирнова, STUDENT)
- Теги: Java, Spring, SQL
- Курсы: «Основы Java» (с модулями, уроками и тестом), «Базы данных»
- Тест: «Тест по модулю „Введение в Java“» с 3 вопросами и вариантами ответов

Если данные уже есть (categoryRepository.count() > 0), инициализация пропускается — повторный запуск не создаёт дубликатов.

## Документация API (Swagger UI)

После запуска интерактивная документация доступна по адресам:

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

Все эндпоинты описаны и доступны для тестирования прямо из браузера.

## Реализованная функциональность

### Модель данных (15 сущностей + 3 enum)

| Сущность | Ключевые связи | Примечание |
|----------|----------------|------------|
| User | 1-1 с Profile; 1-M с Enrollment, Submission, QuizSubmission, CourseReview | @Table(name = "users") — user зарезервировано в PostgreSQL |
| Profile | 1-1 с User | fetch = LAZY со стороны User |
| Category | 1-M с Course | |
| Course | M-1 с Category, User (teacher); 1-M с Module, Enrollment, CourseReview; M-M с Tag | CascadeType.ALL + orphanRemoval на modules |
| Module | M-1 с Course; 1-M с Lesson; 1-1 с Quiz | CascadeType.ALL + orphanRemoval на lessons |
| Lesson | M-1 с Module; 1-M с Assignment | |
| Enrollment | M-1 с User, Course | Unique constraint (student_id, course_id) |
| Assignment | M-1 с Lesson; 1-M с Submission | Поля dueDate, maxScore |
| Submission | M-1 с Assignment, User | Unique constraint (student_id, assignment_id) |
| Quiz | 1-1 с Module; 1-M с Question; 1-M с QuizSubmission | Unique constraint на module_id |
| Question | M-1 с Quiz; 1-M с AnswerOption | Enum QuestionType (SINGLE_CHOICE / MULTIPLE_CHOICE) |
| AnswerOption | M-1 с Question | Поле isCorrect |
| QuizSubmission | M-1 с Quiz, User | Unique constraint (student_id, quiz_id) |
| Tag | M-M с Course через course_tag | Единственная прямая M-M без промежуточной сущности |
| CourseReview | M-1 с Course, User | Unique constraint (student_id, course_id); rating 1–5 |

Enum: Role (STUDENT/TEACHER/ADMIN), EnrollmentStatus (ACTIVE/COMPLETED/CANCELLED), QuestionType (SINGLE_CHOICE/MULTIPLE_CHOICE).

### Бизнес-логика (сервисный слой)

- CourseService: создание курса с модулями и уроками (каскад), обновление описания, каскадное удаление, загрузка курса с модулями через JOIN FETCH (getCourseWithModules, getCourseWithModulesAndLessons).
- EnrollmentService: запись студента на курс с проверкой дубликата (DuplicateEnrollmentException), отписка, поиск студентов по курсу и курсов по студенту (через репозиторий, не через ленивые коллекции), обновление статуса (ACTIVE → COMPLETED).
- SubmissionService: сдача задания с проверкой дубликата (DuplicateSubmissionException), оценка с валидацией 0 <= score <= maxScore (InvalidScoreException).
- QuizService: прохождение теста с подсчётом правильных ответов, проверка принадлежности выбранного варианта вопросу, защита от повторной попытки (DuplicateQuizSubmissionException).

Все изменяющие методы помечены @Transactional, чтение — @Transactional(readOnly = true) на уровне класса.

### Ленивая загрузка (LAZY)

Все коллекции и @ManyToOne по умолчанию используют FetchType.LAZY. В интеграционных тестах продемонстрировано возникновение LazyInitializationException при обращении к неинициализированным коллекциям вне транзакции:

- Course.modules (shouldThrowLazyInitializationExceptionForModulesCollection)
- Module.lessons (в тестах CourseModuleLessonTest)
- Course.enrollments (shouldThrowLazyInitializationExceptionForCourseEnrollments)
- Assignment.submissions (shouldThrowLazyInitializationExceptionForSubmissions)
- Quiz.questions (shouldThrowLazyInitializationExceptionForQuizQuestions)
- Course.tags (shouldThrowLazyInitializationExceptionForCourseTags)

Для обхода LAZY используется JOIN FETCH в репозиториях:

- CourseRepository.findWithModulesById — курс + модули одним запросом.
- CourseRepository.findWithModulesAndLessonsById — двухуровневый JOIN FETCH. В Hibernate при двух List-коллекциях возникает MultipleBagFetchException; в проекте это ограничение зафиксировано, для загрузки двух коллекций применяется двухэтапная загрузка или Set.

Особенность @OneToOne(mappedBy=...): для User.profile Hibernate не всегда создаёт прокси, поэтому демонстрация LAZY выполнена на @ManyToOne и @OneToMany, где поведение предсказуемо.

## REST API

| Метод | Путь | Описание |
|-------|------|----------|
| GET | /api/courses | Список всех курсов |
| GET | /api/courses/{id} | Курс с модулями |
| POST | /api/courses | Создать курс (title, description, categoryId) |
| DELETE | /api/courses/{id} | Удалить курс (каскадно) |
| POST | /api/courses/{courseId}/enrollments | Записать студента (studentId) |
| DELETE | /api/courses/{courseId}/enrollments/{studentId} | Отписать студента |
| GET | /api/assignments/{id}/submissions | Решения по заданию |
| POST | /api/assignments/{id}/submissions?studentId= | Сдать задание (content) |
| PATCH | /api/assignments/{id}/submissions/{submissionId}/grade | Оценить (score, feedback) |
| POST | /api/quizzes/{id}/submit | Пройти тест (studentId, answers: Map<questionId, optionId>) |
| GET | /api/quizzes/{id}/results | Результаты теста |

Обработка ошибок: GlobalExceptionHandler возвращает ProblemDetail (RFC 9457):

- 404 — ResourceNotFoundException (курс/студент/задание не найдены)
- 409 — DuplicateEnrollmentException, DuplicateSubmissionException, DuplicateQuizSubmissionException
- 400 — InvalidScoreException, MethodArgumentNotValidException (валидация DTO)

## Тестирование

    ./gradlew clean test

Тесты используют базу `learning_platform_test` (логин и пароль — из `.env`). При запуске через Docker она создаётся автоматически; при локальном запуске создайте её:

    CREATE DATABASE learning_platform_test;

Покрыто:

- Репозитории (@DataJpaTest + @AutoConfigureTestDatabase(replace = NONE)): CRUD, каскадное сохранение и удаление, unique constraints, FK-ограничения, LAZY.
- Сервисы (@SpringBootTest + @Transactional): создание курса с деревом модулей и уроков, запись на курс с дубликатом, сдача задания, оценка, прохождение теста.
- REST API (@SpringBootTest + @AutoConfigureMockMvc): создание курса, получение, 404, 400 при невалидном теле.

Все тесты используют реальный PostgreSQL (@AutoConfigureTestDatabase(replace = NONE)), что подтверждает корректность схемы, созданной Hibernate.

## Выполнение требований

| Требование | Реализация |
|------------|------------|
| Модель данных: 15+ сущностей, связи 1-1, 1-M, M-M | 15 сущностей и 3 enum, все типы связей (см. «Модель данных») |
| Репозитории и CRUD | Spring Data репозитории для ключевых сущностей; создание, чтение, обновление описания и удаление курса с каскадом |
| Запись на курс | Проверка дубликата, отписка, списки курсов студента и студентов курса |
| Тесты / викторины | Quiz, Question, AnswerOption, QuizSubmission; подсчёт результата, запрет повторной попытки, `GET /api/quizzes/{id}/results` |
| Валидация и обработка ошибок | Bean Validation, централизованная обработка через `@RestControllerAdvice`, ответы в формате ProblemDetail |
| Предзаполнение данными | DataInitializer (см. «Тестовые данные») |
| Unit- и интеграционные тесты | 50 тестов: сервисы, репозитории, REST API |
| Архитектура | Разделение на слои: entity, repository, service, web, dto, exception, config |
| Документация | README: установка, запуск, API, архитектура, тестирование |
| Swagger | springdoc-openapi, интерактивная документация на `/swagger-ui.html` |

## Структура проекта

    src/main/java/com/example/demo/
    ├── DemoApplication.java
    ├── entity/              # 15 JPA-сущностей + 3 enum
    ├── repository/          # Spring Data JPA репозитории
    ├── service/             # Бизнес-логика (Course, Enrollment, Submission, Quiz)
    ├── web/                 # REST-контроллеры + GlobalExceptionHandler
    ├── dto/                 # Request/Response записи (records)
    ├── exception/           # Бизнес-исключения
    └── config/              # DataInitializer (тестовые данные, профиль !test)
