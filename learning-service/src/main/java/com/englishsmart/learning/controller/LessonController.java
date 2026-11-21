package com.englishsmart.learning.controller;

import com.englishsmart.learning.util.LessonAccessPolicy;
import com.englishsmart.learning.dto.response.ApiResponse;
import com.englishsmart.learning.security.JwtIdentityService;
import com.englishsmart.learning.service.LearningPathService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/learning/lessons")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Lessons & Curriculum Content", description = "APIs Xem chi tiết bài học và hoàn thành bài học")
public class LessonController {

    private final LearningPathService learningPathService;
    private final JwtIdentityService identityService;

    @Operation(summary = "Xem chi tiết bài học theo ID")
    @GetMapping("/{id}")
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

    @Operation(summary = "Hoàn thành bài học và nhận thưởng XP")
    @PostMapping("/{id}/complete")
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
