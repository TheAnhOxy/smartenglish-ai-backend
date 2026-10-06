package com.englishsmart.teacher.service;

import com.englishsmart.teacher.dto.request.AssignmentCreateRequest;
import com.englishsmart.teacher.dto.request.AssignmentGradeRequest;
import com.englishsmart.teacher.dto.request.AssignmentSubmitRequest;
import com.englishsmart.teacher.dto.request.ClassCreateRequest;
import com.englishsmart.teacher.dto.request.ClassMemberAddRequest;
import com.englishsmart.teacher.dto.request.ClassUpdateRequest;
import com.englishsmart.teacher.dto.response.AssignmentResponse;
import com.englishsmart.teacher.dto.response.AssignmentSubmissionResponse;
import com.englishsmart.teacher.dto.response.ClassMemberResponse;
import com.englishsmart.teacher.dto.response.ClassResponse;
import com.englishsmart.teacher.dto.response.TeacherQuotaStatusResponse;
import com.englishsmart.teacher.enums.ClassStatus;

import java.util.List;

public interface ClassService {

    List<ClassResponse> getTeacherClasses(Long teacherId, String search, ClassStatus status);

    ClassResponse getClassById(Long classId);

    ClassResponse createClass(ClassCreateRequest request);

    ClassResponse updateClass(Long classId, ClassUpdateRequest request);

    void deleteClass(Long classId);

    List<ClassMemberResponse> getClassMembers(Long classId);

    ClassMemberResponse addMemberToClass(Long classId, ClassMemberAddRequest request);

    void removeMemberFromClass(Long classId, Long userId);

    List<AssignmentResponse> getClassAssignments(Long classId);

    AssignmentResponse createAssignment(Long classId, Long teacherId, AssignmentCreateRequest request);

    AssignmentSubmissionResponse submitAssignment(Long assignmentId, AssignmentSubmitRequest request);

    List<AssignmentSubmissionResponse> getAssignmentSubmissions(Long assignmentId, Long teacherId);

    AssignmentSubmissionResponse getStudentSubmission(Long assignmentId, Long studentId);

    AssignmentSubmissionResponse gradeSubmission(Long submissionId, Long teacherId, AssignmentGradeRequest request);

    TeacherQuotaStatusResponse getTeacherQuotaStatus(Long teacherId);

    ClassResponse joinClassByCode(com.englishsmart.teacher.dto.request.ClassJoinRequest request);

    List<ClassResponse> getStudentJoinedClasses(Long studentId);
}
