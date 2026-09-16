package com.englishsmart.teacher.repository;

import com.englishsmart.teacher.entity.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    @Query("SELECT a FROM Assignment a WHERE a.clazz.id = :classId ORDER BY a.id DESC")
    List<Assignment> findByClassIdOrderByIdDesc(@Param("classId") Long classId);

    List<Assignment> findByTeacherIdOrderByIdDesc(Long teacherId);

    @Query("SELECT COUNT(a) FROM Assignment a WHERE a.clazz.id = :classId")
    long countByClassId(@Param("classId") Long classId);
}
