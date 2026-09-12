package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.CurriculumChapter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CurriculumChapterRepository extends JpaRepository<CurriculumChapter, Long> {

    List<CurriculumChapter> findAllByOrderByChapterNumberAsc();
}
