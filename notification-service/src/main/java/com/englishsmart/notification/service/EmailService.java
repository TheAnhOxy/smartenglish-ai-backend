package com.englishsmart.notification.service;

import com.englishsmart.notification.dto.request.SendEmailRequest;
import com.englishsmart.notification.util.InvoicePdfGenerator;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;
    private final InvoicePdfGenerator invoicePdfGenerator;

    @Value("${spring.mail.username:support@smartenglish.vn}")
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
     * Gửi Email HTML đồng bộ kèm đính kèm PDF hóa đơn (dành cho async dispatcher & retry engine)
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
        // Bật multipart = true để hỗ trợ đính kèm tệp tin PDF
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "utf-8");

        helper.setFrom(fromEmail, "SmartEnglish AI Platform");
        helper.setTo(request.getTo());
        helper.setSubject(request.getSubject() != null ? request.getSubject() : "Thông báo từ SmartEnglish AI");

        String htmlBody = generateHtmlContent(request);
        helper.setText(htmlBody, true);

        // Tự động sinh và đính kèm file Hóa Đơn Điện Tử PDF nếu là biên lai thanh toán
        String tpl = request.getTemplateType() != null ? request.getTemplateType().toUpperCase() : "";
        if ("PAYMENT_RECEIPT".equals(tpl) || "PAYMENT".equals(tpl)) {
            try {
                Map<String, Object> vars = request.getTemplateVariables() != null ? request.getTemplateVariables() : Map.of();
                byte[] pdfBytes = invoicePdfGenerator.generateInvoicePdf(vars);
                if (pdfBytes != null && pdfBytes.length > 0) {
                    String invNo = String.valueOf(vars.getOrDefault("invoiceNo", vars.getOrDefault("orderId", "SEAI")));
                    String cleanName = "HoaDon_" + invNo.replaceAll("[^a-zA-Z0-9_-]", "") + ".pdf";
                    helper.addAttachment(cleanName, new ByteArrayResource(pdfBytes), "application/pdf");
                    log.info("Đã đính kèm tệp PDF Hóa đơn điện tử ({}, {} bytes) cho email tới: {}",
                            cleanName, pdfBytes.length, request.getTo());
                }
            } catch (Exception ex) {
                log.warn("Không thể tạo file PDF đính kèm: {}", ex.getMessage());
            }
        }

        mailSender.send(mimeMessage);
        log.info("Đã gửi email thành công tới: {} với tiêu đề: {}", request.getTo(), request.getSubject());
    }

    /**
     * Sinh HTML Email template thương hiệu SmartEnglish tối ưu hiển thị di động (Mobile-First, gọn gàng, súc tích)
     */
    public String generateHtmlContent(SendEmailRequest request) {
        String templateType = request.getTemplateType() != null ? request.getTemplateType().toUpperCase() : "GENERAL";
        Map<String, Object> vars = request.getTemplateVariables() != null ? request.getTemplateVariables() : Map.of();

        String headerTitle = "SmartEnglish AI";
        String mainContent = "";

        switch (templateType) {
            case "PAYMENT_RECEIPT":
            case "PAYMENT":
                headerTitle = "Biên Lai Thanh Toán";
                String invNumber = String.valueOf(vars.getOrDefault("invoiceNo", vars.getOrDefault("orderId", "SEAI202610")));
                String planTitle = String.valueOf(vars.getOrDefault("planName", "Gói Học Viên Premium"));
                String payAmount = String.valueOf(vars.getOrDefault("amount", "20.000"));
                boolean isTeacher = planTitle.toLowerCase().contains("giảng viên")
                        || planTitle.toLowerCase().contains("teacher")
                        || planTitle.toLowerCase().contains("trường học")
                        || planTitle.toLowerCase().contains("center");
                String defaultBuyer = isTeacher ? "Quý Thầy/Cô" : "Quý Học Viên";
                String buyerName = String.valueOf(vars.getOrDefault("customerName", defaultBuyer));
                String payGateway = String.valueOf(vars.getOrDefault("gateway", "VietQR Napas 24/7"));
                String dateStr = new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date());

                String benefitsNote = isTeacher
                        ? "✨ Quyền lợi Giảng viên Pro & Quota AI đã sẵn sàng trên tài khoản của bạn."
                        : "✨ Quyền lợi Học viên Premium & Tính năng Luyện thi AI đã sẵn sàng trên tài khoản của bạn.";

                mainContent = "<div style='text-align:center; padding:6px 0 16px 0;'>" +
                        "  <div style='display:inline-block; background:#dcfce7; color:#15803d; font-size:12px; font-weight:700; padding:4px 12px; border-radius:20px; margin-bottom:12px;'>✓ ĐÃ THANH TOÁN THÀNH CÔNG</div>" +
                        "  <div style='font-size:32px; font-weight:800; color:#0f172a; letter-spacing:-0.5px; line-height:1.2;'>" + escapeHtml(payAmount) + " <span style='font-size:18px; font-weight:600;'>₫</span></div>" +
                        "  <div style='font-size:13px; color:#64748b; margin-top:4px;'>Gói: <strong style='color:#0f172a;'>" + escapeHtml(planTitle) + "</strong></div>" +
                        "</div>" +
                        "<div style='background:#f8fafc; border:1px solid #e2e8f0; border-radius:10px; padding:14px 16px; margin-bottom:16px; font-size:13px;'>" +
                        "  <table style='width:100%; border-collapse:collapse;'>" +
                        "    <tr>" +
                        "      <td style='padding:5px 0; color:#64748b;'>Khách hàng:</td>" +
                        "      <td style='padding:5px 0; text-align:right; font-weight:600; color:#0f172a;'>" + escapeHtml(buyerName) + "</td>" +
                        "    </tr>" +
                        "    <tr>" +
                        "      <td style='padding:5px 0; color:#64748b;'>Mã hóa đơn:</td>" +
                        "      <td style='padding:5px 0; text-align:right; font-family:monospace; font-weight:700; color:#0284c7;'>" + escapeHtml(invNumber) + "</td>" +
                        "    </tr>" +
                        "    <tr>" +
                        "      <td style='padding:5px 0; color:#64748b;'>Thời gian:</td>" +
                        "      <td style='padding:5px 0; text-align:right; color:#0f172a;'>" + dateStr + "</td>" +
                        "    </tr>" +
                        "    <tr>" +
                        "      <td style='padding:5px 0; color:#64748b;'>Phương thức:</td>" +
                        "      <td style='padding:5px 0; text-align:right; color:#0f172a;'>" + escapeHtml(payGateway) + "</td>" +
                        "    </tr>" +
                        "  </table>" +
                        "</div>" +
                        "<div style='background:#eff6ff; border:1px solid #bfdbfe; border-radius:8px; padding:12px; margin-bottom:16px; text-align:center; font-size:12px; color:#1e40af; line-height:1.5;'>" +
                        "  📎 <strong>Hóa Đơn Điện Tử (PDF)</strong> chuẩn Nghị định 123 đã được đính kèm ở tệp tin bên dưới để bạn tải về máy." +
                        "</div>" +
                        "<p style='font-size:13px; color:#15803d; margin:0; text-align:center; font-weight:500;'>" + benefitsNote + "</p>";
                break;

            case "AUTH_OTP":
            case "PASSWORD_RESET":
                headerTitle = "Mã Xác Thực OTP";
                mainContent = String.format(
                        "<div style='background:#fefce8; border-left:4px solid #eab308; padding:16px; margin:16px 0; border-radius:6px;'>" +
                        "<p style='margin:0 0 8px 0; font-size:13px; color:#713f12;'>Mã xác thực bảo mật OTP của bạn là:</p>" +
                        "<div style='font-size:28px; font-weight:800; letter-spacing:6px; color:#1e293b; text-align:center; padding:10px; background:#f1f5f9; border-radius:8px; margin:8px 0;'>%s</div>" +
                        "<p style='margin:6px 0 0 0; font-size:12px; color:#64748b;'>Mã có hiệu lực trong 5 phút. Vui lòng không chia sẻ mã này cho ai.</p>" +
                        "</div>",
                        escapeHtml(vars.getOrDefault("otp", "123456"))
                );
                break;

            case "HOMEWORK_ASSIGNED":
            case "HOMEWORK_REMINDER":
                headerTitle = "Nhắc Nhở Bài Tập";
                mainContent = String.format(
                        "<div style='background:#eff6ff; border-left:4px solid #2563eb; padding:16px; margin:16px 0; border-radius:6px; font-size:13px;'>" +
                        "<p style='margin:4px 0;'><strong>Bài tập:</strong> %s</p>" +
                        "<p style='margin:4px 0;'><strong>Lớp học:</strong> %s</p>" +
                        "<p style='margin:4px 0;'><strong>Hạn nộp:</strong> %s</p>" +
                        "<p style='margin:8px 0 0 0; font-size:12px; color:#64748b;'>Hãy truy cập app để làm bài và nhận phản hồi chấm phát âm từ AI.</p>" +
                        "</div>",
                        escapeHtml(vars.getOrDefault("assignmentTitle", "Luyện nói chuyên sâu")),
                        escapeHtml(vars.getOrDefault("className", "Lớp học")),
                        escapeHtml(vars.getOrDefault("dueDate", "23:59 hôm nay"))
                );
                break;

            case "STREAK_WARNING":
                headerTitle = "Chuỗi Học Tập (Streak)";
                mainContent = String.format(
                        "<div style='background:#fff7ed; border-left:4px solid #ea580c; padding:16px; margin:16px 0; border-radius:6px; font-size:13px;'>" +
                        "<p style='margin:0 0 6px 0; font-weight:700; color:#c2410c;'>🔥 Đừng để đứt chuỗi học tập!</p>" +
                        "<p style='margin:4px 0;'>Chuỗi <strong>%s ngày</strong> liên tục của bạn sẽ bị mất nếu không luyện tập hôm nay.</p>" +
                        "<p style='margin:6px 0 0 0; font-size:12px; color:#64748b;'>Chỉ cần 5 phút luyện nói cùng Gemini AI để duy trì phong độ!</p>" +
                        "</div>",
                        escapeHtml(vars.getOrDefault("streakCount", "5"))
                );
                break;

            case "AI_EVALUATION_READY":
                headerTitle = "Kết Quả Chấm Điểm AI";
                mainContent = String.format(
                        "<div style='background:#faf5ff; border-left:4px solid #9333ea; padding:16px; margin:16px 0; border-radius:6px; font-size:13px;'>" +
                        "<p style='margin:4px 0;'><strong>Điểm số:</strong> <span style='font-size:17px; font-weight:700; color:#7e22ce;'>%s/100</span></p>" +
                        "<p style='margin:4px 0;'><strong>Nhận xét:</strong> %s</p>" +
                        "<p style='margin:8px 0 0 0; font-size:12px; color:#64748b;'>Mở ứng dụng để xem chi tiết biểu đồ ngữ điệu và gợi ý cải thiện.</p>" +
                        "</div>",
                        escapeHtml(vars.getOrDefault("score", "85")),
                        escapeHtml(vars.getOrDefault("feedback", "Phát âm chuẩn xác, ngữ điệu tự nhiên."))
                );
                break;

            case "AUTH_WELCOME":
            case "WELCOME":
                headerTitle = "Chào Mừng Đến SmartEnglish";
                mainContent = String.format(
                        "<div style='font-size:13px; line-height:1.6;'>" +
                        "<p style='margin:0 0 8px 0;'>Xin chào <strong>%s</strong>,</p>" +
                        "<p style='margin:0 0 8px 0;'>Cảm ơn bạn đã tham gia SmartEnglish. Hãy bắt đầu nâng cấp khả năng giao tiếp cùng trợ lý ảo Gemini AI ngay hôm nay!</p>" +
                        "</div>",
                        escapeHtml(vars.getOrDefault("name", "Bạn"))
                );
                break;

            default:
                mainContent = String.format("<p style='font-size:13px; margin:0;'>%s</p>",
                        escapeHtml(vars.getOrDefault("message", "Bạn có thông báo mới từ hệ thống SmartEnglish AI.")));
                break;
        }

        String recipientEmail = request.getTo() != null ? request.getTo() : "";

        return "<!DOCTYPE html>" +
                "<html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width, initial-scale=1.0'></head>" +
                "<body style='font-family:-apple-system,BlinkMacSystemFont,\"Segoe UI\",Roboto,sans-serif; background:#f1f5f9; padding:12px 6px; color:#1e293b; margin:0;'>" +
                "<div style='max-width:460px; width:100%; margin:0 auto; background:#ffffff; border-radius:12px; overflow:hidden; border:1px solid #e2e8f0; box-shadow:0 2px 4px rgba(0,0,0,0.04);'>" +
                "  <div style='background:linear-gradient(135deg, #1e3a8a, #2563eb); padding:20px 16px; text-align:center; color:#ffffff;'>" +
                "    <h1 style='margin:0; font-size:19px; font-weight:700; letter-spacing:0.5px;'>SmartEnglish AI</h1>" +
                "    <p style='margin:3px 0 0 0; font-size:13px; opacity:0.9;'>" + headerTitle + "</p>" +
                "  </div>" +
                "  <div style='padding:20px 16px; line-height:1.5;'>" +
                mainContent +
                "    <div style='margin-top:20px; text-align:center;'>" +
                "      <a href='http://localhost:5173' style='background:#2563eb; color:#ffffff; text-decoration:none; padding:10px 24px; border-radius:8px; font-size:13px; font-weight:600; display:inline-block;'>Vào SmartEnglish Quản Lý</a>" +
                "    </div>" +
                "  </div>" +
                "  <div style='background:#f8fafc; border-top:1px solid #e2e8f0; padding:12px 16px; text-align:center; font-size:11px; color:#94a3b8; line-height:1.5;'>" +
                "    <p style='margin:0 0 4px 0;'>© 2026 SmartEnglish AI Platform • TP. Hồ Chí Minh</p>" +
                "    <p style='margin:0;'><a href='https://smartenglish.vn/api/v1/notifications/unsubscribe?email=" + escapeHtml(recipientEmail) + "' style='color:#94a3b8; text-decoration:underline;'>Hủy nhận thông báo</a></p>" +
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
