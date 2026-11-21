package com.englishsmart.content.controller;

import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.CourseTreeDTO;
import com.englishsmart.content.dto.response.LessonResponseDTO;
import com.englishsmart.content.service.CourseService;
import com.englishsmart.content.service.LessonService;
import com.englishsmart.content.util.LessonAccessPolicy;
import org.springframework.web.server.ResponseStatusException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/content")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Course Curriculum", description = "APIs Cây lộ trình khóa học & bài học cho giao diện leo tháp Duolingo")
public class CourseCurriculumController {

    private final CourseService courseService;
    private final LessonService lessonService;

    @Operation(summary = "Lấy toàn bộ cây lộ trình học (Chương & Bài học) từ CSDL")
    @GetMapping("/courses/tree")
    public ResponseEntity<ApiResponse<List<CourseTreeDTO>>> getCurriculumTree() {
        List<CourseTreeDTO> tree = courseService.getCurriculumTree();
        return ResponseEntity.ok(ApiResponse.<List<CourseTreeDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy cây lộ trình học thành công")
                .data(tree)
                .build());
    }

    @Operation(summary = "Lấy chi tiết bài học theo ID (bài của khóa Premium chỉ mở cho tài khoản Premium)")
    @GetMapping("/lessons/{id}")
    public ResponseEntity<ApiResponse<LessonResponseDTO>> getLessonById(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String role,
            @RequestHeader(value = "X-Gateway-User-Plan", required = false) String plan
    ) {
        LessonResponseDTO lesson = lessonService.getLessonById(id);
        if (LessonAccessPolicy.isLocked(lesson.getCoursePremium(), lesson.getIsFreePreview())
                && !LessonAccessPolicy.canAccessPremium(role, plan)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, LessonAccessPolicy.LOCKED_MESSAGE);
        }
        return ResponseEntity.ok(ApiResponse.<LessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bài học thành công")
                .data(lesson)
                .build());
    }

    @Operation(summary = "Chi tiết bài học cho service nội bộ (learning-service tự kiểm tra quyền Premium)")
    @GetMapping("/lessons/{id}/internal")
    public ResponseEntity<ApiResponse<LessonResponseDTO>> getInternalLessonById(@PathVariable("id") Long id) {
        LessonResponseDTO lesson = lessonService.getLessonById(id);
        return ResponseEntity.ok(ApiResponse.<LessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bài học thành công")
                .data(lesson)
                .build());
    }
}
