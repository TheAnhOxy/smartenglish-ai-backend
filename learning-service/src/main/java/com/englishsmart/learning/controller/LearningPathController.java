package com.englishsmart.learning.controller;

import com.englishsmart.learning.util.LessonAccessPolicy;
import com.englishsmart.learning.dto.request.SubmitAttemptRequestDTO;
import com.englishsmart.learning.dto.response.ApiResponse;
import com.englishsmart.learning.dto.response.LearningPathMilestoneDTO;
import com.englishsmart.learning.dto.response.PlacementTestResultDTO;
import com.englishsmart.learning.dto.response.SkillsAnalysisDTO;
import com.englishsmart.learning.security.JwtIdentityService;
import com.englishsmart.learning.service.LearningPathService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/learning/path")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Learning Path & Placement Test", description = "APIs Bài kiểm tra đầu vào, xác định trình độ CEFR, lộ trình học tập cá nhân hóa & phân tích kỹ năng")
public class LearningPathController {

    private final LearningPathService learningPathService;
    private final JwtIdentityService identityService;

    @Operation(summary = "Nộp bài kiểm tra đầu vào (Placement Test)", description = "Đánh giá trình độ ban đầu (A1-C2), đề xuất mục tiêu thi chứng chỉ và phân tích điểm mạnh/yếu")
    @PostMapping("/placement-test/submit")
    public ResponseEntity<ApiResponse> submitPlacementTest(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody SubmitAttemptRequestDTO request
    ) {
        Long userId = identityService.requireUser(authorization).id();
        PlacementTestResultDTO result = learningPathService.submitPlacementTest(userId, request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đánh giá trình độ bài kiểm tra đầu vào thành công")
                .data(result)
                .build());
    }

    @Operation(summary = "Xem lộ trình học tập cá nhân hóa (Learning Roadmap)", description = "Lấy danh sách các cột mốc bài học (Milestones) phân theo tuần/tháng dựa trên trình độ người học")
    @GetMapping
    public ResponseEntity<ApiResponse> getLearningPath(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = identityService.requireUser(authorization).id();
        List<LearningPathMilestoneDTO> milestones = learningPathService.getLearningPath(userId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy lộ trình học tập thành công")
                .data(milestones)
                .build());
    }

    @Operation(summary = "Phân tích điểm mạnh / kỹ năng cần tiếp tục luyện tập", description = "Biểu đồ đánh giá 5 kỹ năng (Reading, Listening, Speaking, Grammar, Vocabulary) và đề xuất thích ứng")
    @GetMapping("/skills-analysis")
    public ResponseEntity<ApiResponse> getSkillsAnalysis(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = identityService.requireUser(authorization).id();
        SkillsAnalysisDTO analysis = learningPathService.getSkillsAnalysis(userId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thông tin phân tích kỹ năng thành công")
                .data(analysis)
                .build());
    }

    @Operation(summary = "Xem chi tiết bài học theo ID", description = "Lấy nội dung lý thuyết ngữ pháp, từ vựng trọng tâm, hội thoại mẫu và câu hỏi thực hành")
    @GetMapping({"/lessons/{id}", "/lesson/{id}"})
    public ResponseEntity<ApiResponse> getLessonDetail(
            @PathVariable("id") String id,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        var user = identityService.requireUser(authorization);
        var detail = learningPathService.getLessonDetail(user.id(), id,
                LessonAccessPolicy.canAccessPremium(user.role(), user.plan()));
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bài học thành công")
                .data(detail)
                .build());
    }

    @Operation(summary = "Hoàn thành bài học và cộng điểm kinh nghiệm XP", description = "Lưu tiến độ bài học, cộng XP, Coins và cập nhật Streak")
    @PostMapping({"/lessons/{id}/complete", "/lesson/{id}/complete"})
    public ResponseEntity<ApiResponse> completeLesson(
            @PathVariable("id") String id,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = identityService.requireUser(authorization).id();
        var result = learningPathService.completeLesson(userId, id);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Hoàn thành bài học thành công")
                .data(result)
                .build());
    }
}
