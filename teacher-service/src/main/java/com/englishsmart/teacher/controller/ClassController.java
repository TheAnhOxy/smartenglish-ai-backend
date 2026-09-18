package com.englishsmart.teacher.controller;

import com.englishsmart.teacher.dto.request.AssignmentCreateRequest;
import com.englishsmart.teacher.dto.request.ClassCreateRequest;
import com.englishsmart.teacher.dto.request.ClassMemberAddRequest;
import com.englishsmart.teacher.dto.request.ClassUpdateRequest;
import com.englishsmart.teacher.dto.response.ApiResponse;
import com.englishsmart.teacher.dto.response.AssignmentResponse;
import com.englishsmart.teacher.dto.response.ClassMemberResponse;
import com.englishsmart.teacher.dto.response.ClassResponse;
import com.englishsmart.teacher.enums.ClassStatus;
import com.englishsmart.teacher.service.ClassService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping({"/api/v1/teacher/classes", "/teacher/classes"})
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Teacher Class Controller", description = "APIs Quản lý lớp học dành cho Giáo viên")
public class ClassController {

    private final ClassService classService;

    @Operation(summary = "Lấy danh sách các lớp học của giáo viên")
    @GetMapping
    public ResponseEntity<ApiResponse<List<ClassResponse>>> getTeacherClasses(
            @RequestParam(name = "teacherId", required = false) Long teacherId,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "status", required = false) ClassStatus status
    ) {
        List<ClassResponse> classes = classService.getTeacherClasses(teacherId, search, status);
        return ResponseEntity.ok(ApiResponse.<List<ClassResponse>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách lớp học thành công")
                .data(classes)
                .build());
    }

    @Operation(summary = "Xem chi tiết một lớp học theo ID")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ClassResponse>> getClassById(@PathVariable("id") Long id) {
        ClassResponse classResponse = classService.getClassById(id);
        return ResponseEntity.ok(ApiResponse.<ClassResponse>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết lớp học thành công")
                .data(classResponse)
                .build());
    }

    @Operation(summary = "Tạo lớp học mới")
    @PostMapping
    public ResponseEntity<ApiResponse<ClassResponse>> createClass(@Valid @RequestBody ClassCreateRequest request) {
        ClassResponse created = classService.createClass(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<ClassResponse>builder()
                .status(HttpStatus.CREATED.value())
                .message("Tạo lớp học mới thành công")
                .data(created)
                .build());
    }

    @Operation(summary = "Cập nhật thông tin lớp học")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ClassResponse>> updateClass(
            @PathVariable("id") Long id,
            @Valid @RequestBody ClassUpdateRequest request
    ) {
        ClassResponse updated = classService.updateClass(id, request);
        return ResponseEntity.ok(ApiResponse.<ClassResponse>builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật lớp học thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Xóa lớp học theo ID")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteClass(@PathVariable("id") Long id) {
        classService.deleteClass(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Xóa lớp học thành công")
                .build());
    }

    @Operation(summary = "Lấy danh sách thành viên/học viên của lớp học")
    @GetMapping("/{id}/members")
    public ResponseEntity<ApiResponse<List<ClassMemberResponse>>> getClassMembers(@PathVariable("id") Long id) {
        List<ClassMemberResponse> members = classService.getClassMembers(id);
        return ResponseEntity.ok(ApiResponse.<List<ClassMemberResponse>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách học viên lớp thành công")
                .data(members)
                .build());
    }

    @Operation(summary = "Thêm học viên vào lớp học")
    @PostMapping("/{id}/members")
    public ResponseEntity<ApiResponse<ClassMemberResponse>> addMember(
            @PathVariable("id") Long id,
            @Valid @RequestBody ClassMemberAddRequest request
    ) {
        ClassMemberResponse member = classService.addMemberToClass(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<ClassMemberResponse>builder()
                .status(HttpStatus.CREATED.value())
                .message("Thêm học viên vào lớp thành công")
                .data(member)
                .build());
    }

    @Operation(summary = "Xóa học viên khỏi lớp học")
    @DeleteMapping("/{id}/members/{userId}")
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @PathVariable("id") Long id,
            @PathVariable("userId") Long userId
    ) {
        classService.removeMemberFromClass(id, userId);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Đã xóa học viên khỏi lớp học")
                .build());
    }

    @Operation(summary = "Lấy danh sách bài tập đã giao của lớp học")
    @GetMapping("/{id}/assignments")
    public ResponseEntity<ApiResponse<List<AssignmentResponse>>> getClassAssignments(@PathVariable("id") Long id) {
        List<AssignmentResponse> assignments = classService.getClassAssignments(id);
        return ResponseEntity.ok(ApiResponse.<List<AssignmentResponse>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bài tập của lớp thành công")
                .data(assignments)
                .build());
    }

    @Operation(summary = "Giao bài tập mới cho lớp học")
    @PostMapping("/{id}/assignments")
    public ResponseEntity<ApiResponse<AssignmentResponse>> createAssignment(
            @PathVariable("id") Long id,
            @RequestParam(name = "teacherId", defaultValue = "2") Long teacherId,
            @Valid @RequestBody AssignmentCreateRequest request
    ) {
        AssignmentResponse assignment = classService.createAssignment(id, teacherId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<AssignmentResponse>builder()
                .status(HttpStatus.CREATED.value())
                .message("Giao bài tập cho lớp thành công")
                .data(assignment)
                .build());
    }
}
