package com.englishsmart.content.repository;

import com.englishsmart.content.entity.ReadingPassage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReadingPassageRepository extends JpaRepository<ReadingPassage, Long> {

    @Query("""
            SELECT r FROM ReadingPassage r
            WHERE (:search IS NULL OR :search = ''
                   OR LOWER(r.titleVi) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(r.titleEn) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(r.topic) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(r.description) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:topic IS NULL OR :topic = '' OR r.topic = :topic)
              AND (:cefrLevel IS NULL OR :cefrLevel = '' OR r.cefrLevel = :cefrLevel)
              AND (:status IS NULL OR :status = '' OR r.status = :status)
              AND ((:trash = true AND r.deletedAt IS NOT NULL) OR (:trash = false AND r.deletedAt IS NULL))
            """)
    Page<ReadingPassage> findWithFilters(
            @Param("search") String search,
            @Param("topic") String topic,
            @Param("cefrLevel") String cefrLevel,
            @Param("status") String status,
            @Param("trash") boolean trash,
            Pageable pageable
    );

    @Query("SELECT DISTINCT r.topic FROM ReadingPassage r WHERE r.topic IS NOT NULL AND r.topic <> '' AND r.deletedAt IS NULL ORDER BY r.topic ASC")
    List<String> findDistinctTopics();

    @Query("SELECT COUNT(r) FROM ReadingPassage r WHERE r.deletedAt IS NOT NULL")
    long countTrash();
}
