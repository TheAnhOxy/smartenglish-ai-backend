package com.englishsmart.learning.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "curriculum_units", schema = "learning")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CurriculumUnit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chapter_id", nullable = false)
    @ToString.Exclude
    private CurriculumChapter chapter;

    @Column(name = "unit_number", nullable = false)
    private Integer unitNumber;

    @Column(name = "unit_code", length = 50, nullable = false)
    private String unitCode;

    @Column(name = "title_vi", length = 200, nullable = false)
    private String titleVi;

    @Column(name = "title_en", length = 200)
    private String titleEn;

    @Column(name = "description_vi", columnDefinition = "TEXT")
    private String descriptionVi;

    @Column(name = "is_premium")
    private Boolean isPremium;

    @Column(name = "status", length = 20)
    private String status;

    @Column(name = "icon_type", length = 20)
    private String iconType;

    @Column(name = "total_lessons")
    private Integer totalLessons;

    @Column(name = "completed_lessons")
    private Integer completedLessons;

    @Column(name = "xp_reward")
    private Integer xpReward;

    @OneToMany(mappedBy = "unit", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @ToString.Exclude
    private List<CurriculumLesson> lessons;
}
