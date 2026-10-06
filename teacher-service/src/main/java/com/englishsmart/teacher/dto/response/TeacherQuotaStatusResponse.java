package com.englishsmart.teacher.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeacherQuotaStatusResponse implements Serializable {
    private Long teacherId;
    private Integer planId;
    private String planCode;
    private String planName;
    private Boolean isPremium;
    private String status;
    private OffsetDateTime currentPeriodStart;
    private OffsetDateTime currentPeriodEnd;
    private Boolean cancelAtPeriodEnd;
    private Boolean autoRenew;
    private long activeClasses;
    private Integer maxClasses;
    private boolean canCreateMoreClasses;
    private Integer maxStudentsPerClass;
    private Integer maxStudents;
    private Integer aiQuotaMonthly;
}
