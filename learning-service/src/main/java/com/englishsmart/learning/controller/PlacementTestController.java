package com.englishsmart.learning.controller;

import com.englishsmart.learning.dto.request.PlacementSubmitRequestDTO;
import com.englishsmart.learning.dto.response.ApiResponse;
import com.englishsmart.learning.dto.response.PlacementSessionResponseDTO;
import com.englishsmart.learning.dto.response.PlacementTestResultDTO;
import com.englishsmart.learning.security.JwtIdentityService;
import com.englishsmart.learning.service.LearningPlanService;
import com.englishsmart.learning.service.PlacementTestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/learning/placement")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Placement Test Controller", description = "APIs Bài kiểm tra xếp trình độ đầu vào (Placement Test) cho học viên")
public class PlacementTestController {

    private final PlacementTestService placementTestService;
    private final JwtIdentityService identityService;
    private final LearningPlanService learningPlanService;

    private Long resolveUserId(String authorization) {
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return identityService.requireUser(authorization).id();
        }
        return 0L;
    }

    @Operation(summary = "Bắt đầu bài kiểm tra đầu vào (Placement Test)")
    @PostMapping("/start")
    public ResponseEntity<ApiResponse> startPlacementSession(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = resolveUserId(authorization);
        PlacementSessionResponseDTO session = placementTestService.startPlacementSession(userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.builder()
                        .status(HttpStatus.CREATED.value())
                        .message("Bắt đầu bài kiểm tra đầu vào thành công")
                        .data(session)
                        .build()
        );
    }

    @Operation(summary = "Người dùng đã làm bài kiểm tra đầu vào chưa (dùng để nhắc làm bài và xếp lộ trình)")
    @GetMapping("/status")
    public ResponseEntity<ApiResponse> getPlacementStatus(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = resolveUserId(authorization);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(HttpStatus.OK.value())
                        .message("Lấy trạng thái bài kiểm tra đầu vào thành công")
                        .data(placementTestService.getPlacementStatus(userId))
                        .build()
        );
    }

    @Operation(summary = "Kế hoạch học sau bài kiểm tra đầu vào: điểm kỹ năng, kỹ năng cần cải thiện, mục tiêu tuần")
    @GetMapping("/plan")
    public ResponseEntity<ApiResponse> getLearningPlan(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = resolveUserId(authorization);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(HttpStatus.OK.value())
                        .message("Lấy kế hoạch học thành công")
                        .data(learningPlanService.getLearningPlan(userId))
                        .build()
        );
    }

    @Operation(summary = "Lấy phiên làm bài kiểm tra đầu vào hiện tại")
    @GetMapping({"/session", "/current"})
    public ResponseEntity<ApiResponse> getActiveSession(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = resolveUserId(authorization);
        PlacementSessionResponseDTO session = placementTestService.getActivePlacementSession(userId);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(HttpStatus.OK.value())
                        .message("Lấy phiên làm bài kiểm tra đầu vào thành công")
                        .data(session)
                        .build()
        );
    }

    @Operation(summary = "Nộp bài kiểm tra đầu vào và chấm điểm tự động")
    @PostMapping("/submit")
    public ResponseEntity<ApiResponse> submitPlacementTest(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody PlacementSubmitRequestDTO request
    ) {
        Long userId = resolveUserId(authorization);
        PlacementTestResultDTO result = placementTestService.submitPlacementTest(userId, request);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(HttpStatus.OK.value())
                        .message("Đánh giá trình độ bài kiểm tra đầu vào thành công")
                        .data(result)
                        .build()
        );
    }

    @Operation(summary = "Xem kết quả bài kiểm tra đầu vào theo ID lượt thi")
    @GetMapping({"/results/{attemptId}", "/result/{attemptId}"})
    public ResponseEntity<ApiResponse> getPlacementResult(
            @PathVariable("attemptId") Long attemptId,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = resolveUserId(authorization);
        PlacementTestResultDTO result = placementTestService.getPlacementResult(userId, attemptId);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(HttpStatus.OK.value())
                        .message("Lấy kết quả bài kiểm tra đầu vào thành công")
                        .data(result)
                        .build()
        );
    }
}
