package com.englishsmart.content.entity;

import com.englishsmart.content.enums.PartOfSpeech;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "words", schema = "content")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Word {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String word;

    @Column(name = "word_lower", insertable = false, updatable = false, length = 200)
    private String wordLower;

    @Column(name = "ipa_us", length = 200)
    private String ipaUs;

    @Column(name = "ipa_uk", length = 200)
    private String ipaUk;

    @Column(name = "audio_us_url", columnDefinition = "TEXT")
    private String audioUsUrl;

    @Column(name = "audio_uk_url", columnDefinition = "TEXT")
    private String audioUkUrl;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PartOfSpeech partOfSpeech;

    @Column(length = 5)
    private String cefrLevel;

    private Integer frequencyRank;

    @Column(columnDefinition = "TEXT")
    private String imageUrl;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "topic_id")
    private Topic topic;

    private Boolean isSystem;

    private Boolean isApproved;

    @Column(length = 100)
    private String syllables;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> phonemeList;

    @Column(precision = 3, scale = 2)
    private BigDecimal difficultyScore;

    private Boolean isIrregularVerb;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> verbForms;

    @Column(length = 200)
    private String pluralForm;

    @Column(length = 20)
    private String register;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> tags;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<Object> exercises;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @OneToMany(mappedBy = "word", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @org.hibernate.annotations.BatchSize(size = 100)
    private List<WordMeaning> meanings;

    @OneToMany(mappedBy = "word", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @org.hibernate.annotations.BatchSize(size = 100)
    private List<WordExample> examples;

    @OneToMany(mappedBy = "anchorWord", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @org.hibernate.annotations.BatchSize(size = 100)
    private List<Phrase> phrases;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    public boolean isDeleted() {
        return deletedAt != null;
    }
}
