package com.englishsmart.content.repository;

import com.englishsmart.content.entity.Lesson;
import com.englishsmart.content.enums.LessonType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LessonRepository extends JpaRepository<Lesson, Long> {

    List<Lesson> findByLessonType(LessonType lessonType);

    List<Lesson> findByCourseIdOrderByPositionAsc(Long courseId);

    List<Lesson> findAllByOrderByCourseIdAscPositionAsc();

    @Query("SELECT l FROM Lesson l WHERE l.lessonType = :lessonType AND (:courseId IS NULL OR l.course.id = :courseId)")
    List<Lesson> findByLessonTypeAndCourseId(@Param("lessonType") LessonType lessonType, @Param("courseId") Long courseId);
}

