package com.englishsmart.content.entity;

import com.englishsmart.content.enums.LessonType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;

@Entity
@Table(name = "lessons", schema = "content")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Lesson {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(length = 200)
    private String titleVi;

    @Column(length = 200)
    private String titleEn;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private LessonType lessonType;

    private Short position;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Object contentBlocks;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "bigint[]")
    private List<Long> vocabWordIds;

    private Integer xpReward;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prerequisite_lesson_id")
    private Lesson prerequisiteLesson;

    private Short estimatedMin;

    private Boolean isFreePreview;
}
