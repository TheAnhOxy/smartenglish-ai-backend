package com.englishsmart.learning.controller;

import com.englishsmart.learning.dto.request.PlacementSubmitRequestDTO;
import com.englishsmart.learning.dto.response.PlacementSessionResponseDTO;
import com.englishsmart.learning.dto.response.PlacementTestResultDTO;
import com.englishsmart.learning.exception.ForBiddenException;
import com.englishsmart.learning.exception.GlobalExceptionHandling;
import com.englishsmart.learning.security.AuthenticatedUser;
import com.englishsmart.learning.security.JwtIdentityService;
import com.englishsmart.learning.dto.response.LearningPlanDTO;
import com.englishsmart.learning.service.LearningPlanService;
import com.englishsmart.learning.service.PlacementTestService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PlacementTestControllerTest {

    private MockMvc mockMvc;

    @Mock
    private PlacementTestService placementTestService;

    @Mock
    private JwtIdentityService identityService;

    @Mock
    private LearningPlanService learningPlanService;

    @InjectMocks
    private PlacementTestController placementTestController;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final AuthenticatedUser mockUser = new AuthenticatedUser(100L, "test@smartenglish.vn", "ROLE_STUDENT");

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(placementTestController)
                .setControllerAdvice(new GlobalExceptionHandling())
                .build();
    }

    @Test
    @DisplayName("GET /learning/placement/plan trả kỹ năng cần cải thiện và mục tiêu tuần của người đăng nhập")
    void getLearningPlan_returnsWeakSkillsAndWeeklyGoal() throws Exception {
        when(identityService.requireUser(any())).thenReturn(mockUser);
        when(learningPlanService.getLearningPlan(100L)).thenReturn(LearningPlanDTO.builder()
                .placementCompleted(true)
                .cefrLevel("B1")
                .skills(Map.of("listening", 20))
                .weakSkills(List.of("listening"))
                .weeklyGoal(LearningPlanDTO.WeeklyGoal.builder().lessonsTarget(4).cardsTarget(80).cardsReviewed(12).build())
                .build());

        mockMvc.perform(get("/learning/placement/plan").header("Authorization", "Bearer valid-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cefrLevel").value("B1"))
                .andExpect(jsonPath("$.data.weakSkills[0]").value("listening"))
                .andExpect(jsonPath("$.data.weeklyGoal.cardsTarget").value(80))
                .andExpect(jsonPath("$.data.weeklyGoal.cardsReviewed").value(12));
    }

    @Test
    @DisplayName("POST /learning/placement/start khởi tạo phiên thi thành công và không lộ đáp án")
    void startPlacementSession_success() throws Exception {
        when(identityService.requireUser(any())).thenReturn(mockUser);

        PlacementSessionResponseDTO session = PlacementSessionResponseDTO.builder()
                .attemptId(10L)
                .examId(2L)
                .title("Official Placement Test")
                .durationMinutes(20)
                .totalQuestions(15)
                .questions(List.of(
                        Map.of("id", 1, "questionText", "Choose the best word", "options", List.of("A", "B", "C", "D"))
                ))
                .answers(Map.of())
                .build();

        when(placementTestService.startPlacementSession(100L)).thenReturn(session);

        mockMvc.perform(post("/learning/placement/start")
                        .header("Authorization", "Bearer valid-token"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.data.attemptId").value(10))
                .andExpect(jsonPath("$.data.questions[0].questionText").value("Choose the best word"))
                .andExpect(jsonPath("$.data.questions[0].correctAnswer").doesNotExist());
    }

    @Test
    @DisplayName("POST /learning/placement/submit chấm điểm và trả về kết quả CEFR cùng 4 kỹ năng")
    void submitPlacementTest_success() throws Exception {
        when(identityService.requireUser(any())).thenReturn(mockUser);

        PlacementTestResultDTO resultDTO = PlacementTestResultDTO.builder()
                .attemptId(10L)
                .totalQuestions(15)
                .correctCount(12)
                .scorePct(BigDecimal.valueOf(80.00))
                .assessedCefrLevel("B2")
                .cefrLevel("B2")
                .recommendedGoal("TOEIC 850+ / IELTS 6.5+")
                .skills(Map.of("vocabulary", 80, "grammar", 75, "reading", 90, "listening", 70))
                .build();

        when(placementTestService.submitPlacementTest(eq(100L), any(PlacementSubmitRequestDTO.class))).thenReturn(resultDTO);

        PlacementSubmitRequestDTO request = PlacementSubmitRequestDTO.builder()
                .attemptId(10L)
                .answers(Map.of("1", "A", "2", "B"))
                .timeSpentSeconds(350)
                .build();

        mockMvc.perform(post("/learning/placement/submit")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data.assessedCefrLevel").value("B2"))
                .andExpect(jsonPath("$.data.scorePct").value(80.0))
                .andExpect(jsonPath("$.data.skills.vocabulary").value(80))
                .andExpect(jsonPath("$.data.skills.grammar").value(75));
    }

    @Test
    @DisplayName("Truy cập kết quả của người dùng khác bị trả về 403 Forbidden")
    void getResult_anotherUser_returns403() throws Exception {
        when(identityService.requireUser(any())).thenReturn(mockUser);
        when(placementTestService.getPlacementResult(100L, 999L))
                .thenThrow(new ForBiddenException("Lượt thi không thuộc về người dùng này"));

        mockMvc.perform(get("/learning/placement/results/999")
                        .header("Authorization", "Bearer valid-token"))
                .andExpect(status().isForbidden());
    }
}
