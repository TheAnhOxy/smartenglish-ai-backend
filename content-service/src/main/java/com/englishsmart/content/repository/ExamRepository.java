package com.englishsmart.content.repository;

import com.englishsmart.content.entity.Exam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamRepository extends JpaRepository<Exam, Long> {

    @Query("""
        SELECT e FROM Exam e
        WHERE ((:trash = true AND e.deletedAt IS NOT NULL) OR (:trash = false AND e.deletedAt IS NULL))
          AND (:search IS NULL OR :search = ''
               OR LOWER(e.title) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(e.description) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(e.category) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(e.authorName) LIKE LOWER(CONCAT('%', :search, '%')))
          AND (:category IS NULL OR :category = '' OR e.category = :category)
          AND (:cefrLevel IS NULL OR :cefrLevel = '' OR e.cefrLevel = :cefrLevel)
          AND (:status IS NULL OR :status = '' OR e.status = :status)
    """)
    Page<Exam> findWithFilters(
            @Param("search")    String search,
            @Param("category")  String category,
            @Param("cefrLevel") String cefrLevel,
            @Param("status")    String status,
            @Param("trash")     boolean trash,
            Pageable pageable
    );

    @Query("SELECT COUNT(e) FROM Exam e WHERE e.deletedAt IS NOT NULL")
    long countTrash();

    @Query("SELECT DISTINCT e.category FROM Exam e WHERE e.category IS NOT NULL AND e.category <> '' AND e.deletedAt IS NULL ORDER BY e.category ASC")
    List<String> findDistinctCategories();

    Optional<Exam> findByIdAndStatusIgnoreCaseAndDeletedAtIsNull(Long id, String status);

    Optional<Exam> findFirstByCategoryIgnoreCaseAndStatusIgnoreCaseAndDeletedAtIsNullOrderByIdDesc(String category, String status);

    @Query("SELECT DISTINCT e.category FROM Exam e WHERE e.category IS NOT NULL AND e.category <> '' AND LOWER(e.status) = 'published' AND e.deletedAt IS NULL ORDER BY e.category ASC")
    List<String> findDistinctPublishedCategories();

    Optional<Exam> findFirstByTitleAndDeletedAtIsNull(String title);

    List<Exam> findByDeletedAtIsNull();
}
