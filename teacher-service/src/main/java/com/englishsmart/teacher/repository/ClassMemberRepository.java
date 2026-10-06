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

    void deleteByClassIdAndUserId(Long classId, Long userId);
}
