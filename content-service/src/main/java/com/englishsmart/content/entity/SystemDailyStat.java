package com.englishsmart.content.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "system_daily_stats", schema = "content")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemDailyStat {
    @Id
    private LocalDate statDate;

    private Integer dau;

    private Integer newRegistrations;

    private Integer premiumConversions;

    private Integer premiumChurns;

    private Long apiTokenUsage;

    private Integer mau;

    private Integer avgSessionDurationSec;

    @Column(name = "retention_d1", precision = 5, scale = 2)
    private BigDecimal retentionD1;

    @Column(name = "retention_d7", precision = 5, scale = 2)
    private BigDecimal retentionD7;

    @Column(name = "retention_d30", precision = 5, scale = 2)
    private BigDecimal retentionD30;

    @Column(precision = 5, scale = 4)
    private BigDecimal freeToPremiumRate;
}
