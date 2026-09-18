package com.englishsmart.content.controller;

import com.englishsmart.content.dto.request.CourseRequestDTO;
import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.CourseResponseDTO;
import com.englishsmart.content.dto.response.CourseTreeDTO;
import com.englishsmart.content.service.CourseService;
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
@RequestMapping("/admin/courses")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Admin Course Controller", description = "APIs Quản trị viên quản lý toàn bộ khóa học / chương học")
public class AdminCourseController {

    private final CourseService courseService;

    @Operation(summary = "Lấy danh sách tất cả các khóa học")
    @GetMapping
    public ResponseEntity<ApiResponse<List<CourseResponseDTO>>> getAllCourses() {
        List<CourseResponseDTO> courses = courseService.getAllCourses();
        return ResponseEntity.ok(ApiResponse.<List<CourseResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách khóa học thành công")
                .data(courses)
                .build());
    }

    @Operation(summary = "Lấy cây cấu trúc khóa học kèm bài học")
    @GetMapping("/tree")
    public ResponseEntity<ApiResponse<List<CourseTreeDTO>>> getCourseTree() {
        List<CourseTreeDTO> tree = courseService.getCurriculumTree();
        return ResponseEntity.ok(ApiResponse.<List<CourseTreeDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy cây cấu trúc khóa học thành công")
                .data(tree)
                .build());
    }

    @Operation(summary = "Lấy thông tin chi tiết một khóa học")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CourseResponseDTO>> getCourseById(@PathVariable("id") Long id) {
        CourseResponseDTO course = courseService.getCourseById(id);
        return ResponseEntity.ok(ApiResponse.<CourseResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết khóa học thành công")
                .data(course)
                .build());
    }

    @Operation(summary = "Tạo khóa học mới (Chương học)")
    @PostMapping
    public ResponseEntity<ApiResponse<CourseResponseDTO>> createCourse(@jakarta.validation.Valid @RequestBody CourseRequestDTO request) {
        CourseResponseDTO created = courseService.createCourse(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<CourseResponseDTO>builder()
                .status(HttpStatus.CREATED.value())
                .message("Tạo khóa học mới thành công")
                .data(created)
                .build());
    }

    @Operation(summary = "Cập nhật khóa học theo ID")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CourseResponseDTO>> updateCourse(
            @PathVariable("id") Long id,
            @jakarta.validation.Valid @RequestBody CourseRequestDTO request
    ) {
        CourseResponseDTO updated = courseService.updateCourse(id, request);
        return ResponseEntity.ok(ApiResponse.<CourseResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật khóa học thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Xóa khóa học theo ID")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCourse(@PathVariable("id") Long id) {
        courseService.deleteCourse(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Xóa khóa học thành công")
                .build());
    }
}
