package com.englishsmart.learning.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.io.Serializable;
import java.time.OffsetDateTime;

@Entity
@Table(name = "user_badges", schema = "learning")
@IdClass(UserBadgeId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserBadge {
    @Id
    @Column(name = "user_id")
    private Long userId; // ID người dùng sở hữu

    @Id
    @Column(name = "badge_id")
    private Long badgeId; // ID huy hiệu

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "badge_id", insertable = false, updatable = false)
    private BadgeDefinition badge;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime earnedAt; // Thời điểm nhận huy hiệu

    private Boolean isFeatured; // Cờ ghim huy hiệu lên hồ sơ
}

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
class UserBadgeId implements Serializable {
    private Long userId;
    private Long badgeId;
}
