package com.englishsmart.content.repository;

import com.englishsmart.content.entity.PronunciationLesson;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PronunciationLessonRepository extends JpaRepository<PronunciationLesson, Long> {

    @Query("""
            SELECT p FROM PronunciationLesson p
            WHERE (:search IS NULL OR :search = ''
                   OR LOWER(p.title) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(p.ipaSymbol) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(p.category) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:category IS NULL OR :category = '' OR p.category = :category)
              AND (:cefrLevel IS NULL OR :cefrLevel = '' OR p.cefrLevel = :cefrLevel)
              AND (:status IS NULL OR :status = '' OR p.status = :status)
              AND ((:trash = true AND p.deletedAt IS NOT NULL) OR (:trash = false AND p.deletedAt IS NULL))
            """)
    Page<PronunciationLesson> findWithFilters(
            @Param("search") String search,
            @Param("category") String category,
            @Param("cefrLevel") String cefrLevel,
            @Param("status") String status,
            @Param("trash") boolean trash,
            Pageable pageable
    );

    @Query("SELECT COUNT(p) FROM PronunciationLesson p WHERE p.deletedAt IS NOT NULL")
    long countTrash();
}

