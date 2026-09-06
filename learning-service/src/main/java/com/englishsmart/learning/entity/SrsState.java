package com.englishsmart.learning.entity;

import com.englishsmart.learning.enums.SrsStage;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

@Entity
@Table(name = "srs_states", schema = "learning")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SrsState {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính trạng thái SRS

    @Column(nullable = false)
    private Long userId; // Người dùng sở hữu

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deck_card_id", nullable = false)
    private DeckCard deckCard; // Thẻ học liên kết

    private Integer intervalDays; // Khoảng thời gian lặp lại (ngày)

    private Integer repetitions; // Số lần ôn tập thành công liên tiếp

    @Column(precision = 4, scale = 2)
    private BigDecimal easeFactor; // Hệ số dễ nhớ SM-2

    private LocalDate dueDate; // Ngày đến hạn ôn tiếp theo

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private SrsStage srsStage; // Giai đoạn nhớ thẻ

    private Integer correctCount; // Tổng số lần nhớ đúng

    private Integer incorrectCount; // Tổng số lần quên/sai

    private Integer lapses; // Số lần quên sau khi đã thuộc

    private OffsetDateTime learnedAt; // Thời điểm bắt đầu học thẻ

    private OffsetDateTime masteredAt; // Thời điểm đạt mức thành thạo

    @OneToMany(mappedBy = "srsState", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ReviewLog> reviewLogs;
}
