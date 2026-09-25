package com.englishsmart.content.repository;

import com.englishsmart.content.entity.AiContent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AiContentRepository extends JpaRepository<AiContent, String> {

    @Query("""
            SELECT a FROM AiContent a
            WHERE (:search IS NULL OR :search = ''
                   OR LOWER(a.title) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(a.content) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:type IS NULL OR :type = '' OR :type = 'all' OR a.type = :type
                   OR (:type = 'toeic' AND (a.type LIKE 'toeic%' OR a.type LIKE 'cloze%')))
              AND (:status IS NULL OR :status = '' OR :status = 'all' OR a.status = :status)
              AND (:createdBy IS NULL OR :createdBy = '' OR LOWER(a.createdBy) = LOWER(:createdBy))
              AND ((:trash = true AND (a.deletedAt IS NOT NULL OR a.status = 'DELETED'))
                   OR (:trash = false AND a.deletedAt IS NULL AND a.status <> 'DELETED'))
            """)
    Page<AiContent> findWithFilters(
            @Param("search") String search,
            @Param("type") String type,
            @Param("status") String status,
            @Param("createdBy") String createdBy,
            @Param("trash") boolean trash,
            Pageable pageable
    );

    @Query("SELECT COUNT(a) FROM AiContent a WHERE a.deletedAt IS NOT NULL OR a.status = 'DELETED'")
    long countTrash();

    @Query("SELECT COUNT(a) FROM AiContent a WHERE a.status = 'PENDING_REVIEW' AND a.deletedAt IS NULL")
    long countPending();

    @Query("SELECT COUNT(a) FROM AiContent a WHERE a.status = 'APPROVED' AND a.deletedAt IS NULL")
    long countApproved();

    List<AiContent> findByTypeAndStatusAndDeletedAtIsNull(String type, String status);
}
