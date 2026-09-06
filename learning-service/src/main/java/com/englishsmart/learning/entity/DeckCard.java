package com.englishsmart.learning.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;

@Entity
@Table(name = "deck_cards", schema = "learning")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeckCard {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính thẻ học

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deck_id", nullable = false)
    private Deck deck; // Bộ thẻ trực thuộc

    private Long wordId; // ID từ vựng gốc liên kết (nếu có)

    @Column(columnDefinition = "TEXT")
    private String customFront; // Nội dung tùy biến mặt trước

    @Column(columnDefinition = "TEXT")
    private String customBack; // Nội dung tùy biến mặt sau

    @Column(columnDefinition = "TEXT")
    private String userNote; // Ghi chú cá nhân

    private Short position; // Thứ tự xuất hiện trong bộ thẻ

    private Boolean isSuspended; // Tạm dừng ôn tập thẻ này

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> tags; // Nhãn phân loại thẻ

    @Column(columnDefinition = "TEXT")
    private String imageOverrideUrl; // Ảnh tùy chỉnh ghi đè ảnh mặc định

    @OneToMany(mappedBy = "deckCard", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<SrsState> srsStates;
}
