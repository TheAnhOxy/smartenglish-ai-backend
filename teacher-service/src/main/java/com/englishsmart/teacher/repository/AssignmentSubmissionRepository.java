package com.englishsmart.teacher.repository;

import com.englishsmart.teacher.entity.AssignmentSubmission;
import com.englishsmart.teacher.enums.SubmissionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssignmentSubmissionRepository extends JpaRepository<AssignmentSubmission, Long> {

    List<AssignmentSubmission> findByAssignmentId(Long assignmentId);

    Optional<AssignmentSubmission> findByAssignmentIdAndStudentId(Long assignmentId, Long studentId);

    long countByAssignmentId(Long assignmentId);

    long countByAssignmentIdAndStatus(Long assignmentId, SubmissionStatus status);

    @Query("SELECT s FROM AssignmentSubmission s WHERE s.assignment.clazz.id = :classId")
    List<AssignmentSubmission> findByClassId(@Param("classId") Long classId);

    @Query("SELECT s FROM AssignmentSubmission s WHERE s.assignment.clazz.id = :classId AND s.studentId = :studentId")
    List<AssignmentSubmission> findByClassIdAndStudentId(@Param("classId") Long classId, @Param("studentId") Long studentId);
}
