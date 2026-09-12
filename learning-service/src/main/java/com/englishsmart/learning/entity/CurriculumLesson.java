package com.englishsmart.learning.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "curriculum_lessons", schema = "learning")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CurriculumLesson {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unit_id")
    @ToString.Exclude
    private CurriculumUnit unit;

    @Column(name = "lesson_code", length = 50, nullable = false)
    private String lessonCode;

    @Column(name = "title_vi", length = 200, nullable = false)
    private String titleVi;

    @Column(name = "title_en", length = 200)
    private String titleEn;

    @Column(name = "chapter_title_vi", length = 200)
    private String chapterTitleVi;

    @Column(name = "cefr_level", length = 10)
    private String cefrLevel;

    @Column(name = "xp_reward")
    private Integer xpReward;

    @Column(name = "estimated_min")
    private Integer estimatedMin;

    @Column(name = "summary_vi", columnDefinition = "TEXT")
    private String summaryVi;

    @Column(name = "grammar_notes_json", columnDefinition = "TEXT")
    private String grammarNotesJson;

    @Column(name = "vocabulary_list_json", columnDefinition = "TEXT")
    private String vocabularyListJson;

    @Column(name = "dialogues_json", columnDefinition = "TEXT")
    private String dialoguesJson;

    @Column(name = "practice_questions_json", columnDefinition = "TEXT")
    private String practiceQuestionsJson;
}
