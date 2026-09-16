package com.englishsmart.teacher.service;

import com.englishsmart.teacher.dto.request.AssignmentCreateRequest;
import com.englishsmart.teacher.dto.request.ClassCreateRequest;
import com.englishsmart.teacher.dto.request.ClassMemberAddRequest;
import com.englishsmart.teacher.dto.request.ClassUpdateRequest;
import com.englishsmart.teacher.dto.response.AssignmentResponse;
import com.englishsmart.teacher.dto.response.ClassMemberResponse;
import com.englishsmart.teacher.dto.response.ClassResponse;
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
}
