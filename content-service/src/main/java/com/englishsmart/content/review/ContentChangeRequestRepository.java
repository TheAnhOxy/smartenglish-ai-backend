package com.englishsmart.content.review;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ContentChangeRequestRepository extends JpaRepository<ContentChangeRequest, Long> {

    Page<ContentChangeRequest> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);

    Page<ContentChangeRequest> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<ContentChangeRequest> findByRequestedByOrderByUpdatedAtDesc(Long requestedBy, Pageable pageable);

    Page<ContentChangeRequest> findByRequestedByAndStatusOrderByUpdatedAtDesc(Long requestedBy, String status, Pageable pageable);

    List<ContentChangeRequest> findByResourceTypeAndResourceIdAndStatus(String resourceType, String resourceId, String status);

    List<ContentChangeRequest> findByRequestedByAndStatusAndRequestPathAndResourceIdIsNull(Long requestedBy, String status, String requestPath);

    long countByStatus(String status);

    @Query("""
            select r from ContentChangeRequest r
            where (:status is null or r.status = :status)
              and (:type is null or r.resourceType = :type)
              and (:requester is null or r.requestedBy = :requester)
            order by r.updatedAt desc""")
    Page<ContentChangeRequest> search(@Param("status") String status, @Param("type") String type,
                                      @Param("requester") Long requester, Pageable pageable);

    @Query("select r.resourceType, count(r) from ContentChangeRequest r where r.status = 'PENDING' and r.requestedBy = :requester group by r.resourceType")
    List<Object[]> countPendingByTypeFor(@Param("requester") Long requester);

    @Query("select r.resourceType, count(r) from ContentChangeRequest r where r.status = 'PENDING' group by r.resourceType")
    List<Object[]> countPendingByType();
}
