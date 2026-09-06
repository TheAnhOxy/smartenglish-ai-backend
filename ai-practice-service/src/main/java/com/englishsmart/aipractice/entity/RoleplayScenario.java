package com.englishsmart.aipractice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "roleplay_scenarios", schema = "ai_practice")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoleplayScenario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính kịch bản

    @Column(length = 100)
    private String aiPersona; // Nhân vật AI hóa thân

    @Column(columnDefinition = "TEXT")
    private String openingLine; // Câu mở màn hội thoại của AI

    @Column(columnDefinition = "TEXT")
    private String systemPrompt; // Câu lệnh prompt chỉ đạo hành vi AI

    @Column(length = 5)
    private String cefrLevel; // Trình độ yêu cầu CEFR

    private Boolean isPremium; // Yêu cầu gói Premium

    @OneToMany(mappedBy = "scenario", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<RoleplaySession> sessions;
}
