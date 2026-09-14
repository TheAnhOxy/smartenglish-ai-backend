package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.CurriculumUnit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CurriculumUnitRepository extends JpaRepository<CurriculumUnit, Long> {

    List<CurriculumUnit> findByChapterIdOrderByUnitNumberAsc(Long chapterId);

    Optional<CurriculumUnit> findByUnitCode(String unitCode);
}
