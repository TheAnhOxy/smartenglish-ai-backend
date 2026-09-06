package com.englishsmart.content.entity;

import com.englishsmart.content.enums.ExampleSource;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;

@Entity
@Table(name = "word_examples", schema = "content")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WordExample {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "word_id", nullable = false)
    private Word word;

    @Column(columnDefinition = "TEXT")
    private String sentenceEn;

    @Column(columnDefinition = "TEXT")
    private String sentenceVi;

    @Column(length = 20)
    private String difficulty;

    @Column(length = 5)
    private String cefrLevel;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ExampleSource source;

    @Column(columnDefinition = "TEXT")
    private String audioUrl;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meaning_id")
    private WordMeaning meaning;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> grammarHighlight;

    private Boolean isFeatured;
}
