package com.englishsmart.content.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "topics", schema = "content")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Topic {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String slug;

    @Column(length = 100)
    private String nameVi;

    @Column(length = 100)
    private String nameEn;

    @Column(length = 10)
    private String iconEmoji;

    @Column(length = 7)
    private String colorHex;

    private Short sortOrder;

    private Boolean isActive;

    @Column(name = "is_premium")
    private Boolean isPremium;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Topic parent;

    @Column(length = 5)
    private String difficultyLevel;

    @Column(columnDefinition = "TEXT")
    private String imageUrl;

    private Integer wordCount;

    @OneToMany(mappedBy = "parent", fetch = FetchType.LAZY)
    private List<Topic> subTopics;

    @OneToMany(mappedBy = "topic", fetch = FetchType.LAZY)
    private List<Word> words;
}
