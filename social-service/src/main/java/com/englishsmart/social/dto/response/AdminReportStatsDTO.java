package com.englishsmart.social.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminReportStatsDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private long pendingCount;
    private long resolvedCount;
    private double violationRate;
    private long totalReports;
}
