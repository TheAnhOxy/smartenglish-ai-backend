package com.englishsmart.content.entity;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDate;

@Entity
@Table(name = "feature_usage_stats", schema = "content")
@IdClass(FeatureUsageStatId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeatureUsageStat {
    @Id
    @Column(name = "stat_date")
    private LocalDate statDate;

    @Id
    @Column(name = "feature_name", length = 50)
    private String featureName;

    private Integer uniqueUsers;

    private Integer totalSessions;

    private Integer avgDurationSec;

    private Integer premiumOnlyUsers;
}

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
class FeatureUsageStatId implements Serializable {
    private LocalDate statDate;
    private String featureName;
}
