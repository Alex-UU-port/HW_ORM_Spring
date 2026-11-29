package com.example.demo.service;

import com.example.demo.entity.*;
import com.example.demo.exception.DuplicateQuizSubmissionException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.AnswerOptionRepository;
import com.example.demo.repository.QuestionRepository;
import com.example.demo.repository.QuizRepository;
import com.example.demo.repository.QuizSubmissionRepository;
import com.example.demo.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class QuizService {

    private final QuizRepository quizRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;
    private final QuestionRepository questionRepository;
    private final AnswerOptionRepository answerOptionRepository;
    private final UserRepository userRepository;

    public QuizService(QuizRepository quizRepository,
                       QuizSubmissionRepository quizSubmissionRepository,
                       QuestionRepository questionRepository,
                       AnswerOptionRepository answerOptionRepository,
                       UserRepository userRepository) {
        this.quizRepository = quizRepository;
        this.quizSubmissionRepository = quizSubmissionRepository;
        this.questionRepository = questionRepository;
        this.answerOptionRepository = answerOptionRepository;
        this.userRepository = userRepository;
    }

    /**
     * Студент проходит тест.
     * answers: Map<questionId, answerOptionId> — выбранный вариант на каждый вопрос.
     * Подсчитывает количество правильных ответов и сохраняет QuizSubmission.
     */
    @Transactional
    public QuizSubmission takeQuiz(Long studentId, Long quizId, Map<Long, Long> answers) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found: " + studentId));

        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Quiz not found: " + quizId));

        if (quizSubmissionRepository.findByStudentIdAndQuizId(studentId, quizId).isPresent()) {
            throw new DuplicateQuizSubmissionException(
                    "Student " + studentId + " already took quiz " + quizId);
        }

        List<Question> questions = questionRepository.findByQuizIdOrderByOrderIndexAsc(quizId);
        int correct = 0;

        for (Question question : questions) {
            Long selectedOptionId = answers.get(question.getId());
            if (selectedOptionId == null) {
                continue; // вопрос без ответа — 0 баллов
            }

            AnswerOption option = answerOptionRepository.findById(selectedOptionId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "AnswerOption not found: " + selectedOptionId));

            // Проверяем, что выбранный вариант относится к этому вопросу
            if (!option.getQuestion().getId().equals(question.getId())) {
                throw new IllegalArgumentException(
                        "Option " + selectedOptionId + " does not belong to question " +
                                question.getId());
            }

            if (Boolean.TRUE.equals(option.getIsCorrect())) {
                correct++;
            }
        }

        QuizSubmission submission = new QuizSubmission(quiz, student, correct);
        return quizSubmissionRepository.save(submission);
    }

    public List<QuizSubmission> findResultsByStudent(Long studentId) {
        if (!userRepository.existsById(studentId)) {
            throw new ResourceNotFoundException("User not found: " + studentId);
        }
        return quizSubmissionRepository.findByStudentId(studentId);
    }

    public List<QuizSubmission> findResultsByQuiz(Long quizId) {
        if (!quizRepository.existsById(quizId)) {
            throw new ResourceNotFoundException("Quiz not found: " + quizId);
        }
        return quizSubmissionRepository.findByQuizId(quizId);
    }

    public QuizSubmission findResult(Long studentId, Long quizId) {
        return quizSubmissionRepository.findByStudentIdAndQuizId(studentId, quizId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "QuizSubmission not found for student " + studentId +
                                " and quiz " + quizId));
    }
}