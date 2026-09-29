package com.englishsmart.aipractice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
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

    @Column(length = 200)
    private String titleEn; // Tiêu đề tiếng Anh (VD: Greeting a new colleague)

    @Column(length = 200)
    private String titleVi; // Tiêu đề tiếng Việt (VD: Chào hỏi đồng nghiệp mới)

    @Column(columnDefinition = "TEXT")
    private String descriptionEn; // Bối cảnh chi tiết tiếng Anh

    @Column(columnDefinition = "TEXT")
    private String descriptionVi; // Bối cảnh chi tiết tiếng Việt

    @Column(length = 50)
    private String category; // Chủ đề: Công việc, Đời sống, Du lịch, Luyện thi...

    @Column(length = 5)
    private String cefrLevel; // Trình độ CEFR: A1, A2, B1, B2, C1, C2

    @Column(length = 100)
    private String aiPersona; // Tên/Vai trò AI hóa thân

    @Column(length = 100)
    private String partnerName; // Tên nhân vật AI đối tác (VD: Patricia)

    @Column(length = 150)
    private String partnerRole; // Chức danh vai trò đối tác (VD: New Colleague)

    @Column(columnDefinition = "TEXT")
    private String partnerAvatarUrl; // URL avatar đối tác

    @Column(columnDefinition = "TEXT")
    private String openingLine; // Câu mở màn hội thoại của AI

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> suggestedKeywords; // Danh sách từ/cụm từ gợi ý học viên nên dùng

    @Column(columnDefinition = "TEXT")
    private String userGuideText; // Hướng dẫn học viên lượt nói

    @Column(columnDefinition = "TEXT")
    private String systemPrompt; // Câu lệnh prompt chỉ đạo hành vi Gemini AI

    @Column(length = 50)
    private String defaultVoice; // Giọng AI mặc định: us_harper, us_daniel, us_hannah...

    @Column(length = 20)
    private String defaultSpeed; // Tốc độ mặc định: slow, normal, fast

    private Boolean allowAutoEnd; // Cho phép AI tự kết thúc hội thoại khi xong

    @Column(columnDefinition = "TEXT")
    private String imageUrl; // Ảnh bìa minh họa bối cảnh (lưu trên S3)

    private Boolean isPremium; // Yêu cầu gói Premium

    private Boolean isPublished; // Trạng thái xuất bản

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    private OffsetDateTime updatedAt;

    @OneToMany(mappedBy = "scenario", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<RoleplaySession> sessions;
}
