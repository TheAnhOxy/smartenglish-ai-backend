package com.englishsmart.learning.entity;

import com.englishsmart.learning.enums.DeckSource;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.List;

@Entity
@Table(name = "decks", schema = "learning")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Deck {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính bộ thẻ

    @Column(nullable = false)
    private Long userId; // Chủ sở hữu bộ thẻ

    @Column(length = 200)
    private String name; // Tên bộ thẻ

    @Column(columnDefinition = "TEXT")
    private String description; // Mô tả chi tiết

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private DeckSource source; // Nguồn gốc hình thành bộ thẻ

    private Boolean isPublic; // Trạng thái chia sẻ công khai

    @Column(name = "is_premium")
    private Boolean isPremium; // Bộ thẻ thuộc gói VIP / PRO

    private Integer cardCount; // Tổng số thẻ đang có

    @Column(length = 20, unique = true)
    private String sharedCode; // Mã chia sẻ công khai

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cloned_from")
    private Deck clonedFrom; // ID bộ thẻ gốc được sao chép

    @Column(length = 20)
    private String targetExam; // Chứng chỉ mục tiêu của bộ thẻ

    @Column(length = 20)
    private String studyMode; // Chế độ học tập chính

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm tạo bộ thẻ

    @OneToMany(mappedBy = "deck", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<DeckCard> cards;
}
