package com.englishsmart.teacher.controller;

import com.englishsmart.teacher.dto.request.AssignmentGradeRequest;
import com.englishsmart.teacher.dto.request.AssignmentSubmitRequest;
import com.englishsmart.teacher.dto.request.ClassCreateRequest;
import com.englishsmart.teacher.dto.request.ClassUpdateRequest;
import com.englishsmart.teacher.dto.response.AssignmentResponse;
import com.englishsmart.teacher.dto.response.AssignmentSubmissionResponse;
import com.englishsmart.teacher.dto.response.ClassResponse;
import com.englishsmart.teacher.exception.ForBiddenException;
import com.englishsmart.teacher.exception.GlobalExceptionHandling;
import com.englishsmart.teacher.security.AuthenticatedUser;
import com.englishsmart.teacher.security.JwtIdentityService;
import com.englishsmart.teacher.service.ClassService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ClassOwnershipControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ClassService classService;

    @Mock
    private JwtIdentityService identityService;

    @InjectMocks
    private ClassController classController;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(classController)
                .setControllerAdvice(new GlobalExceptionHandling())
                .build();
    }

    @Test
    @DisplayName("1. Không có token -> 401 Unauthorized")
    void missingToken_Returns401() throws Exception {
        when(identityService.requireTeacher(null))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Yêu cầu đăng nhập"));

        mockMvc.perform(get("/api/v1/teacher/classes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("2. Teacher xem danh sách lớp của chính mình -> 200 OK")
    void teacher_GetsOwnClasses_Returns200() throws Exception {
        when(identityService.requireTeacher("Bearer valid-teacher-token"))
                .thenReturn(new AuthenticatedUser(200L, "TEACHER", "Teacher John"));
        when(classService.getTeacherClasses(eq(200L), isNull(), isNull()))
                .thenReturn(List.of(ClassResponse.builder().id(1L).name("Lớp IELTS 6.5").teacherId(200L).build()));

        mockMvc.perform(get("/api/v1/teacher/classes")
                        .header("Authorization", "Bearer valid-teacher-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data[0].teacherId").value(200));
    }

    @Test
    @DisplayName("3. Teacher A sửa/xóa lớp của Teacher B -> 403 Forbidden")
    void teacherA_ModifiesTeacherBClass_Returns403() throws Exception {
        when(identityService.requireTeacher("Bearer teacher-a-token"))
                .thenReturn(new AuthenticatedUser(201L, "TEACHER", "Teacher A"));
        when(classService.updateClass(eq(99L), eq(201L), eq(false), any(ClassUpdateRequest.class)))
                .thenThrow(new ForBiddenException("Bạn không phải giáo viên phụ trách lớp học này!"));

        ClassUpdateRequest request = ClassUpdateRequest.builder().name("Tên mới").build();

        mockMvc.perform(put("/api/v1/teacher/classes/99")
                        .header("Authorization", "Bearer teacher-a-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Bạn không phải giáo viên phụ trách lớp học này!"));
    }

    @Test
    @DisplayName("4. Student gọi API chấm điểm (grade) -> 403 Forbidden")
    void student_CallsGradeApi_Returns403() throws Exception {
        when(identityService.requireTeacher("Bearer student-token"))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "Yêu cầu quyền Giáo viên (TEACHER) hoặc Quản trị viên (ADMIN)"));

        AssignmentGradeRequest gradeReq = AssignmentGradeRequest.builder()
                .score(BigDecimal.valueOf(9.0))
                .feedbackText("Rất tốt")
                .build();

        mockMvc.perform(put("/api/v1/teacher/classes/assignments/submissions/50/grade")
                        .header("Authorization", "Bearer student-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(gradeReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @DisplayName("5. Teacher A chấm submission lớp của Teacher B -> 403 Forbidden")
    void teacherA_GradesTeacherBSubmission_Returns403() throws Exception {
        when(identityService.requireTeacher("Bearer teacher-a-token"))
                .thenReturn(new AuthenticatedUser(201L, "TEACHER", "Teacher A"));
        when(classService.gradeSubmission(eq(50L), eq(201L), eq(false), any(AssignmentGradeRequest.class)))
                .thenThrow(new ForBiddenException("Bạn không phải giáo viên phụ trách lớp học này!"));

        AssignmentGradeRequest gradeReq = AssignmentGradeRequest.builder()
                .score(BigDecimal.valueOf(8.5))
                .build();

        mockMvc.perform(put("/api/v1/teacher/classes/assignments/submissions/50/grade")
                        .header("Authorization", "Bearer teacher-a-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(gradeReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @DisplayName("6. Student không thuộc lớp nộp bài tập -> 403 Forbidden")
    void student_NotEnrolled_SubmitsAssignment_Returns403() throws Exception {
        when(identityService.requireUser("Bearer student-token"))
                .thenReturn(new AuthenticatedUser(301L, "STUDENT", "Student Not Enrolled"));
        when(classService.submitAssignment(eq(10L), eq(301L), any(AssignmentSubmitRequest.class)))
                .thenThrow(new ForBiddenException("Bạn không phải thành viên của lớp học này!"));

        AssignmentSubmitRequest submitReq = AssignmentSubmitRequest.builder()
                .submissionText("Bài làm của tôi")
                .build();

        mockMvc.perform(post("/api/v1/teacher/classes/assignments/10/submit")
                        .header("Authorization", "Bearer student-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @DisplayName("7. Admin có quyền xem tất cả các lớp qua endpoint admin -> 200 OK")
    void admin_GetsAllClasses_Returns200() throws Exception {
        when(identityService.requireAdmin("Bearer admin-token"))
                .thenReturn(new AuthenticatedUser(1L, "ADMIN", "Administrator"));
        when(classService.getTeacherClasses(isNull(), isNull(), isNull()))
                .thenReturn(List.of(
                        ClassResponse.builder().id(1L).name("Lớp 1").teacherId(101L).build(),
                        ClassResponse.builder().id(2L).name("Lớp 2").teacherId(102L).build()
                ));

        mockMvc.perform(get("/api/v1/teacher/classes/admin/all")
                        .header("Authorization", "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data.length()").value(2));
    }
}
