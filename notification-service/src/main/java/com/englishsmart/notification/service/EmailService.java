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

    @Value("${spring.mail.password:}")
    private String mailPassword;

    /**
     * Gửi Email HTML bất đồng bộ (legacy / direct fire-and-forget)
     */
    @Async
    public void sendEmail(SendEmailRequest request) {
        try {
            sendEmailDirect(request);
        } catch (Exception e) {
            log.error("Lỗi khi gửi email tới {}: {}. Vui lòng kiểm tra cấu hình SMTP.", request.getTo(), e.getMessage());
        }
    }

    /**
     * Gửi Email HTML đồng bộ và ném ngoại lệ nếu thất bại (dành cho async dispatcher & retry engine)
     */
    public void sendEmailDirect(SendEmailRequest request) throws Exception {
        if (request.getTo() == null || request.getTo().isBlank()) {
            throw new IllegalArgumentException("Địa chỉ email người nhận không được để trống");
        }

        // Nếu môi trường test local không cung cấp mật khẩu SMTP, log giả lập delivery thành công an toàn
        if (mailPassword == null || mailPassword.isBlank()) {
            log.warn("[EMAIL-STUB] Chưa cấu hình SPRING_MAIL_PASSWORD. Giả lập gửi email thành công tới: {} (Tiêu đề: {})",
                    request.getTo(), request.getSubject());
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
    }

    /**
     * Sinh HTML Email template thương hiệu SmartEnglish an toàn từ server-side
     */
    public String generateHtmlContent(SendEmailRequest request) {
        String templateType = request.getTemplateType() != null ? request.getTemplateType().toUpperCase() : "GENERAL";
        Map<String, Object> vars = request.getTemplateVariables() != null ? request.getTemplateVariables() : Map.of();

        String headerTitle = "SmartEnglish AI";
        String mainContent = "";

        switch (templateType) {
            case "PAYMENT_RECEIPT":
                headerTitle = "Biên lai thanh toán thành công";
                mainContent = String.format(
                        "<div style='background:#f0fdf4; border-left:4px solid #16a34a; padding:18px; margin:20px 0; border-radius:6px;'>" +
                        "<h3 style='color:#16a34a; margin:0 0 10px 0;'>Thanh toán gói học thành công!</h3>" +
                        "<p style='margin:6px 0;'><strong>Gói cước:</strong> %s</p>" +
                        "<p style='margin:6px 0;'><strong>Số tiền thanh toán:</strong> %s đ</p>" +
                        "<p style='margin:6px 0;'><strong>Mã đơn hàng:</strong> %s</p>" +
                        "<p style='margin:6px 0;'><strong>Cổng thanh toán:</strong> %s</p>" +
                        "<p style='margin:8px 0 0 0; color:#15803d;'>Hạn mức Quota AI của bạn đã được kích hoạt ngay lập tức trên tất cả thiết bị.</p>" +
                        "</div>",
                        escapeHtml(vars.getOrDefault("planName", "Gói học viên Premium")),
                        escapeHtml(vars.getOrDefault("amount", "0")),
                        escapeHtml(vars.getOrDefault("orderId", "N/A")),
                        escapeHtml(vars.getOrDefault("gateway", "SePay / Stripe"))
                );
                break;

            case "AUTH_OTP":
            case "PASSWORD_RESET":
                headerTitle = "Mã xác thực bảo mật OTP";
                mainContent = String.format(
                        "<div style='background:#fefce8; border-left:4px solid #eab308; padding:18px; margin:20px 0; border-radius:6px;'>" +
                        "<h3 style='color:#ca8a04; margin:0 0 10px 0;'>Yêu cầu xác thực tài khoản</h3>" +
                        "<p style='margin:6px 0;'>Mã OTP của bạn là:</p>" +
                        "<div style='font-size:32px; font-weight:800; letter-spacing:6px; color:#1e293b; text-align:center; padding:12px; background:#f1f5f9; border-radius:8px; margin:12px 0;'>%s</div>" +
                        "<p style='margin:6px 0; font-size:13px; color:#64748b;'>Mã xác thực có hiệu lực trong 5 phút. Vui lòng không chia sẻ mã này cho bất kỳ ai.</p>" +
                        "</div>",
                        escapeHtml(vars.getOrDefault("otp", "123456"))
                );
                break;

            case "HOMEWORK_ASSIGNED":
            case "HOMEWORK_REMINDER":
                headerTitle = "Nhắc nhở bài tập từ Giáo viên";
                mainContent = String.format(
                        "<div style='background:#eff6ff; border-left:4px solid #2563eb; padding:18px; margin:20px 0; border-radius:6px;'>" +
                        "<h3 style='color:#2563eb; margin:0 0 10px 0;'>Bạn có bài tập mới cần hoàn thành!</h3>" +
                        "<p style='margin:6px 0;'><strong>Tên bài tập:</strong> %s</p>" +
                        "<p style='margin:6px 0;'><strong>Lớp học:</strong> %s</p>" +
                        "<p style='margin:6px 0;'><strong>Hạn nộp:</strong> %s</p>" +
                        "<p style='margin:8px 0 0 0;'>Hãy truy cập ứng dụng SmartEnglish để làm bài và nhận phản hồi chấm điểm phát âm từ AI nhé!</p>" +
                        "</div>",
                        escapeHtml(vars.getOrDefault("assignmentTitle", "Luyện nói chuyên sâu")),
                        escapeHtml(vars.getOrDefault("className", "Lớp học tiếng Anh")),
                        escapeHtml(vars.getOrDefault("dueDate", "23:59 hôm nay"))
                );
                break;

            case "STREAK_WARNING":
                headerTitle = "Cảnh báo chuỗi học tập (Streak)";
                mainContent = String.format(
                        "<div style='background:#fff7ed; border-left:4px solid #ea580c; padding:18px; margin:20px 0; border-radius:6px;'>" +
                        "<h3 style='color:#ea580c; margin:0 0 10px 0;'>🔥 Đừng để đứt chuỗi học tập!</h3>" +
                        "<p style='margin:6px 0;'>Chuỗi <strong>%s ngày</strong> liên tục của bạn sẽ bị mất nếu không hoàn thành ít nhất 1 bài học hôm nay.</p>" +
                        "<p style='margin:6px 0;'>Chỉ cần 5 phút luyện phát âm cùng Gemini AI để giữ vững phong độ!</p>" +
                        "</div>",
                        escapeHtml(vars.getOrDefault("streakCount", "5"))
                );
                break;

            case "AI_EVALUATION_READY":
                headerTitle = "Kết quả chấm điểm AI đã sẵn sàng";
                mainContent = String.format(
                        "<div style='background:#faf5ff; border-left:4px solid #9333ea; padding:18px; margin:20px 0; border-radius:6px;'>" +
                        "<h3 style='color:#9333ea; margin:0 0 10px 0;'>🤖 Phân tích AI Speaking & Writing hoàn tất!</h3>" +
                        "<p style='margin:6px 0;'><strong>Điểm tổng quát:</strong> <span style='font-size:18px; font-weight:700; color:#7e22ce;'>%s/100</span></p>" +
                        "<p style='margin:6px 0;'><strong>Nhận xét:</strong> %s</p>" +
                        "<p style='margin:8px 0 0 0;'>Mở ứng dụng ngay để xem chi tiết phân tích ngữ điệu, trọng âm và gợi ý cải thiện từ mô hình AI.</p>" +
                        "</div>",
                        escapeHtml(vars.getOrDefault("score", "85")),
                        escapeHtml(vars.getOrDefault("feedback", "Phát âm chuẩn xác, ngữ điệu tự nhiên."))
                );
                break;

            case "AUTH_WELCOME":
            case "WELCOME":
                headerTitle = "Chào mừng bạn đến với SmartEnglish AI";
                mainContent = String.format(
                        "<p>Xin chào <strong>%s</strong>,</p>" +
                        "<p>Cảm ơn bạn đã đồng hành cùng SmartEnglish. Bạn đã sẵn sàng nâng cấp khả năng giao tiếp và phát âm tiếng Anh cùng mô hình Gemini AI thế hệ mới!</p>" +
                        "<p>Hãy bắt đầu bài kiểm tra đánh giá trình độ ban đầu để nhận lộ trình cá nhân hóa nhé.</p>",
                        escapeHtml(vars.getOrDefault("name", "Bạn"))
                );
                break;

            default:
                mainContent = String.format("<p>%s</p>", escapeHtml(vars.getOrDefault("message", "Bạn có thông báo mới từ hệ thống.")));
                break;
        }

        String recipientEmail = request.getTo() != null ? request.getTo() : "";

        return "<!DOCTYPE html>" +
                "<html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width, initial-scale=1.0'></head>" +
                "<body style='font-family:-apple-system,BlinkMacSystemFont,\"Segoe UI\",Roboto,sans-serif; background:#f8fafc; padding:24px; color:#1e293b; margin:0;'>" +
                "<div style='max-width:600px; margin:0 auto; background:#ffffff; border-radius:12px; overflow:hidden; box-shadow:0 4px 6px -1px rgba(0,0,0,0.1);'>" +
                "  <div style='background:linear-gradient(135deg, #1e3a8a, #3b82f6); padding:28px; text-align:center; color:#ffffff;'>" +
                "    <h1 style='margin:0; font-size:24px; font-weight:700;'>SmartEnglish AI</h1>" +
                "    <p style='margin:6px 0 0 0; font-size:14px; opacity:0.9;'>" + headerTitle + "</p>" +
                "  </div>" +
                "  <div style='padding:28px; line-height:1.6;'>" +
                mainContent +
                "    <div style='margin-top:28px; text-align:center;'>" +
                "      <a href='https://smartenglish.vn' style='background:#2563eb; color:#ffffff; text-decoration:none; padding:12px 28px; border-radius:8px; font-weight:600; display:inline-block;'>Truy cập ứng dụng ngay</a>" +
                "    </div>" +
                "  </div>" +
                "  <div style='background:#f1f5f9; padding:20px; text-align:center; font-size:12px; color:#64748b; line-height:1.6;'>" +
                "    <p style='margin:0 0 6px 0;'>© 2026 SmartEnglish AI Platform. Mọi quyền được bảo lưu.</p>" +
                "    <p style='margin:0;'>Bạn nhận được email này vì đã đăng ký tài khoản tại SmartEnglish. " +
                "    <a href='https://smartenglish.vn/api/v1/notifications/unsubscribe?email=" + escapeHtml(recipientEmail) + "' style='color:#64748b; text-decoration:underline;'>Hủy đăng ký nhận email</a></p>" +
                "  </div>" +
                "</div>" +
                "</body></html>";
    }

    private String escapeHtml(Object input) {
        if (input == null) return "";
        String s = String.valueOf(input);
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
