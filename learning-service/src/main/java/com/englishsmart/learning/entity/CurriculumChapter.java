package com.englishsmart.learning.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "curriculum_chapters", schema = "learning")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CurriculumChapter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "chapter_number", nullable = false)
    private Integer chapterNumber;

    @Column(name = "title_vi", length = 200, nullable = false)
    private String titleVi;

    @Column(name = "title_en", length = 200)
    private String titleEn;

    @Column(name = "description_vi", columnDefinition = "TEXT")
    private String descriptionVi;

    @Column(name = "target_cefr_level", length = 10)
    private String targetCefrLevel;

    @Column(name = "is_premium")
    private Boolean isPremium;

    @Column(name = "total_xp_reward")
    private Integer totalXpReward;

    @Column(name = "status", length = 20)
    private String status;

    @OneToMany(mappedBy = "chapter", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @ToString.Exclude
    private List<CurriculumUnit> units;
}
