package com.englishsmart.teacher.repository;

import com.englishsmart.teacher.entity.ClassMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClassMemberRepository extends JpaRepository<ClassMember, Object> {

    List<ClassMember> findByClassIdOrderByJoinedAtDesc(Long classId);

    List<ClassMember> findByUserIdOrderByJoinedAtDesc(Long userId);

    Optional<ClassMember> findByClassIdAndUserId(Long classId, Long userId);

    boolean existsByClassIdAndUserId(Long classId, Long userId);

    long countByClassId(Long classId);

    long countByUserId(Long userId);

    /** Số lớp học viên đang tham gia, không tính lớp đã vào thùng rác. */
    @org.springframework.data.jpa.repository.Query(value = "SELECT COUNT(*) FROM teacher.class_members m JOIN teacher.classes c ON c.id = m.class_id WHERE m.user_id = :userId AND c.deleted_at IS NULL", nativeQuery = true)
    long countActiveClassesByUserId(@org.springframework.data.repository.query.Param("userId") Long userId);

    void deleteByClassIdAndUserId(Long classId, Long userId);
}
