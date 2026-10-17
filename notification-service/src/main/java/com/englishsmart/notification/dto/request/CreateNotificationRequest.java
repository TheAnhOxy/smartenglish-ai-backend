package com.englishsmart.notification.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateNotificationRequest {
    private Long userId; // Người nhận đơn lẻ
    private java.util.List<Long> userIds; // Danh sách nhiều người nhận (phát tán / broadcast)
    private String title;
    private String content;
    private String type; // SYSTEM, SUBMISSION, QUESTION, APPROVAL, PAYMENT_SUCCESS, REMINDER, CLASS_JOIN
    private String channel; // IN_APP, EMAIL, PUSH, ALL
    private String targetLink; // Đường dẫn khi bấm vào thông báo
    private Long senderId;
    private String senderName;
    private String senderAvatar;
    private String metadata;
    private String userEmail; // Địa chỉ email nếu gửi qua kênh EMAIL
}
