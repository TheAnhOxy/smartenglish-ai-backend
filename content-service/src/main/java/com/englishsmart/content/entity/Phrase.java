package com.englishsmart.content.entity;

import com.englishsmart.content.enums.PhraseType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "phrases", schema = "content")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Phrase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String phraseEn;

    @Column(columnDefinition = "TEXT")
    private String phraseVi;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PhraseType phraseType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "anchor_word_id")
    private Word anchorWord;

    @Column(length = 5)
    private String cefrLevel;

    @Column(columnDefinition = "TEXT")
    private String exampleEn;

    @Column(columnDefinition = "TEXT")
    private String exampleVi;

    private Boolean isApproved;
}
