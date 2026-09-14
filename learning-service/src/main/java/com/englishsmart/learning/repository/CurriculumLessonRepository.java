package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.CurriculumLesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CurriculumLessonRepository extends JpaRepository<CurriculumLesson, Long> {

    Optional<CurriculumLesson> findByLessonCode(String lessonCode);

    List<CurriculumLesson> findByUnitId(Long unitId);
}
