package com.englishsmart.notification.entity;

import com.englishsmart.notification.enums.NotificationType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "templates", schema = "notification")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationTemplate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính mẫu thông báo

    @Column(length = 100, unique = true)
    private String slug; // Mã định danh mẫu thông báo

    @Column(length = 200)
    private String titleVi; // Tiêu đề tiếng Việt

    @Column(columnDefinition = "TEXT")
    private String bodyVi; // Nội dung tiếng Việt

    @Column(length = 200)
    private String titleEn; // Tiêu đề tiếng Anh

    @Column(columnDefinition = "TEXT")
    private String bodyEn; // Nội dung tiếng Anh

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private NotificationType notificationType; // Thể loại thông báo

    private Boolean isActive; // Cờ mẫu đang được kích hoạt sử dụng
}
