package com.englishsmart.learning.service;

import com.englishsmart.learning.client.ContentServiceClient;
import com.englishsmart.learning.client.dto.ClientApiResponse;
import com.englishsmart.learning.dto.request.SubmitExamAttemptRequest;
import com.englishsmart.learning.dto.response.ExamAttemptResultResponseDTO;
import com.englishsmart.learning.dto.response.ExamAttemptSessionResponseDTO;
import com.englishsmart.learning.entity.ExamAttempt;
import com.englishsmart.learning.entity.UserStat;
import com.englishsmart.learning.enums.ExamAttemptStatus;
import com.englishsmart.learning.exception.ForBiddenException;
import com.englishsmart.learning.exception.ResourceNotFoundException;
import com.englishsmart.learning.repository.ExamAttemptRepository;
import com.englishsmart.learning.repository.ExamLearningActivityRepository;
import com.englishsmart.learning.repository.UserStatRepository;
import com.englishsmart.learning.service.impl.ExamAttemptServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExamAttemptServiceTest {

    @Mock
    private ExamAttemptRepository examAttemptRepository;

    @Mock
    private ExamLearningActivityRepository examLearningActivityRepository;

    @Mock
    private UserStatRepository userStatRepository;

    @Mock
    private ContentServiceClient contentServiceClient;

    private ModelMapper modelMapper;
    private ExamAttemptServiceImpl service;

    @BeforeEach
    void setUp() {
        modelMapper = new ModelMapper();
        service = new ExamAttemptServiceImpl(
                examAttemptRepository,
                examLearningActivityRepository,
                userStatRepository,
                contentServiceClient,
                modelMapper
        );
    }

    private Map<String, Object> createToeicSnapshot(Long examId) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("id", examId);
        snapshot.put("title", "Đề Thi Thử TOEIC 1");
        snapshot.put("category", "TOEIC_FULL");
        snapshot.put("durationMinutes", 120);
        snapshot.put("totalQuestions", 2);
        snapshot.put("passingScore", BigDecimal.valueOf(450));
        snapshot.put("xpReward", 100);

        List<Map<String, Object>> questions = new ArrayList<>();
        Map<String, Object> q1 = new LinkedHashMap<>();
        q1.put("id", "q1");
        q1.put("questionId", "q1");
        q1.put("questionNumber", 1);
        q1.put("part", 1);
        q1.put("correctAnswer", "A");
        questions.add(q1);

        Map<String, Object> q2 = new LinkedHashMap<>();
        q2.put("id", "q2");
        q2.put("questionId", "q2");
        q2.put("questionNumber", 101);
        q2.put("part", 5);
        q2.put("correctAnswer", "B");
        questions.add(q2);

        snapshot.put("questions", questions);
        return snapshot;
    }

    private Map<String, Object> createMultiTypeSnapshot(Long examId) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("id", examId);
        snapshot.put("title", "Bài Kiểm Tra Tổng Hợp");
        snapshot.put("category", "GRAMMAR");
        snapshot.put("durationMinutes", 45);
        snapshot.put("totalQuestions", 4);
        snapshot.put("passingScore", BigDecimal.valueOf(60));
        snapshot.put("xpReward", 50);

        List<Map<String, Object>> questions = new ArrayList<>();

        // Multiple choice
        Map<String, Object> q1 = new LinkedHashMap<>();
        q1.put("id", "mc1");
        q1.put("questionType", "MULTIPLE_CHOICE");
        q1.put("correctAnswer", "C");
        questions.add(q1);

        // Fill in blank
        Map<String, Object> q2 = new LinkedHashMap<>();
        q2.put("id", "fb1");
        q2.put("questionType", "FILL_BLANK");
        q2.put("correctAnswer", "worked");
        questions.add(q2);

        // Matching
        Map<String, Object> q3 = new LinkedHashMap<>();
        q3.put("id", "mt1");
        q3.put("questionType", "MATCHING");
        q3.put("correctAnswer", "1:B,2:A");
        questions.add(q3);

        // Ordering
        Map<String, Object> q4 = new LinkedHashMap<>();
        q4.put("id", "ord1");
        q4.put("questionType", "ORDERING");
        q4.put("correctAnswer", "She has been working here");
        questions.add(q4);

        snapshot.put("questions", questions);
        return snapshot;
    }

    @Test
    @DisplayName("Start: Tạo phiên làm bài thi mới khi chưa có phiên dở dang")
    void testStartAttempt_NewSession() {
        Long userId = 10L;
        Long examId = 1L;

        when(examAttemptRepository.findFirstByUserIdAndExamIdAndStatusOrderByStartedAtDesc(userId, examId, ExamAttemptStatus.IN_PROGRESS))
                .thenReturn(Optional.empty());

        Map<String, Object> snapshot = createToeicSnapshot(examId);
        ClientApiResponse<Map<String, Object>> clientResp = new ClientApiResponse<>();
        clientResp.setData(snapshot);
        when(contentServiceClient.getExamById(examId)).thenReturn(clientResp);

        when(examAttemptRepository.save(any(ExamAttempt.class))).thenAnswer(inv -> {
            ExamAttempt a = inv.getArgument(0);
            a.setId(101L);
            return a;
        });

        ExamAttemptSessionResponseDTO session = service.startAttempt(userId, examId);

        assertNotNull(session);
        assertEquals(101L, session.getAttemptId());
        assertEquals(120, session.getDurationMinutes());
        verify(examAttemptRepository).save(any(ExamAttempt.class));
    }

    @Test
    @DisplayName("Resume: Khôi phục phiên làm bài thi đang diễn ra nếu chưa hết giờ")
    void testStartAttempt_ResumeActiveSession() {
        Long userId = 10L;
        Long examId = 1L;

        ExamAttempt existing = ExamAttempt.builder()
                .id(202L)
                .userId(userId)
                .examId(examId)
                .status(ExamAttemptStatus.IN_PROGRESS)
                .startedAt(OffsetDateTime.now().minusMinutes(10))
                .expiresAt(OffsetDateTime.now().plusMinutes(50))
                .examSnapshot(createToeicSnapshot(examId))
                .answers(new LinkedHashMap<>(Map.of("q1", "A")))
                .bookmarks(new LinkedHashSet<>(Set.of("q1")))
                .build();

        when(examAttemptRepository.findFirstByUserIdAndExamIdAndStatusOrderByStartedAtDesc(userId, examId, ExamAttemptStatus.IN_PROGRESS))
                .thenReturn(Optional.of(existing));

        ExamAttemptSessionResponseDTO session = service.startAttempt(userId, examId);

        assertNotNull(session);
        assertEquals(202L, session.getAttemptId());
        assertEquals("A", session.getAnswers().get("q1"));
        assertTrue(session.getBookmarks().contains("q1"));
        verify(contentServiceClient, never()).getExamById(anyLong());
    }

    @Test
    @DisplayName("Hết giờ: Phiên cũ đã hết giờ chuyển sang EXPIRED và tạo phiên mới")
    void testStartAttempt_ExpiredSessionReplaced() {
        Long userId = 10L;
        Long examId = 1L;

        ExamAttempt expired = ExamAttempt.builder()
                .id(303L)
                .userId(userId)
                .examId(examId)
                .status(ExamAttemptStatus.IN_PROGRESS)
                .startedAt(OffsetDateTime.now().minusMinutes(150))
                .expiresAt(OffsetDateTime.now().minusMinutes(30))
                .examSnapshot(createToeicSnapshot(examId))
                .build();

        when(examAttemptRepository.findFirstByUserIdAndExamIdAndStatusOrderByStartedAtDesc(userId, examId, ExamAttemptStatus.IN_PROGRESS))
                .thenReturn(Optional.of(expired));

        Map<String, Object> snapshot = createToeicSnapshot(examId);
        ClientApiResponse<Map<String, Object>> clientResp = new ClientApiResponse<>();
        clientResp.setData(snapshot);
        when(contentServiceClient.getExamById(examId)).thenReturn(clientResp);

        when(examAttemptRepository.save(any(ExamAttempt.class))).thenAnswer(inv -> {
            ExamAttempt a = inv.getArgument(0);
            if (a.getId() == null) a.setId(304L);
            return a;
        });

        ExamAttemptSessionResponseDTO session = service.startAttempt(userId, examId);

        assertEquals(ExamAttemptStatus.EXPIRED, expired.getStatus());
        assertEquals(304L, session.getAttemptId());
    }

    @Test
    @DisplayName("Autosave: Lưu đáp án và trạng thái bookmark thời gian thực")
    void testSaveAnswer_Success() {
        Long userId = 10L;
        Long attemptId = 401L;

        ExamAttempt attempt = ExamAttempt.builder()
                .id(attemptId)
                .userId(userId)
                .examId(1L)
                .status(ExamAttemptStatus.IN_PROGRESS)
                .answers(new LinkedHashMap<>())
                .bookmarks(new LinkedHashSet<>())
                .build();

        when(examAttemptRepository.findById(attemptId)).thenReturn(Optional.of(attempt));

        service.saveAnswer(userId, attemptId, "q1", "b", true);

        assertEquals("B", attempt.getAnswers().get("q1"));
        assertTrue(attempt.getBookmarks().contains("q1"));
        verify(examAttemptRepository).save(attempt);
    }

    @Test
    @DisplayName("User khác xem / sửa attempt -> Ném ForBiddenException (HTTP 403)")
    void testUnauthorizedUser_ThrowsForbidden() {
        Long ownerId = 10L;
        Long attackerId = 99L;
        Long attemptId = 501L;

        ExamAttempt attempt = ExamAttempt.builder()
                .id(attemptId)
                .userId(ownerId)
                .examId(1L)
                .status(ExamAttemptStatus.IN_PROGRESS)
                .answers(new LinkedHashMap<>())
                .bookmarks(new LinkedHashSet<>())
                .build();

        when(examAttemptRepository.findById(attemptId)).thenReturn(Optional.of(attempt));

        // 1. User khác save answer
        assertThrows(ForBiddenException.class, () ->
                service.saveAnswer(attackerId, attemptId, "q1", "A", false));

        // 2. User khác submit
        SubmitExamAttemptRequest submitReq = SubmitExamAttemptRequest.builder().timeSpentSeconds(60).build();
        assertThrows(ForBiddenException.class, () ->
                service.submitAttempt(attackerId, attemptId, submitReq));

        // 3. User khác xem result
        assertThrows(ForBiddenException.class, () ->
                service.getAttemptResult(attackerId, attemptId));
    }

    @Test
    @DisplayName("Submit lặp: Nộp lại bài đã SUBMITTED là idempotent (không tính lại, không cộng thừa XP)")
    void testSubmitAttempt_Idempotent() {
        Long userId = 10L;
        Long attemptId = 601L;

        ExamAttempt submitted = ExamAttempt.builder()
                .id(attemptId)
                .userId(userId)
                .examId(1L)
                .status(ExamAttemptStatus.SUBMITTED)
                .scorePercentage(BigDecimal.valueOf(90))
                .totalScore(850)
                .xpEarned(80)
                .examSnapshot(createToeicSnapshot(1L))
                .build();

        when(examAttemptRepository.findById(attemptId)).thenReturn(Optional.of(submitted));

        SubmitExamAttemptRequest req = SubmitExamAttemptRequest.builder().timeSpentSeconds(300).build();
        ExamAttemptResultResponseDTO res1 = service.submitAttempt(userId, attemptId, req);
        ExamAttemptResultResponseDTO res2 = service.submitAttempt(userId, attemptId, req);

        assertEquals(850, res1.getDisplayScore());
        assertEquals(850, res2.getDisplayScore());
        verify(examLearningActivityRepository, never()).claimDailyReward(any(), any());
        verify(userStatRepository, never()).save(any());
    }

    @Test
    @DisplayName("TOEIC result: Thang điểm 990 ETS (Listening 5-495 + Reading 5-495)")
    void testSubmitAttempt_ToeicScoring() {
        Long userId = 10L;
        Long attemptId = 701L;

        ExamAttempt attempt = ExamAttempt.builder()
                .id(attemptId)
                .userId(userId)
                .examId(1L)
                .status(ExamAttemptStatus.IN_PROGRESS)
                .examSnapshot(createToeicSnapshot(1L))
                .answers(new LinkedHashMap<>())
                .bookmarks(new LinkedHashSet<>())
                .build();

        when(examAttemptRepository.findById(attemptId)).thenReturn(Optional.of(attempt));
        when(examAttemptRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(examLearningActivityRepository.claimDailyReward(any(), any())).thenReturn(true);
        when(userStatRepository.findById(userId)).thenReturn(Optional.of(UserStat.builder().userId(userId).xpTotal(100L).build()));

        Map<String, String> answers = Map.of("q1", "A", "q2", "B"); // cả 2 câu đúng
        SubmitExamAttemptRequest req = SubmitExamAttemptRequest.builder()
                .answers(answers)
                .timeSpentSeconds(1200)
                .build();

        ExamAttemptResultResponseDTO result = service.submitAttempt(userId, attemptId, req);

        assertNotNull(result);
        assertEquals("TOEIC_ESTIMATED", result.getScoringType());
        assertEquals(990, result.getMaximumScore());
        // Điểm Listening 495 + Reading 495 = 990
        assertEquals(990, result.getDisplayScore());
        assertTrue(result.getXpEarned() > 0);
    }

    @Test
    @DisplayName("Non-TOEIC result: Điểm phần trăm (0-100%) và scoringType PERCENTAGE")
    void testSubmitAttempt_NonToeicScoring() {
        Long userId = 10L;
        Long attemptId = 801L;

        Map<String, Object> snapshot = createMultiTypeSnapshot(2L);
        ExamAttempt attempt = ExamAttempt.builder()
                .id(attemptId)
                .userId(userId)
                .examId(2L)
                .status(ExamAttemptStatus.IN_PROGRESS)
                .examSnapshot(snapshot)
                .answers(new LinkedHashMap<>())
                .bookmarks(new LinkedHashSet<>())
                .build();

        when(examAttemptRepository.findById(attemptId)).thenReturn(Optional.of(attempt));
        when(examAttemptRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(examLearningActivityRepository.claimDailyReward(any(), any())).thenReturn(true);
        when(userStatRepository.findById(userId)).thenReturn(Optional.of(UserStat.builder().userId(userId).xpTotal(0L).build()));

        // Trả lời đúng 2/4 câu = 50%
        Map<String, String> answers = Map.of(
                "mc1", "C", // đúng
                "fb1", "worked", // đúng
                "mt1", "wrong", // sai
                "ord1", "wrong" // sai
        );
        SubmitExamAttemptRequest req = SubmitExamAttemptRequest.builder()
                .answers(answers)
                .timeSpentSeconds(600)
                .build();

        ExamAttemptResultResponseDTO result = service.submitAttempt(userId, attemptId, req);

        assertNotNull(result);
        assertEquals("PERCENTAGE", result.getScoringType());
        assertEquals(100, result.getMaximumScore());
        assertEquals(50, result.getDisplayScore());
        assertEquals(BigDecimal.valueOf(50.0).setScale(2), result.getScorePercentage());
    }

    @Test
    @DisplayName("XP một lần/user/exam/ngày và làm lại ngày sau được cộng tiếp")
    void testAwardDailyXp_OncePerDayAndNextDay() {
        Long userId = 10L;
        Long attemptId = 901L;

        ExamAttempt attempt = ExamAttempt.builder()
                .id(attemptId)
                .userId(userId)
                .examId(1L)
                .status(ExamAttemptStatus.IN_PROGRESS)
                .examSnapshot(createToeicSnapshot(1L))
                .answers(new LinkedHashMap<>())
                .bookmarks(new LinkedHashSet<>())
                .build();

        when(examAttemptRepository.findById(attemptId)).thenReturn(Optional.of(attempt));
        when(examAttemptRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        // 1. Đã nhận thưởng trong ngày -> claimDailyReward trả về false
        when(examLearningActivityRepository.claimDailyReward(any(), any())).thenReturn(false);

        SubmitExamAttemptRequest req = SubmitExamAttemptRequest.builder()
                .answers(Map.of("q1", "A"))
                .timeSpentSeconds(300)
                .build();

        ExamAttemptResultResponseDTO res = service.submitAttempt(userId, attemptId, req);

        assertEquals(0, res.getXpEarned());
        verify(userStatRepository, never()).save(any());

        // 2. Làm lại ngày sau -> claimDailyReward trả về true
        attempt.setStatus(ExamAttemptStatus.IN_PROGRESS);
        when(examLearningActivityRepository.claimDailyReward(any(), any())).thenReturn(true);
        when(userStatRepository.findById(userId)).thenReturn(Optional.of(UserStat.builder().userId(userId).xpTotal(50L).build()));

        ExamAttemptResultResponseDTO nextDayRes = service.submitAttempt(userId, attemptId, req);

        assertTrue(nextDayRes.getXpEarned() > 0);
        verify(userStatRepository).save(any(UserStat.class));
    }

    @Test
    @DisplayName("Từng question type: Multiple choice, fill blank, matching, ordering đều được chấm đúng")
    void testQuestionTypes_GradingAllTypes() {
        Long userId = 10L;
        Long attemptId = 1001L;

        Map<String, Object> snapshot = createMultiTypeSnapshot(3L);
        ExamAttempt attempt = ExamAttempt.builder()
                .id(attemptId)
                .userId(userId)
                .examId(3L)
                .status(ExamAttemptStatus.IN_PROGRESS)
                .examSnapshot(snapshot)
                .answers(new LinkedHashMap<>())
                .bookmarks(new LinkedHashSet<>())
                .build();

        when(examAttemptRepository.findById(attemptId)).thenReturn(Optional.of(attempt));
        when(examAttemptRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(examLearningActivityRepository.claimDailyReward(any(), any())).thenReturn(true);
        when(userStatRepository.findById(userId)).thenReturn(Optional.of(UserStat.builder().userId(userId).xpTotal(0L).build()));

        // Trả lời đúng toàn bộ 4 dạng câu hỏi:
        // mc1: Multiple choice 'C'
        // fb1: Fill blank 'worked'
        // mt1: Matching '1:B,2:A'
        // ord1: Ordering 'She has been working here'
        Map<String, String> perfectAnswers = Map.of(
                "mc1", "C",
                "fb1", "worked",
                "mt1", "1:B,2:A",
                "ord1", "She has been working here"
        );
        SubmitExamAttemptRequest req = SubmitExamAttemptRequest.builder()
                .answers(perfectAnswers)
                .timeSpentSeconds(800)
                .build();

        ExamAttemptResultResponseDTO result = service.submitAttempt(userId, attemptId, req);

        assertEquals(4, result.getCorrectAnswers());
        assertEquals(0, result.getWrongAnswers());
        assertEquals(0, result.getUnanswered());
        assertEquals(100, result.getDisplayScore());
        assertEquals(BigDecimal.valueOf(100.0).setScale(2), result.getScorePercentage());
    }
}
