package com.example.demo.service;

import com.example.demo.entity.*;
import com.example.demo.exception.DuplicateQuizSubmissionException;
import com.example.demo.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import com.example.demo.entity.Module;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class QuizServiceTest {

    @Autowired private QuizService quizService;
    @Autowired private QuizRepository quizRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private UserRepository userRepository;

    private static class QuizFixture {
        Quiz quiz;
        Long correctOptionQ1;
        Long correctOptionQ2;
        Long wrongOptionQ1;
    }

    private QuizFixture newQuiz(String title) {
        Category category = categoryRepository.save(new Category("Cat-" + title));
        Course course = new Course("Course-" + title, "desc");
        course.setCategory(category);
        Module module = new Module("M", 1);
        course.addModule(module);
        courseRepository.saveAndFlush(course);

        Quiz quiz = new Quiz(title, 30);
        module.setQuiz(quiz);

        Question q1 = new Question("Q1", QuestionType.SINGLE_CHOICE, 1);
        AnswerOption q1correct = new AnswerOption("A", true);
        AnswerOption q1wrong = new AnswerOption("B", false);
        q1.addOption(q1correct);
        q1.addOption(q1wrong);

        Question q2 = new Question("Q2", QuestionType.SINGLE_CHOICE, 2);
        AnswerOption q2correct = new AnswerOption("C", true);
        q2.addOption(new AnswerOption("D", false));
        q2.addOption(q2correct);

        quiz.addQuestion(q1);
        quiz.addQuestion(q2);
        quizRepository.saveAndFlush(quiz);

        QuizFixture f = new QuizFixture();
        f.quiz = quiz;
        f.correctOptionQ1 = q1correct.getId();
        f.correctOptionQ2 = q2correct.getId();
        f.wrongOptionQ1 = q1wrong.getId();
        return f;
    }

    private User newStudent(String email) {
        return userRepository.save(new User("Student", email, Role.STUDENT));
    }

    @Test
    void shouldScoreQuizWithAllCorrectAnswers() {
        QuizFixture f = newQuiz("Quiz1");
        User student = newStudent("q1@example.com");

        Map<Long, Long> answers = new HashMap<>();
        answers.put(f.quiz.getQuestions().get(0).getId(), f.correctOptionQ1);
        answers.put(f.quiz.getQuestions().get(1).getId(), f.correctOptionQ2);

        QuizSubmission submission = quizService.takeQuiz(student.getId(), f.quiz.getId(), answers);

        assertThat(submission.getScore()).isEqualTo(2);
    }

    @Test
    void shouldScoreQuizWithPartialAnswers() {
        QuizFixture f = newQuiz("Quiz2");
        User student = newStudent("q2@example.com");

        Map<Long, Long> answers = new HashMap<>();
        answers.put(f.quiz.getQuestions().get(0).getId(), f.wrongOptionQ1);
        answers.put(f.quiz.getQuestions().get(1).getId(), f.correctOptionQ2);

        QuizSubmission submission = quizService.takeQuiz(student.getId(), f.quiz.getId(), answers);

        assertThat(submission.getScore()).isEqualTo(1);
    }

    @Test
    void shouldRejectDuplicateQuizSubmission() {
        QuizFixture f = newQuiz("Quiz3");
        User student = newStudent("q3@example.com");

        Map<Long, Long> answers = new HashMap<>();
        answers.put(f.quiz.getQuestions().get(0).getId(), f.correctOptionQ1);
        answers.put(f.quiz.getQuestions().get(1).getId(), f.correctOptionQ2);

        quizService.takeQuiz(student.getId(), f.quiz.getId(), answers);

        assertThatThrownBy(() ->
                quizService.takeQuiz(student.getId(), f.quiz.getId(), answers)
        ).isInstanceOf(DuplicateQuizSubmissionException.class);
    }

    @Test
    void shouldFindResultsByStudentAndByQuiz() {
        QuizFixture f = newQuiz("Quiz4");
        User student = newStudent("q4@example.com");

        Map<Long, Long> answers = new HashMap<>();
        answers.put(f.quiz.getQuestions().get(0).getId(), f.correctOptionQ1);
        answers.put(f.quiz.getQuestions().get(1).getId(), f.correctOptionQ2);

        quizService.takeQuiz(student.getId(), f.quiz.getId(), answers);

        List<QuizSubmission> byStudent = quizService.findResultsByStudent(student.getId());
        List<QuizSubmission> byQuiz = quizService.findResultsByQuiz(f.quiz.getId());

        assertThat(byStudent).hasSize(1);
        assertThat(byQuiz).hasSize(1);
    }
}