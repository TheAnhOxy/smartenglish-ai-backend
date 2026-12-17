package com.englishsmart.teacher.service;

import com.englishsmart.teacher.dto.request.AssignmentCreateRequest;
import com.englishsmart.teacher.dto.request.AssignmentGradeRequest;
import com.englishsmart.teacher.dto.request.AssignmentSubmitRequest;
import com.englishsmart.teacher.dto.request.ClassCreateRequest;
import com.englishsmart.teacher.dto.request.ClassJoinRequest;
import com.englishsmart.teacher.dto.request.ClassMemberAddRequest;
import com.englishsmart.teacher.dto.request.ClassUpdateRequest;
import com.englishsmart.teacher.dto.response.AssignmentResponse;
import com.englishsmart.teacher.dto.response.AssignmentSubmissionResponse;
import com.englishsmart.teacher.dto.response.ClassMemberResponse;
import com.englishsmart.teacher.dto.response.ClassResponse;
import com.englishsmart.teacher.dto.response.TeacherQuotaStatusResponse;
import com.englishsmart.teacher.enums.ClassStatus;
import com.englishsmart.teacher.security.AuthenticatedUser;

import java.util.List;

public interface ClassService {

    List<ClassResponse> getTeacherClasses(Long teacherId, String search, ClassStatus status);

    ClassResponse getClassById(Long classId, AuthenticatedUser user);

    ClassResponse createClass(Long teacherId, ClassCreateRequest request);

    ClassResponse createClass(Long teacherId, boolean isAdmin, ClassCreateRequest request);

    ClassResponse updateClass(Long classId, Long teacherId, boolean isAdmin, ClassUpdateRequest request);

    /** @return true nếu đã xoá ngay, false nếu chỉ gửi yêu cầu xoá chờ quản trị viên duyệt. */
    boolean deleteClass(Long classId, Long teacherId, boolean isAdmin);

    /** Lớp trong thùng rác: quản trị viên thấy tất cả, giáo viên thấy lớp của mình. */
    List<ClassResponse> getTrashedClasses(Long teacherId, boolean isAdmin);

    ClassResponse restoreClass(Long classId, Long teacherId, boolean isAdmin);

    void deleteClassPermanently(Long classId, Long teacherId, boolean isAdmin);

    /** Lớp mới và thay đổi lớp đang chờ quản trị viên duyệt. */
    List<ClassResponse> getPendingClassReviews();

    long countPendingClassReviews();

    ClassResponse approveClassReview(Long classId);

    ClassResponse rejectClassReview(Long classId, String reason);

    List<ClassMemberResponse> getClassMembers(Long classId, AuthenticatedUser user);

    ClassMemberResponse addMemberToClass(Long classId, Long teacherId, boolean isAdmin, ClassMemberAddRequest request);

    void removeMemberFromClass(Long classId, Long userId, Long teacherId, boolean isAdmin);

    List<AssignmentResponse> getClassAssignments(Long classId, AuthenticatedUser user);

    AssignmentResponse createAssignment(Long classId, Long teacherId, boolean isAdmin, AssignmentCreateRequest request);

    AssignmentSubmissionResponse submitAssignment(Long assignmentId, Long studentId, AssignmentSubmitRequest request);

    List<AssignmentSubmissionResponse> getAssignmentSubmissions(Long assignmentId, Long teacherId, boolean isAdmin);

    AssignmentSubmissionResponse getStudentSubmission(Long assignmentId, Long studentId);

    AssignmentSubmissionResponse gradeSubmission(Long submissionId, Long teacherId, boolean isAdmin, AssignmentGradeRequest request);

    TeacherQuotaStatusResponse getTeacherQuotaStatus(Long teacherId);

    ClassResponse joinClassByCode(Long studentId, ClassJoinRequest request);

    List<ClassResponse> getStudentJoinedClasses(Long studentId);
}
