package com.example.demo.repository;

import com.example.demo.entity.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import com.example.demo.entity.Module;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class QuizTest {

    @Autowired private QuizRepository quizRepository;
    @Autowired private QuizSubmissionRepository quizSubmissionRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private EntityManager entityManager;

    private Quiz newQuizWith3Questions(String title) {
        Category category = categoryRepository.save(new Category("Cat-" + title));
        Course course = new Course("Course-" + title, "desc");
        course.setCategory(category);
        Module module = new Module("Module", 1);
        course.addModule(module);
        courseRepository.saveAndFlush(course);

        Quiz quiz = new Quiz(title, 30);
        module.setQuiz(quiz);

        Question q1 = new Question("Q1", QuestionType.SINGLE_CHOICE, 1);
        q1.addOption(new AnswerOption("A", true));
        q1.addOption(new AnswerOption("B", false));
        q1.addOption(new AnswerOption("C", false));

        Question q2 = new Question("Q2", QuestionType.SINGLE_CHOICE, 2);
        q2.addOption(new AnswerOption("A", false));
        q2.addOption(new AnswerOption("B", true));

        Question q3 = new Question("Q3", QuestionType.SINGLE_CHOICE, 3);
        q3.addOption(new AnswerOption("A", true));
        q3.addOption(new AnswerOption("B", false));

        quiz.addQuestion(q1);
        quiz.addQuestion(q2);
        quiz.addQuestion(q3);

        quizRepository.saveAndFlush(quiz);
        return quiz;
    }

    @Test
    void shouldCascadePersistQuizWithQuestionsAndOptions() {
        Quiz quiz = newQuizWith3Questions("Java Quiz");

        assertThat(quiz.getId()).isNotNull();
        assertThat(quiz.getQuestions()).hasSize(3);
        assertThat(quiz.getQuestions().get(0).getOptions()).hasSize(3);
    }

    @Test
    void shouldScoreQuizCorrectly() {
        Quiz quiz = newQuizWith3Questions("Scoring Quiz");
        User student = userRepository.save(new User("Alice", "alice@example.com", Role.STUDENT));

        // Симулируем ответы: на все вопросы выбираем правильный (score = 3)
        int correct = 0;
        for (Question q : quiz.getQuestions()) {
            for (AnswerOption o : q.getOptions()) {
                if (Boolean.TRUE.equals(o.getIsCorrect())) {
                    correct++;
                    break;
                }
            }
        }

        QuizSubmission submission = new QuizSubmission(quiz, student, correct);
        quizSubmissionRepository.saveAndFlush(submission);

        QuizSubmission found = quizSubmissionRepository
                .findByStudentIdAndQuizId(student.getId(), quiz.getId()).orElseThrow();
        assertThat(found.getScore()).isEqualTo(3);
    }

    @Test
    void shouldRejectDuplicateQuizSubmission() {
        Quiz quiz = newQuizWith3Questions("Dup Quiz");
        User student = userRepository.save(new User("Bob", "bob@example.com", Role.STUDENT));

        quizSubmissionRepository.saveAndFlush(new QuizSubmission(quiz, student, 2));

        assertThatThrownBy(() ->
                quizSubmissionRepository.saveAndFlush(new QuizSubmission(quiz, student, 3))
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldThrowLazyInitializationExceptionForQuizQuestions() {
        Quiz quiz = newQuizWith3Questions("Lazy Quiz");

        entityManager.clear();
        Quiz detached = quizRepository.findById(quiz.getId()).orElseThrow();
        entityManager.clear();

        assertThatThrownBy(() -> detached.getQuestions().size())
                .isInstanceOf(org.hibernate.LazyInitializationException.class);
    }
}