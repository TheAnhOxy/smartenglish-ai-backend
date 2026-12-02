package com.englishsmart.teacher.controller;

import com.englishsmart.teacher.dto.request.AssignmentCreateRequest;
import com.englishsmart.teacher.dto.request.AssignmentGradeRequest;
import com.englishsmart.teacher.dto.request.AssignmentSubmitRequest;
import com.englishsmart.teacher.dto.request.ClassCreateRequest;
import com.englishsmart.teacher.dto.request.ClassJoinRequest;
import com.englishsmart.teacher.dto.request.ClassMemberAddRequest;
import com.englishsmart.teacher.dto.request.ClassUpdateRequest;
import com.englishsmart.teacher.dto.response.ApiResponse;
import com.englishsmart.teacher.dto.response.AssignmentResponse;
import com.englishsmart.teacher.dto.response.AssignmentSubmissionResponse;
import com.englishsmart.teacher.dto.response.ClassMemberResponse;
import com.englishsmart.teacher.dto.response.ClassResponse;
import com.englishsmart.teacher.dto.response.TeacherQuotaStatusResponse;
import com.englishsmart.teacher.enums.ClassStatus;
import com.englishsmart.teacher.security.AuthenticatedUser;
import com.englishsmart.teacher.security.JwtIdentityService;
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
@RequestMapping("/api/v1/teacher/classes")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Teacher Class Controller", description = "APIs Quản lý lớp học dành cho Giáo viên")
public class ClassController {

    private final ClassService classService;
    private final JwtIdentityService identityService;

    @Operation(summary = "Kiểm tra hạn mức gói dịch vụ & trạng thái tạo lớp của giáo viên hiện tại từ JWT")
    @GetMapping({"/quota", "/teacher-quota"})
    public ResponseEntity<ApiResponse<TeacherQuotaStatusResponse>> getTeacherQuotaStatus(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        AuthenticatedUser user = identityService.requireTeacher(authorization);
        if ("ADMIN".equalsIgnoreCase(user.role())) {
            TeacherQuotaStatusResponse adminQuota = TeacherQuotaStatusResponse.builder()
                    .teacherId(user.id())
                    .planId(999)
                    .planCode("ADMIN")
                    .planName("Quản trị viên (Toàn quyền hệ thống)")
                    .isPremium(true)
                    .status("ACTIVE")
                    .activeClasses(0L)
                    .maxClasses(9999)
                    .canCreateMoreClasses(true)
                    .maxStudentsPerClass(9999)
                    .maxStudents(9999)
                    .aiQuotaMonthly(99999)
                    .build();
            return ResponseEntity.ok(ApiResponse.<TeacherQuotaStatusResponse>builder()
                    .status(HttpStatus.OK.value())
                    .message("Lấy thông tin hạn mức Quản trị viên thành công")
                    .data(adminQuota)
                    .build());
        }
        TeacherQuotaStatusResponse quotaStatus = classService.getTeacherQuotaStatus(user.id());
        return ResponseEntity.ok(ApiResponse.<TeacherQuotaStatusResponse>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thông tin hạn mức thành công")
                .data(quotaStatus)
                .build());
    }

    @Operation(summary = "Lấy danh sách các lớp học của giáo viên đăng nhập")
    @GetMapping
    public ResponseEntity<ApiResponse<List<ClassResponse>>> getTeacherClasses(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(name = "teacherId", required = false) Long teacherId,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "status", required = false) ClassStatus status
    ) {
        AuthenticatedUser user = identityService.requireTeacher(authorization);
        Long targetTeacherId;
        if ("ADMIN".equalsIgnoreCase(user.role())) {
            targetTeacherId = teacherId; // Admin can view specific teacher or all if null
        } else {
            targetTeacherId = user.id(); // Teacher always bound to their own identity
        }

        List<ClassResponse> classes = classService.getTeacherClasses(targetTeacherId, search, status);
        return ResponseEntity.ok(ApiResponse.<List<ClassResponse>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách lớp học thành công")
                .data(classes)
                .build());
    }

    @Operation(summary = "[Admin] Lấy toàn bộ danh sách lớp học trong hệ thống")
    @GetMapping("/admin/all")
    public ResponseEntity<ApiResponse<List<ClassResponse>>> getAllClassesForAdmin(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "status", required = false) ClassStatus status
    ) {
        identityService.requireAdmin(authorization);
        List<ClassResponse> classes = classService.getTeacherClasses(null, search, status);
        return ResponseEntity.ok(ApiResponse.<List<ClassResponse>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy toàn bộ danh sách lớp học thành công")
                .data(classes)
                .build());
    }

    @Operation(summary = "[Admin] Lấy danh sách lớp học của một giáo viên cụ thể")
    @GetMapping("/admin/teachers/{targetTeacherId}")
    public ResponseEntity<ApiResponse<List<ClassResponse>>> getClassesByTeacherForAdmin(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("targetTeacherId") Long targetTeacherId,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "status", required = false) ClassStatus status
    ) {
        identityService.requireAdmin(authorization);
        List<ClassResponse> classes = classService.getTeacherClasses(targetTeacherId, search, status);
        return ResponseEntity.ok(ApiResponse.<List<ClassResponse>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách lớp học theo giáo viên thành công")
                .data(classes)
                .build());
    }

    @Operation(summary = "Xem chi tiết một lớp học theo ID (kiểm tra quyền sở hữu/thành viên)")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ClassResponse>> getClassById(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long id
    ) {
        AuthenticatedUser user = identityService.requireUser(authorization);
        ClassResponse classResponse = classService.getClassById(id, user);
        return ResponseEntity.ok(ApiResponse.<ClassResponse>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết lớp học thành công")
                .data(classResponse)
                .build());
    }

    @Operation(summary = "Tạo lớp học mới (gán teacherId tự động từ JWT)")
    @PostMapping
    public ResponseEntity<ApiResponse<ClassResponse>> createClass(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody ClassCreateRequest request
    ) {
        AuthenticatedUser user = identityService.requireTeacher(authorization);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.role());
        ClassResponse created = classService.createClass(user.id(), isAdmin, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<ClassResponse>builder()
                .status(HttpStatus.CREATED.value())
                .message(created.isPendingReview()
                        ? "Đã tạo lớp học. Lớp sẽ mở cho học viên sau khi quản trị viên duyệt."
                        : "Tạo lớp học mới thành công")
                .data(created)
                .build());
    }

    @Operation(summary = "Cập nhật thông tin lớp học (kiểm tra ownership)")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ClassResponse>> updateClass(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long id,
            @Valid @RequestBody ClassUpdateRequest request
    ) {
        AuthenticatedUser user = identityService.requireTeacher(authorization);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.role());
        ClassResponse updated = classService.updateClass(id, user.id(), isAdmin, request);
        boolean pending = updated.isPendingReview() && updated.getPendingAction() != null;
        HttpStatus status = pending ? HttpStatus.ACCEPTED : HttpStatus.OK;
        return ResponseEntity.status(status).body(ApiResponse.<ClassResponse>builder()
                .status(status.value())
                .message(pending
                        ? "Đã gửi yêu cầu sửa lớp. Thay đổi sẽ được áp dụng sau khi quản trị viên duyệt."
                        : "Cập nhật lớp học thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Chuyển lớp học vào thùng rác (kiểm tra ownership)")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> deleteClass(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long id
    ) {
        AuthenticatedUser user = identityService.requireTeacher(authorization);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.role());
        boolean deleted = classService.deleteClass(id, user.id(), isAdmin);
        if (!deleted) {
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.<java.util.Map<String, Object>>builder()
                    .status(HttpStatus.ACCEPTED.value())
                    .message("Đã gửi yêu cầu xoá lớp. Lớp chỉ bị xoá sau khi quản trị viên duyệt.")
                    .data(java.util.Map.of("pendingReview", true, "action", "DELETE"))
                    .build());
        }
        return ResponseEntity.ok(ApiResponse.<java.util.Map<String, Object>>builder()
                .status(HttpStatus.OK.value())
                .message("Đã chuyển lớp học vào thùng rác")
                .build());
    }

    @Operation(summary = "Thùng rác lớp học (admin: tất cả, giáo viên: lớp của mình)")
    @GetMapping("/trash")
    public ResponseEntity<ApiResponse<List<ClassResponse>>> getTrashedClasses(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        AuthenticatedUser user = identityService.requireTeacher(authorization);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.role());
        return ResponseEntity.ok(ApiResponse.<List<ClassResponse>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thùng rác lớp học thành công")
                .data(classService.getTrashedClasses(user.id(), isAdmin))
                .build());
    }

    @Operation(summary = "Khôi phục lớp học từ thùng rác")
    @PostMapping("/{id}/restore")
    public ResponseEntity<ApiResponse<ClassResponse>> restoreClass(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long id
    ) {
        AuthenticatedUser user = identityService.requireTeacher(authorization);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.role());
        return ResponseEntity.ok(ApiResponse.<ClassResponse>builder()
                .status(HttpStatus.OK.value())
                .message("Khôi phục lớp học thành công")
                .data(classService.restoreClass(id, user.id(), isAdmin))
                .build());
    }

    @Operation(summary = "Xoá vĩnh viễn lớp học đang ở thùng rác")
    @DeleteMapping("/{id}/permanent")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> deleteClassPermanently(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long id
    ) {
        AuthenticatedUser user = identityService.requireTeacher(authorization);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.role());
        classService.deleteClassPermanently(id, user.id(), isAdmin);
        return ResponseEntity.ok(ApiResponse.<java.util.Map<String, Object>>builder()
                .status(HttpStatus.OK.value())
                .message("Đã xoá vĩnh viễn lớp học")
                .build());
    }

    @Operation(summary = "[Admin] Lớp mới và thay đổi lớp đang chờ duyệt")
    @GetMapping("/admin/reviews")
    public ResponseEntity<ApiResponse<List<ClassResponse>>> getPendingClassReviews(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        identityService.requireAdmin(authorization);
        return ResponseEntity.ok(ApiResponse.<List<ClassResponse>>builder()
                .status(HttpStatus.OK.value())
                .message("OK")
                .data(classService.getPendingClassReviews())
                .build());
    }

    @Operation(summary = "[Admin] Số lớp đang chờ duyệt")
    @GetMapping("/admin/reviews/count")
    public ResponseEntity<ApiResponse<java.util.Map<String, Long>>> countPendingClassReviews(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        identityService.requireAdmin(authorization);
        return ResponseEntity.ok(ApiResponse.<java.util.Map<String, Long>>builder()
                .status(HttpStatus.OK.value())
                .message("OK")
                .data(java.util.Map.of("total", classService.countPendingClassReviews()))
                .build());
    }

    @Operation(summary = "[Admin] Duyệt lớp mới hoặc thay đổi lớp đang chờ")
    @PutMapping("/admin/reviews/{id}/approve")
    public ResponseEntity<ApiResponse<ClassResponse>> approveClassReview(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long id) {
        identityService.requireAdmin(authorization);
        return ResponseEntity.ok(ApiResponse.<ClassResponse>builder()
                .status(HttpStatus.OK.value())
                .message("Đã duyệt lớp học")
                .data(classService.approveClassReview(id))
                .build());
    }

    @Operation(summary = "[Admin] Từ chối lớp mới hoặc thay đổi lớp (bắt buộc lý do)")
    @PutMapping("/admin/reviews/{id}/reject")
    public ResponseEntity<ApiResponse<ClassResponse>> rejectClassReview(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long id,
            @RequestBody(required = false) java.util.Map<String, String> body) {
        identityService.requireAdmin(authorization);
        return ResponseEntity.ok(ApiResponse.<ClassResponse>builder()
                .status(HttpStatus.OK.value())
                .message("Đã từ chối")
                .data(classService.rejectClassReview(id, body == null ? null : body.get("reason")))
                .build());
    }

    @Operation(summary = "Lấy danh sách thành viên/học viên của lớp học")
    @GetMapping("/{id}/members")
    public ResponseEntity<ApiResponse<List<ClassMemberResponse>>> getClassMembers(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long id
    ) {
        AuthenticatedUser user = identityService.requireUser(authorization);
        List<ClassMemberResponse> members = classService.getClassMembers(id, user);
        return ResponseEntity.ok(ApiResponse.<List<ClassMemberResponse>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách học viên lớp thành công")
                .data(members)
                .build());
    }

    @Operation(summary = "Thêm học viên vào lớp học (kiểm tra ownership)")
    @PostMapping("/{id}/members")
    public ResponseEntity<ApiResponse<ClassMemberResponse>> addMember(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long id,
            @Valid @RequestBody ClassMemberAddRequest request
    ) {
        AuthenticatedUser user = identityService.requireTeacher(authorization);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.role());
        ClassMemberResponse member = classService.addMemberToClass(id, user.id(), isAdmin, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<ClassMemberResponse>builder()
                .status(HttpStatus.CREATED.value())
                .message("Thêm học viên vào lớp thành công")
                .data(member)
                .build());
    }

    @Operation(summary = "Xóa học viên khỏi lớp học (kiểm tra ownership)")
    @DeleteMapping("/{id}/members/{userId}")
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long id,
            @PathVariable("userId") Long userId
    ) {
        AuthenticatedUser user = identityService.requireTeacher(authorization);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.role());
        classService.removeMemberFromClass(id, userId, user.id(), isAdmin);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Đã xóa học viên khỏi lớp học")
                .build());
    }

    @Operation(summary = "Lấy danh sách bài tập đã giao của lớp học")
    @GetMapping("/{id}/assignments")
    public ResponseEntity<ApiResponse<List<AssignmentResponse>>> getClassAssignments(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long id
    ) {
        AuthenticatedUser user = identityService.requireUser(authorization);
        List<AssignmentResponse> assignments = classService.getClassAssignments(id, user);
        return ResponseEntity.ok(ApiResponse.<List<AssignmentResponse>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bài tập của lớp thành công")
                .data(assignments)
                .build());
    }

    @Operation(summary = "Giao bài tập mới cho lớp học (kiểm tra ownership)")
    @PostMapping("/{id}/assignments")
    public ResponseEntity<ApiResponse<AssignmentResponse>> createAssignment(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long id,
            @Valid @RequestBody AssignmentCreateRequest request
    ) {
        AuthenticatedUser user = identityService.requireTeacher(authorization);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.role());
        AssignmentResponse assignment = classService.createAssignment(id, user.id(), isAdmin, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<AssignmentResponse>builder()
                .status(HttpStatus.CREATED.value())
                .message("Giao bài tập cho lớp thành công")
                .data(assignment)
                .build());
    }

    @Operation(summary = "Học viên nộp bài tập (studentId lấy từ JWT)")
    @PostMapping("/assignments/{assignmentId}/submit")
    public ResponseEntity<ApiResponse<AssignmentSubmissionResponse>> submitAssignment(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("assignmentId") Long assignmentId,
            @Valid @RequestBody AssignmentSubmitRequest request
    ) {
        AuthenticatedUser user = identityService.requireUser(authorization);
        AssignmentSubmissionResponse response = classService.submitAssignment(assignmentId, user.id(), request);
        return ResponseEntity.ok(ApiResponse.<AssignmentSubmissionResponse>builder()
                .status(HttpStatus.OK.value())
                .message("Nộp bài tập thành công")
                .data(response)
                .build());
    }

    @Operation(summary = "Giáo viên xem danh sách các bài nộp của một bài tập (kiểm tra ownership)")
    @GetMapping("/assignments/{assignmentId}/submissions")
    public ResponseEntity<ApiResponse<List<AssignmentSubmissionResponse>>> getAssignmentSubmissions(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("assignmentId") Long assignmentId
    ) {
        AuthenticatedUser user = identityService.requireTeacher(authorization);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.role());
        List<AssignmentSubmissionResponse> submissions = classService.getAssignmentSubmissions(assignmentId, user.id(), isAdmin);
        return ResponseEntity.ok(ApiResponse.<List<AssignmentSubmissionResponse>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bài nộp thành công")
                .data(submissions)
                .build());
    }

    @Operation(summary = "Học viên xem thông tin bài nộp của chính mình (studentId lấy từ JWT)")
    @GetMapping("/assignments/{assignmentId}/my-submission")
    public ResponseEntity<ApiResponse<AssignmentSubmissionResponse>> getStudentSubmission(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("assignmentId") Long assignmentId
    ) {
        AuthenticatedUser user = identityService.requireUser(authorization);
        AssignmentSubmissionResponse submission = classService.getStudentSubmission(assignmentId, user.id());
        return ResponseEntity.ok(ApiResponse.<AssignmentSubmissionResponse>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thông tin bài nộp thành công")
                .data(submission)
                .build());
    }

    @Operation(summary = "Giáo viên chấm điểm và nhận xét bài nộp (kiểm tra ownership, cấm học viên)")
    @PutMapping("/assignments/submissions/{submissionId}/grade")
    public ResponseEntity<ApiResponse<AssignmentSubmissionResponse>> gradeSubmission(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("submissionId") Long submissionId,
            @Valid @RequestBody AssignmentGradeRequest request
    ) {
        AuthenticatedUser user = identityService.requireTeacher(authorization);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.role());
        AssignmentSubmissionResponse graded = classService.gradeSubmission(submissionId, user.id(), isAdmin, request);
        return ResponseEntity.ok(ApiResponse.<AssignmentSubmissionResponse>builder()
                .status(HttpStatus.OK.value())
                .message("Chấm điểm bài nộp thành công")
                .data(graded)
                .build());
    }

    @Operation(summary = "Học viên nhập mã tham gia lớp học (studentId lấy từ JWT)")
    @PostMapping("/join")
    public ResponseEntity<ApiResponse<ClassResponse>> joinClass(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody ClassJoinRequest request
    ) {
        AuthenticatedUser user = identityService.requireUser(authorization);
        ClassResponse classResponse = classService.joinClassByCode(user.id(), request);
        return ResponseEntity.ok(ApiResponse.<ClassResponse>builder()
                .status(HttpStatus.OK.value())
                .message("Tham gia lớp học thành công")
                .data(classResponse)
                .build());
    }

    @Operation(summary = "Lấy danh sách các lớp học mà học viên đã tham gia (studentId lấy từ JWT)")
    @GetMapping("/my-student-classes")
    public ResponseEntity<ApiResponse<List<ClassResponse>>> getStudentJoinedClasses(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        AuthenticatedUser user = identityService.requireUser(authorization);
        List<ClassResponse> classes = classService.getStudentJoinedClasses(user.id());
        return ResponseEntity.ok(ApiResponse.<List<ClassResponse>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách lớp học của học viên thành công")
                .data(classes)
                .build());
    }
}
