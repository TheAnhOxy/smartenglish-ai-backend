package com.englishsmart.aipractice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "nfc_tags", schema = "ai_practice")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NfcTag {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính định danh tag

    @Column(nullable = false)
    private Long userId; // Người sở hữu thẻ NFC

    @Column(nullable = false, unique = true, length = 100)
    private String nfcUid; // Mã phần cứng chip NFC

    private Long wordId; // Từ vựng gắn với thẻ

    @Column(length = 100)
    private String label; // Tên vật dụng dán thẻ (ví dụ: Tủ lạnh)

    private Integer tapCount; // Số lần đã chạm thẻ

    private OffsetDateTime lastTappedAt; // Lần chạm thẻ gần nhất

    @Column(length = 100)
    private String locationHint; // Gợi ý vị trí đặt vật thể ngoài đời

    private Long deckId; // Bộ thẻ Flashcard nạp từ vào vòng ôn
}
