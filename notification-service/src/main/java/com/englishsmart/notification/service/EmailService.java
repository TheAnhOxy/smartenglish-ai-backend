package com.englishsmart.notification.service;

import com.englishsmart.notification.dto.request.SendEmailRequest;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:smartenglish.noreply@gmail.com}")
    private String fromEmail;

    /**
     * Gửi Email HTML bất đồng bộ
     */
    @Async
    public void sendEmail(SendEmailRequest request) {
        try {
            if (request.getTo() == null || request.getTo().isBlank()) {
                log.warn("Bỏ qua gửi email: Địa chỉ email người nhận trống");
                return;
            }

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "utf-8");

            helper.setFrom(fromEmail, "SmartEnglish AI Platform");
            helper.setTo(request.getTo());
            helper.setSubject(request.getSubject() != null ? request.getSubject() : "Thông báo từ SmartEnglish");

            String htmlBody = generateHtmlContent(request);
            helper.setText(htmlBody, true);

            mailSender.send(mimeMessage);
            log.info("Đã gửi email thành công tới: {} với tiêu đề: {}", request.getTo(), request.getSubject());
        } catch (Exception e) {
            log.error("Lỗi khi gửi email tới {}: {}. Vui lòng kiểm tra cấu hình SMTP.", request.getTo(), e.getMessage());
        }
    }

    /**
     * Sinh HTML Email template thương hiệu SmartEnglish
     */
    private String generateHtmlContent(SendEmailRequest request) {
        if (request.getHtmlContent() != null && !request.getHtmlContent().isBlank()) {
            return request.getHtmlContent();
        }

        String templateType = request.getTemplateType() != null ? request.getTemplateType().toUpperCase() : "GENERAL";
        Map<String, Object> vars = request.getTemplateVariables() != null ? request.getTemplateVariables() : Map.of();

        String headerTitle = "SmartEnglish AI";
        String mainContent = "";

        switch (templateType) {
            case "PAYMENT_RECEIPT":
                headerTitle = "Xác nhận thanh toán thành công";
                mainContent = String.format(
                        "<div style='background:#f0fdf4; border-left:4px solid #16a34a; padding:16px; margin:20px 0; border-radius:4px;'>" +
                        "<h3 style='color:#16a34a; margin:0 0 10px 0;'>Thanh toán gói cước thành công!</h3>" +
                        "<p style='margin:5px 0;'><strong>Gói cước:</strong> %s</p>" +
                        "<p style='margin:5px 0;'><strong>Số tiền:</strong> %s đ</p>" +
                        "<p style='margin:5px 0;'><strong>Mã đơn hàng:</strong> %s</p>" +
                        "<p style='margin:5px 0;'>Hạn mức Quota AI của bạn đã được kích hoạt ngay lập tức.</p>" +
                        "</div>",
                        vars.getOrDefault("planName", "Gói học viên Premium"),
                        vars.getOrDefault("amount", "0"),
                        vars.getOrDefault("orderId", "N/A")
                );
                break;

            case "HOMEWORK_REMINDER":
                headerTitle = "Nhắc nhở bài tập từ Giáo viên";
                mainContent = String.format(
                        "<div style='background:#eff6ff; border-left:4px solid #2563eb; padding:16px; margin:20px 0; border-radius:4px;'>" +
                        "<h3 style='color:#2563eb; margin:0 0 10px 0;'>Bạn có bài tập cần hoàn thành!</h3>" +
                        "<p style='margin:5px 0;'><strong>Tên bài tập:</strong> %s</p>" +
                        "<p style='margin:5px 0;'><strong>Lớp học:</strong> %s</p>" +
                        "<p style='margin:5px 0;'><strong>Hạn chót:</strong> %s</p>" +
                        "<p style='margin:5px 0;'>Hãy truy cập app để nộp bài và nhận điểm số AI sớm nhé!</p>" +
                        "</div>",
                        vars.getOrDefault("assignmentTitle", "Bài tập luyện nói"),
                        vars.getOrDefault("className", "Lớp học tiếng Anh"),
                        vars.getOrDefault("dueDate", "Hôm nay")
                );
                break;

            case "WELCOME":
                headerTitle = "Chào mừng bạn đến với SmartEnglish AI";
                mainContent = String.format(
                        "<p>Xin chào <strong>%s</strong>,</p>" +
                        "<p>Cảm ơn bạn đã đồng hành cùng SmartEnglish. Bạn đã sẵn sàng nâng cấp khả năng giao tiếp và phát âm tiếng Anh cùng mô hình Gemini AI thế hệ mới!</p>",
                        vars.getOrDefault("name", "Bạn")
                );
                break;

            default:
                mainContent = String.format("<p>%s</p>", vars.getOrDefault("message", "Bạn có thông báo mới từ hệ thống."));
                break;
        }

        return "<!DOCTYPE html>" +
                "<html><head><meta charset='utf-8'></head><body style='font-family:-apple-system,BlinkMacSystemFont,\"Segoe UI\",Roboto,sans-serif; background:#f8fafc; padding:24px; color:#1e293b;'>" +
                "<div style='max-width:600px; margin:0 auto; background:#ffffff; border-radius:12px; overflow:hidden; box-shadow:0 4px 6px -1px rgba(0,0,0,0.1);'>" +
                "  <div style='background:linear-gradient(135deg, #1e3a8a, #3b82f6); padding:28px; text-align:center; color:#ffffff;'>" +
                "    <h1 style='margin:0; font-size:24px; font-weight:700;'>SmartEnglish AI</h1>" +
                "    <p style='margin:6px 0 0 0; font-size:14px; opacity:0.9;'>" + headerTitle + "</p>" +
                "  </div>" +
                "  <div style='padding:28px; line-height:1.6;'>" +
                mainContent +
                "    <div style='margin-top:28px; text-align:center;'>" +
                "      <a href='https://smartenglish.vn' style='background:#2563eb; color:#ffffff; text-decoration:none; padding:12px 24px; border-radius:8px; font-weight:600; display:inline-block;'>Truy cập ứng dụng ngay</a>" +
                "    </div>" +
                "  </div>" +
                "  <div style='background:#f1f5f9; padding:16px; text-align:center; font-size:12px; color:#64748b;'>" +
                "    © 2026 SmartEnglish AI Platform. Mọi quyền được bảo lưu." +
                "  </div>" +
                "</div>" +
                "</body></html>";
    }
}
