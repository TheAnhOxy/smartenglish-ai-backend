package com.englishsmart.content.entity;

import com.englishsmart.content.enums.PartOfSpeech;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "word_meanings", schema = "content")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WordMeaning {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "word_id", nullable = false)
    private Word word;

    @Column(columnDefinition = "TEXT")
    private String meaningVi;

    @Column(columnDefinition = "TEXT")
    private String meaningEn;

    @Column(columnDefinition = "TEXT")
    private String usageNote;

    private Short sortOrder;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PartOfSpeech partOfSpeech;

    @Column(length = 50)
    private String domain;

    @Column(columnDefinition = "TEXT")
    private String exampleVi;

    @OneToMany(mappedBy = "meaning", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @org.hibernate.annotations.BatchSize(size = 100)
    private List<WordExample> examples;
}
