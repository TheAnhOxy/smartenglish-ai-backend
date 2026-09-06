package com.englishsmart.content.entity;

import com.englishsmart.content.enums.CourseType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Entity
@Table(name = "courses", schema = "content")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 200)
    private String titleVi;

    @Column(length = 200)
    private String titleEn;

    @Column(columnDefinition = "TEXT")
    private String descriptionVi;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private CourseType courseType;

    @Column(length = 5)
    private String cefrLevelMin;

    @Column(length = 5)
    private String cefrLevelMax;

    @Column(length = 20)
    private String targetExam;

    @Column(columnDefinition = "TEXT")
    private String thumbnailUrl;

    private Integer totalLessons;

    @Column(precision = 4, scale = 1)
    private BigDecimal estimatedHours;

    private Boolean isPremium;

    private Long createdBy;

    private Boolean isPublished;

    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Lesson> lessons;
}
