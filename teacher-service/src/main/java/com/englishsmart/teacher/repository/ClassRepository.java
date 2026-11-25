package com.englishsmart.teacher.repository;

import com.englishsmart.teacher.entity.ClassEntity;
import com.englishsmart.teacher.enums.ClassStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClassRepository extends JpaRepository<ClassEntity, Long> {

    List<ClassEntity> findByTeacherIdOrderByIdDesc(Long teacherId);

    List<ClassEntity> findByTeacherIdAndStatusOrderByIdDesc(Long teacherId, ClassStatus status);

    long countByTeacherId(Long teacherId);

    long countByTeacherIdAndStatus(Long teacherId, ClassStatus status);

    @org.springframework.data.jpa.repository.Query("select c from ClassEntity c where c.status = com.englishsmart.teacher.enums.ClassStatus.PENDING_APPROVAL or c.pendingAction is not null order by c.pendingSince asc nulls last, c.id asc")
    List<ClassEntity> findPendingReviews();

    @org.springframework.data.jpa.repository.Query("select count(c) from ClassEntity c where c.status = com.englishsmart.teacher.enums.ClassStatus.PENDING_APPROVAL or c.pendingAction is not null")
    long countPendingReviews();

    Optional<ClassEntity> findByJoinCode(String joinCode);

    boolean existsByJoinCode(String joinCode);

    @Query("SELECT c FROM ClassEntity c WHERE (:teacherId IS NULL OR c.teacherId = :teacherId) " +
            "AND (:status IS NULL OR c.status = :status) " +
            "ORDER BY c.id DESC")
    List<ClassEntity> filterClasses(
            @Param("teacherId") Long teacherId,
            @Param("status") ClassStatus status
    );

    @Query("SELECT c FROM ClassEntity c WHERE (:teacherId IS NULL OR c.teacherId = :teacherId) " +
            "AND (:status IS NULL OR c.status = :status) " +
            "AND (LOWER(c.name) LIKE :pattern OR LOWER(c.joinCode) LIKE :pattern) " +
            "ORDER BY c.id DESC")
    List<ClassEntity> searchClassesWithPattern(
            @Param("teacherId") Long teacherId,
            @Param("status") ClassStatus status,
            @Param("pattern") String pattern
    );
}
