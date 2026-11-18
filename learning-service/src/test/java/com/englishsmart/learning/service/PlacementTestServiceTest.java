package com.englishsmart.learning.service;

import com.englishsmart.learning.client.AuthServiceClient;
import com.englishsmart.learning.client.ContentServiceClient;
import com.englishsmart.learning.client.dto.ClientApiResponse;
import com.englishsmart.learning.dto.request.PlacementSubmitRequestDTO;
import com.englishsmart.learning.dto.response.PlacementSessionResponseDTO;
import com.englishsmart.learning.dto.response.PlacementTestResultDTO;
import com.englishsmart.learning.entity.ExamAttempt;
import com.englishsmart.learning.enums.ExamAttemptStatus;
import com.englishsmart.learning.exception.ForBiddenException;
import com.englishsmart.learning.repository.ExamAttemptRepository;
import com.englishsmart.learning.repository.UserStatRepository;
import com.englishsmart.learning.service.impl.PlacementTestServiceImpl;
import com.englishsmart.learning.util.CefrEvaluationRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlacementTestServiceTest {

    @Mock
    private ExamAttemptRepository examAttemptRepository;

    @Mock
    private UserStatRepository userStatRepository;

    @Mock
    private ContentServiceClient contentServiceClient;

    @Mock
    private AuthServiceClient authServiceClient;

    private PlacementTestServiceImpl placementTestService;

    private Map<String, Object> mockExamSnapshot;

    @BeforeEach
    void setUp() {
        placementTestService = new PlacementTestServiceImpl(
                examAttemptRepository,
                userStatRepository,
                contentServiceClient,
                authServiceClient
        );

        mockExamSnapshot = new LinkedHashMap<>();
        mockExamSnapshot.put("id", 2L);
        mockExamSnapshot.put("title", "Bài Kiểm Tra Năng Lực Đầu Vào");
        mockExamSnapshot.put("durationMinutes", 20);
        mockExamSnapshot.put("totalQuestions", 4);

        List<Map<String, Object>> questions = List.of(
                Map.of("id", "q1", "skill", "vocabulary", "questionText", "Vocab Q1", "correctAnswer", "A", "explanation", "Exp 1"),
                Map.of("id", "q2", "skill", "grammar", "questionText", "Grammar Q2", "correctAnswer", "B", "explanation", "Exp 2"),
                Map.of("id", "q3", "skill", "reading", "questionText", "Reading Q3", "correctAnswer", "C", "explanation", "Exp 3"),
                Map.of("id", "q4", "skill", "listening", "questionText", "Listening Q4", "correctAnswer", "D", "explanation", "Exp 4")
        );
        mockExamSnapshot.put("questions", questions);
    }

    @Test
    @DisplayName("1. Không lộ correctAnswer hoặc explanation trước khi submit")
    void startSessionDoesNotLeakAnswersOrExplanations() {
        Long userId = 100L;
        ClientApiResponse<Map<String, Object>> feignResponse = new ClientApiResponse<>(200, "OK", mockExamSnapshot);
        when(contentServiceClient.getPlacementExamInternal()).thenReturn(feignResponse);
        when(examAttemptRepository.findFirstByUserIdAndExamIdAndStatusOrderByStartedAtDesc(eq(userId), eq(2L), eq(ExamAttemptStatus.IN_PROGRESS)))
                .thenReturn(Optional.empty());

        when(examAttemptRepository.save(any(ExamAttempt.class))).thenAnswer(invocation -> {
            ExamAttempt a = invocation.getArgument(0);
            a.setId(501L);
            return a;
        });

        PlacementSessionResponseDTO session = placementTestService.startPlacementSession(userId);

        assertThat(session.getAttemptId()).isEqualTo(501L);
        assertThat(session.getQuestions()).hasSize(4);
        for (Map<String, Object> q : session.getQuestions()) {
            assertThat(q).doesNotContainKey("correctAnswer");
            assertThat(q).doesNotContainKey("explanation");
            assertThat(q).doesNotContainKey("explanationVi");
            assertThat(q).containsKey("questionText");
            assertThat(q).containsKey("skill");
        }
    }

    @Test
    @DisplayName("Khách làm bài trước khi đăng nhập: không có phiên trên máy chủ vẫn được chấm và lưu kết quả")
    void guestSubmissionWithoutServerAttemptIsGraded() {
        Long userId = 101L;
        ClientApiResponse<Map<String, Object>> feignResponse = new ClientApiResponse<>(200, "OK", mockExamSnapshot);
        when(contentServiceClient.getPlacementExamInternal()).thenReturn(feignResponse);
        when(examAttemptRepository.findFirstByUserIdAndExamIdAndStatusOrderByStartedAtDesc(eq(userId), any(), eq(ExamAttemptStatus.IN_PROGRESS)))
                .thenReturn(Optional.empty());
        java.util.concurrent.atomic.AtomicReference<ExamAttempt> saved = new java.util.concurrent.atomic.AtomicReference<>();
        when(examAttemptRepository.save(any(ExamAttempt.class))).thenAnswer(invocation -> {
            ExamAttempt a = invocation.getArgument(0);
            a.setId(777L);
            saved.set(a);
            return a;
        });
        when(examAttemptRepository.findById(777L)).thenAnswer(invocation -> Optional.ofNullable(saved.get()));
        when(examAttemptRepository.saveAndFlush(any(ExamAttempt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PlacementSubmitRequestDTO guestRequest = PlacementSubmitRequestDTO.builder()
                .examId(25L)
                .answers(Map.of("q1", "A", "q2", "B", "q3", "C", "q4", "X"))
                .build();

        PlacementTestResultDTO result = placementTestService.submitPlacementTest(userId, guestRequest);

        assertThat(result.getCorrectCount()).isEqualTo(3);
        assertThat(result.getCefrLevel()).isEqualTo("B1");
        assertThat(saved.get().getStatus()).isEqualTo(ExamAttemptStatus.SUBMITTED);
        verify(authServiceClient).updateUserCefrLevel(eq(userId), eq("B1"), any());
    }

    @Test
    @DisplayName("2. Client sửa score hoặc CEFR không có tác dụng - Server tự chấm dựa trên đáp án thật")
    void clientTamperedScoreIsIgnored() {
        Long userId = 100L;
        Long attemptId = 601L;

        ExamAttempt inProgressAttempt = ExamAttempt.builder()
                .id(attemptId)
                .userId(userId)
                .examId(2L)
                .status(ExamAttemptStatus.IN_PROGRESS)
                .examSnapshot(mockExamSnapshot)
                .answers(new LinkedHashMap<>())
                .startedAt(OffsetDateTime.now().minusMinutes(5))
                .expiresAt(OffsetDateTime.now().plusMinutes(15))
                .build();

        when(examAttemptRepository.findById(attemptId)).thenReturn(Optional.of(inProgressAttempt));
        when(examAttemptRepository.saveAndFlush(any(ExamAttempt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Client cố tình gửi score=100.0, cefrLevel="C2" nhưng trả lời sai hết
        PlacementSubmitRequestDTO tamperedRequest = PlacementSubmitRequestDTO.builder()
                .attemptId(attemptId)
                .score(100.0)
                .cefrLevel("C2")
                .answers(Map.of(
                        "q1", "WRONG_A",
                        "q2", "WRONG_B",
                        "q3", "WRONG_C",
                        "q4", "WRONG_D"
                ))
                .timeSpentSeconds(120)
                .build();

        PlacementTestResultDTO result = placementTestService.submitPlacementTest(userId, tamperedRequest);

        // Server chấm 0/4 câu đúng -> 0% -> CEFR A1 (hoàn toàn bỏ qua client score 100% / C2)
        assertThat(result.getCorrectCount()).isEqualTo(0);
        assertThat(result.getScorePct()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.getAssessedCefrLevel()).isEqualTo("A1");
        assertThat(result.getCefrLevel()).isEqualTo("A1");

        // Kiểm tra AuthServiceClient nhận CEFR A1 thật từ server
        verify(authServiceClient).updateUserCefrLevel(eq(userId), eq("A1"), any());
    }

    @Test
    @DisplayName("3. Chấm chính xác theo 4 kỹ năng và cập nhật learning settings")
    void gradesAccuratelyAcrossFourSkills() {
        Long userId = 100L;
        Long attemptId = 602L;

        ExamAttempt inProgressAttempt = ExamAttempt.builder()
                .id(attemptId)
                .userId(userId)
                .examId(2L)
                .status(ExamAttemptStatus.IN_PROGRESS)
                .examSnapshot(mockExamSnapshot)
                .answers(new LinkedHashMap<>())
                .startedAt(OffsetDateTime.now().minusMinutes(5))
                .expiresAt(OffsetDateTime.now().plusMinutes(15))
                .build();

        when(examAttemptRepository.findById(attemptId)).thenReturn(Optional.of(inProgressAttempt));
        when(examAttemptRepository.saveAndFlush(any(ExamAttempt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Đúng q1 (vocabulary), q2 (grammar), q3 (reading); sai q4 (listening) -> 3/4 = 75% -> CEFR B1
        PlacementSubmitRequestDTO request = PlacementSubmitRequestDTO.builder()
                .attemptId(attemptId)
                .answers(Map.of(
                        "q1", "A",
                        "q2", "B",
                        "q3", "C",
                        "q4", "WRONG"
                ))
                .timeSpentSeconds(180)
                .build();

        PlacementTestResultDTO result = placementTestService.submitPlacementTest(userId, request);

        assertThat(result.getCorrectCount()).isEqualTo(3);
        assertThat(result.getTotalQuestions()).isEqualTo(4);
        assertThat(result.getScorePct()).isEqualByComparingTo(BigDecimal.valueOf(75.00));
        assertThat(result.getAssessedCefrLevel()).isEqualTo("B1");
        assertThat(result.getSkills().get("vocabulary")).isEqualTo(100);
        assertThat(result.getSkills().get("grammar")).isEqualTo(100);
        assertThat(result.getSkills().get("reading")).isEqualTo(100);
        assertThat(result.getSkills().get("listening")).isEqualTo(0);

        // Sau khi submit, question review được trả về đầy đủ kèm explanation
        assertThat(result.getQuestions()).hasSize(4);
        assertThat(result.getQuestions().get(0)).containsEntry("correctAnswer", "A");
        assertThat(result.getQuestions().get(0)).containsEntry("isCorrect", true);
        assertThat(result.getQuestions().get(3)).containsEntry("isCorrect", false);
    }

    @Test
    @DisplayName("4. Submit lặp không tạo hai kết quả (Idempotency)")
    void repeatedSubmitIsIdempotent() {
        Long userId = 100L;
        Long attemptId = 603L;

        ExamAttempt alreadySubmittedAttempt = ExamAttempt.builder()
                .id(attemptId)
                .userId(userId)
                .examId(2L)
                .status(ExamAttemptStatus.SUBMITTED)
                .examSnapshot(mockExamSnapshot)
                .answers(Map.of("q1", "A", "q2", "B"))
                .correctAnswers(2)
                .wrongAnswers(2)
                .scorePercentage(BigDecimal.valueOf(50.00))
                .totalScore(50)
                .cefrLevel("A2")
                .skillBreakdown(Map.of(
                        "skills", Map.of("vocabulary", 100, "grammar", 100, "reading", 0, "listening", 0),
                        "assessedCefrLevel", "A2",
                        "recommendedGoal", "TOEIC 500+ / A2 Key"
                ))
                .build();

        when(examAttemptRepository.findById(attemptId)).thenReturn(Optional.of(alreadySubmittedAttempt));

        PlacementSubmitRequestDTO request = PlacementSubmitRequestDTO.builder()
                .attemptId(attemptId)
                .answers(Map.of("q1", "A", "q2", "B"))
                .build();

        PlacementTestResultDTO firstCall = placementTestService.submitPlacementTest(userId, request);
        PlacementTestResultDTO secondCall = placementTestService.submitPlacementTest(userId, request);

        assertThat(firstCall.getAssessedCefrLevel()).isEqualTo("A2");
        assertThat(secondCall.getAssessedCefrLevel()).isEqualTo("A2");
        assertThat(firstCall.getCorrectCount()).isEqualTo(2);
        assertThat(secondCall.getCorrectCount()).isEqualTo(2);

        // Đảm bảo không gọi saveAndFlush lại và không gọi authServiceClient lại cho submit lặp
        verify(examAttemptRepository, never()).saveAndFlush(any());
        verify(authServiceClient, never()).updateUserCefrLevel(any(), any(), any());
    }

    @Test
    @DisplayName("5. Mapping CEFR chuẩn xác tại các ngưỡng ranh giới (Boundaries)")
    void cefrBoundaryMappings() {
        // >= 95.0% -> C1
        assertThat(CefrEvaluationRule.evaluateCefr(100.0)).isEqualTo("C1");
        assertThat(CefrEvaluationRule.evaluateCefr(95.0)).isEqualTo("C1");
        assertThat(CefrEvaluationRule.evaluateCefr(94.99)).isEqualTo("B2");

        // >= 80.0% -> B2
        assertThat(CefrEvaluationRule.evaluateCefr(85.0)).isEqualTo("B2");
        assertThat(CefrEvaluationRule.evaluateCefr(80.0)).isEqualTo("B2");
        assertThat(CefrEvaluationRule.evaluateCefr(79.99)).isEqualTo("B1");

        // >= 60.0% -> B1
        assertThat(CefrEvaluationRule.evaluateCefr(70.0)).isEqualTo("B1");
        assertThat(CefrEvaluationRule.evaluateCefr(60.0)).isEqualTo("B1");
        assertThat(CefrEvaluationRule.evaluateCefr(59.99)).isEqualTo("A2");

        // >= 40.0% -> A2
        assertThat(CefrEvaluationRule.evaluateCefr(50.0)).isEqualTo("A2");
        assertThat(CefrEvaluationRule.evaluateCefr(40.0)).isEqualTo("A2");
        assertThat(CefrEvaluationRule.evaluateCefr(39.99)).isEqualTo("A1");

        // < 40.0% -> A1
        assertThat(CefrEvaluationRule.evaluateCefr(0.0)).isEqualTo("A1");
    }

    @Test
    @DisplayName("6. User không được xem hoặc nộp bài của user khác (403 Forbidden)")
    void userCannotAccessAnotherUsersAttempt() {
        Long ownerUserId = 100L;
        Long maliciousUserId = 999L;
        Long attemptId = 701L;

        ExamAttempt attempt = ExamAttempt.builder()
                .id(attemptId)
                .userId(ownerUserId)
                .examId(2L)
                .status(ExamAttemptStatus.IN_PROGRESS)
                .examSnapshot(mockExamSnapshot)
                .build();

        when(examAttemptRepository.findById(attemptId)).thenReturn(Optional.of(attempt));

        // Kẻ gian cố submit bài của người khác
        PlacementSubmitRequestDTO request = PlacementSubmitRequestDTO.builder()
                .attemptId(attemptId)
                .answers(Map.of("q1", "A"))
                .build();

        assertThatThrownBy(() -> placementTestService.submitPlacementTest(maliciousUserId, request))
                .isInstanceOf(ForBiddenException.class)
                .hasMessageContaining("Lượt thi không thuộc về người dùng này");

        // Kẻ gian cố đọc kết quả của người khác
        assertThatThrownBy(() -> placementTestService.getPlacementResult(maliciousUserId, attemptId))
                .isInstanceOf(ForBiddenException.class)
                .hasMessageContaining("Lượt thi không thuộc về người dùng này");
    }
}
