package com.englishsmart.learning.entity;

import com.englishsmart.learning.enums.ExamAttemptStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

@Entity
@Table(name = "exam_attempts", schema = "learning")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "exam_id", nullable = false)
    private Long examId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExamAttemptStatus status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "exam_snapshot", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> examSnapshot;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private Map<String, String> answers = new LinkedHashMap<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private Set<String> bookmarks = new LinkedHashSet<>();

    @Column(name = "started_at", nullable = false)
    private OffsetDateTime startedAt;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Column(name = "submitted_at")
    private OffsetDateTime submittedAt;

    @Column(name = "time_spent_seconds", nullable = false)
    @Builder.Default
    private Integer timeSpentSeconds = 0;

    @Column(name = "score_percentage", precision = 5, scale = 2)
    private BigDecimal scorePercentage;

    @Column(name = "listening_score")
    @Builder.Default
    private Integer listeningScore = 0;

    @Column(name = "reading_score")
    @Builder.Default
    private Integer readingScore = 0;

    @Column(name = "total_score")
    @Builder.Default
    private Integer totalScore = 0;

    @Column(name = "correct_answers")
    private Integer correctAnswers;

    @Column(name = "wrong_answers")
    private Integer wrongAnswers;

    @Column(name = "unanswered")
    private Integer unanswered;

    @Column(name = "xp_earned", nullable = false)
    @Builder.Default
    private Integer xpEarned = 0;

    @Column(name = "reward_date")
    private LocalDate rewardDate;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "skill_breakdown", columnDefinition = "jsonb")
    private Map<String, Object> skillBreakdown;

    @Column(name = "cefr_level", length = 10)
    private String cefrLevel;

    @Version
    @Column(nullable = false)
    @Builder.Default
    private Long version = 0L;
}
