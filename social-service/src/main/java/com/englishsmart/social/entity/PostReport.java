package com.englishsmart.social.entity;

import com.englishsmart.social.enums.ReportReason;
import com.englishsmart.social.enums.ReportStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "post_reports", schema = "social")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PostReport {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính báo cáo

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id")
    private CommunityPost post; // Bài viết bị báo cáo (nếu có)

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comment_id")
    private PostComment comment; // Bình luận bị báo cáo (nếu có)

    @Column(nullable = false)
    private Long reporterId; // Người gửi đơn báo cáo

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private ReportReason reason; // Lý do vi phạm

    @Column(columnDefinition = "TEXT")
    private String note; // Mô tả chi tiết lý do

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ReportStatus status; // Trạng thái xử lý báo cáo

    private Long reviewedBy; // Admin tiếp nhận và xử lý

    private OffsetDateTime reviewedAt; // Thời điểm hoàn tất xử lý

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm tạo báo cáo
}
