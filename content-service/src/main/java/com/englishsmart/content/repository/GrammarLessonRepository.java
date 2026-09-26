package com.englishsmart.content.repository;

import com.englishsmart.content.entity.GrammarLesson;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GrammarLessonRepository extends JpaRepository<GrammarLesson, Long> {

    @Query("""
            SELECT g FROM GrammarLesson g
            WHERE (:search IS NULL OR :search = ''
                   OR LOWER(g.title) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(g.topic) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(g.description) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(g.formula) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:topic IS NULL OR :topic = '' OR g.topic = :topic)
              AND (:cefrLevel IS NULL OR :cefrLevel = '' OR g.cefrLevel = :cefrLevel)
              AND (:status IS NULL OR :status = '' OR g.status = :status)
              AND ((:trash = true AND g.deletedAt IS NOT NULL) OR (:trash = false AND g.deletedAt IS NULL))
            """)
    Page<GrammarLesson> findWithFilters(
            @Param("search") String search,
            @Param("topic") String topic,
            @Param("cefrLevel") String cefrLevel,
            @Param("status") String status,
            @Param("trash") boolean trash,
            Pageable pageable
    );

    @Query("SELECT DISTINCT g.topic FROM GrammarLesson g WHERE g.topic IS NOT NULL AND g.topic <> '' AND g.deletedAt IS NULL ORDER BY g.topic ASC")
    List<String> findDistinctTopics();

    @Query("SELECT COUNT(g) FROM GrammarLesson g WHERE g.deletedAt IS NOT NULL")
    long countTrash();
}
