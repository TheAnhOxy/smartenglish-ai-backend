package com.englishsmart.learning.entity;

import com.englishsmart.learning.enums.BadgeCategory;
import com.englishsmart.learning.enums.BadgeRarity;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "badge_definitions", schema = "learning")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BadgeDefinition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính huy hiệu

    @Column(length = 50, unique = true)
    private String slug; // Mã định danh huy hiệu

    @Column(length = 100)
    private String nameVi; // Tên huy hiệu tiếng Việt

    @Column(columnDefinition = "TEXT")
    private String descriptionVi; // Điều kiện và ý nghĩa huy hiệu

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private BadgeCategory category; // Nhóm phân loại huy hiệu

    @Column(length = 50)
    private String conditionType; // Loại logic xét duyệt điều kiện

    private Integer conditionValue; // Mốc giá trị cần đạt để nhận huy hiệu

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private BadgeRarity rarity; // Độ hiếm: common, rare, epic, legendary

    private Integer xpReward; // Điểm kinh nghiệm thưởng khi nhận

    private Integer seriesId; // Bộ sưu tập huy hiệu liên kết

    @OneToMany(mappedBy = "badge", fetch = FetchType.LAZY)
    private List<UserBadge> userBadges;
}
