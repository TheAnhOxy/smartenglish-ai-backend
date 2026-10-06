package com.englishsmart.teacher.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeacherQuotaDTO implements Serializable {
    private Long userId;
    private Integer planId;
    private String planCode;
    private String planName;
    private String billingCycle;
    private String status;
    private Boolean isPremium;
    private OffsetDateTime endDate;
    private OffsetDateTime currentPeriodStart;
    private OffsetDateTime currentPeriodEnd;
    private Boolean cancelAtPeriodEnd;
    private Boolean autoRenew;
    private List<String> features;

    // Quota limits
    private Integer maxClasses;
    private Integer maxStudents;
    private Integer aiQuotaMonthly;
    private Integer dailyExamGenerations;
    private Integer dailySpeakingAssessments;

    // Helpers
    public static TeacherQuotaDTO defaultStarterQuota(Long userId) {
        return TeacherQuotaDTO.builder()
                .userId(userId)
                .planId(1)
                .planCode("STARTER")
                .planName("Gói Khởi Đầu (Starter)")
                .status("ACTIVE")
                .isPremium(false)
                .cancelAtPeriodEnd(false)
                .autoRenew(false)
                .maxClasses(3)
                .maxStudents(30)
                .aiQuotaMonthly(50)
                .dailyExamGenerations(5)
                .dailySpeakingAssessments(10)
                .build();
    }
}
