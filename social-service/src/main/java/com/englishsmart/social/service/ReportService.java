package com.englishsmart.social.service;

import com.englishsmart.social.dto.request.BulkResolveReportRequest;
import com.englishsmart.social.dto.request.CreateReportRequest;
import com.englishsmart.social.dto.request.ResolveReportRequest;
import com.englishsmart.social.dto.response.AdminReportResponseDTO;
import com.englishsmart.social.dto.response.AdminReportStatsDTO;

import java.util.List;
import java.util.Map;

public interface ReportService {

    List<AdminReportResponseDTO> getReports(String search, String status, String severity, String contentType, int page, int size);

    long getTotalReportsCount(String search, String status, String severity, String contentType);

    AdminReportStatsDTO getReportStats();

    AdminReportResponseDTO getReportById(String id);

    AdminReportResponseDTO createReport(CreateReportRequest req);

    AdminReportResponseDTO resolveReport(String id, ResolveReportRequest req);

    Map<String, Object> bulkResolveReports(BulkResolveReportRequest req);
}
