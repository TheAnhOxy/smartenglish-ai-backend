package com.englishsmart.social.repository;

import com.englishsmart.social.entity.ViolationReport;
import com.englishsmart.social.enums.ReportContentType;
import com.englishsmart.social.enums.ReportSeverity;
import com.englishsmart.social.enums.ReportStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ViolationReportRepository extends MongoRepository<ViolationReport, String> {

    long countByStatus(ReportStatus status);

    long countBySeverity(ReportSeverity severity);

    List<ViolationReport> findByStatusOrderByCreatedAtDesc(ReportStatus status);

    @Query("{ $and: [ " +
            "?0 != null ? { 'status': ?0 } : { $expr: { $eq: [ 1, 1 ] } }, " +
            "?1 != null ? { 'severity': ?1 } : { $expr: { $eq: [ 1, 1 ] } }, " +
            "?2 != null ? { 'contentType': ?2 } : { $expr: { $eq: [ 1, 1 ] } } " +
            "] }")
    Page<ViolationReport> findWithFilters(ReportStatus status, ReportSeverity severity, ReportContentType contentType, Pageable pageable);
}
