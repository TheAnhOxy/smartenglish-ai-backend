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

    // Cache lưu kết quả kiểm tra tính tồn tại của hòm thư để tối ưu hiệu năng và tránh bị Gmail rate limit
    private static final java.util.Map<String, Boolean> DELIVERABLE_CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    // Danh sách email mẫu test/mock trong database cần chặn gửi thật để tránh Google Mail Delivery Failure dội về inbox
    private static final java.util.Set<String> MOCK_TEST_EMAILS = java.util.Set.of(
            "student_new@smartenglish.com",
            "student_1new@smartenglish.com",
            "a@gmail.com",
            "b@gmail.com",
            "c@gmail.com",
            "oxy@gmail.com",
            "tuan.na@gmail.com",
            "lan.tt@gmail.com",
            "nam.lh@gmail.com",
            "linh.pm@gmail.com",
            "student861@gmail.com",
            "teststudent@gmail.com",
            "student.demo@gmail.com",
            "user@test.com",
            "fake@smartenglish.com"
    );

    /**
     * Kiểm tra địa chỉ email có thực sự tồn tại và có thể nhận thư trên Gmail/hệ thống email hay không
     */
    public boolean isRealDeliverableEmail(String email) {
        if (email == null || email.isBlank() || !email.contains("@")) return false;
        String clean = email.trim().toLowerCase();

        // 1. Kiểm tra cache trước để tăng tốc độ phản hồi O(1)
        if (DELIVERABLE_CACHE.containsKey(clean)) {
            return DELIVERABLE_CACHE.get(clean);
        }

        // 2. Chặn các hòm thư test/mock hoặc domain không hợp lệ
        if (MOCK_TEST_EMAILS.contains(clean)) {
            DELIVERABLE_CACHE.put(clean, false);
            return false;
        }
        if (clean.endsWith("@smartenglish.com") && !clean.startsWith("admin")) {
            DELIVERABLE_CACHE.put(clean, false);
            return false;
        }
        if (clean.endsWith("@example.com") || clean.endsWith("@test.com")) {
            DELIVERABLE_CACHE.put(clean, false);
            return false;
        }

        // Chặn các địa chỉ test ngắn bất thường (ví dụ: a@..., b@...) hoặc chứa từ khóa fake
        String localPart = clean.substring(0, clean.indexOf('@'));
        if (localPart.length() <= 2 || localPart.contains("teststudent") || localPart.contains("fake")) {
            DELIVERABLE_CACHE.put(clean, false);
            return false;
        }

        // 3. Đối với Gmail (@gmail.com / @googlemail.com): Kiểm tra trực tiếp với máy chủ MX của Google qua giao thức SMTP RCPT TO
        if (clean.endsWith("@gmail.com") || clean.endsWith("@googlemail.com")) {
            boolean exists = verifyGmailAccountExists(clean);
            DELIVERABLE_CACHE.put(clean, exists);
            return exists;
        }

        // 4. Đối với các domain khác: Kiểm tra bản ghi DNS MX
        boolean hasMx = checkDomainHasMx(clean.substring(clean.indexOf('@') + 1));
        DELIVERABLE_CACHE.put(clean, hasMx);
        return hasMx;
    }

    /**
     * Kiểm tra hòm thư Gmail có thực sự tồn tại hay không bằng SMTP Handshake (Port 25 tới gmail-smtp-in.l.google.com)
     */
    private boolean verifyGmailAccountExists(String gmailAddress) {
        String host = "gmail-smtp-in.l.google.com";
        int port = 25;
        int timeoutMs = 3500;

        try (java.net.Socket socket = new java.net.Socket()) {
            socket.connect(new java.net.InetSocketAddress(host, port), timeoutMs);
            socket.setSoTimeout(timeoutMs);

            java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(socket.getInputStream()));
            java.io.BufferedWriter writer = new java.io.BufferedWriter(new java.io.OutputStreamWriter(socket.getOutputStream()));

            String line = reader.readLine();
            if (line == null || !line.startsWith("220")) {
                return false;
            }

            // HELO
            writer.write("HELO smartenglish.vn\r\n");
            writer.flush();
            line = reader.readLine();

            // MAIL FROM
            String from = (fromEmail != null && fromEmail.contains("@")) ? fromEmail : "verify@smartenglish.vn";
            writer.write("MAIL FROM:<" + from + ">\r\n");
            writer.flush();
            line = reader.readLine();

            // RCPT TO
            writer.write("RCPT TO:<" + gmailAddress + ">\r\n");
            writer.flush();
            line = reader.readLine();

            // QUIT
            writer.write("QUIT\r\n");
            writer.flush();

            boolean exists = (line != null && line.startsWith("250"));
            if (!exists) {
                log.warn("[GMAIL-VERIFY] Hòm thư Gmail '{}' KHÔNG TỒN TẠI (Google phản hồi: {}). Hủy gửi để tránh Delivery Failure dội về.",
                        gmailAddress, (line != null ? line.trim() : "null"));
            } else {
                log.info("[GMAIL-VERIFY] Xác nhận hòm thư Gmail '{}' tồn tại hợp lệ (250 OK).", gmailAddress);
            }
            return exists;
        } catch (Exception e) {
            log.warn("[GMAIL-VERIFY] Không thể kết nối tới Gmail MX để kiểm tra '{}': {}. Áp dụng bộ lọc an toàn.",
                    gmailAddress, e.getMessage());
            // Nếu có lỗi kết nối mạng, chặn các email có tiền tố bất thường
            return !gmailAddress.contains("fake") && !gmailAddress.contains("student") && !gmailAddress.contains("dummy");
        }
    }

    /**
     * Kiểm tra domain có cấu hình Mail Exchanger (MX) hợp lệ trong DNS hay không
     */
    private boolean checkDomainHasMx(String domain) {
        try {
            java.util.Hashtable<String, String> env = new java.util.Hashtable<>();
            env.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
            javax.naming.directory.DirContext ictx = new javax.naming.directory.InitialDirContext(env);
            javax.naming.directory.Attributes attrs = ictx.getAttributes(domain, new String[] { "MX" });
            javax.naming.directory.Attribute attr = attrs.get("MX");
            return attr != null && attr.size() > 0;
        } catch (Exception e) {
            return false;
        }
    }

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

        // BỘ LỌC AN TOÀN: Bỏ qua các email test/mock hoặc không tồn tại trên Gmail để tránh Google Mail Delivery Failure dội về
        if (!isRealDeliverableEmail(request.getTo())) {
            log.warn("[BOUNCE-GUARD] Bỏ qua gửi email tới '{}' vì địa chỉ này không tồn tại thật trên Gmail hoặc không thể nhận thư.", request.getTo());
            return;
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
                headerTitle = "Mã xác thực đăng nhập";
                mainContent = String.format(
                        "<div style='text-align:center; padding:12px 0 8px 0;'>" +
                        "<p style='margin:0 0 16px 0; font-size:14px; color:#475569;'>Mã xác thực bảo mật 2 bước cho tài khoản của bạn là:</p>" +
                        "<div style='display:inline-block; font-size:32px; font-weight:700; font-family:ui-monospace,SFMono-Regular,Menlo,Monaco,Consolas,monospace; letter-spacing:8px; color:#0f172a; padding:14px 28px; background:#f8fafc; border:1px solid #cbd5e1; border-radius:10px; margin:0 auto 16px auto;'>%s</div>" +
                        "<p style='margin:0; font-size:12px; color:#64748b; line-height:1.5;'>Mã có hiệu lực trong 5 phút. Vui lòng không chia sẻ mã này cho bất kỳ ai.</p>" +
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
        String actionUrl = String.valueOf(vars.getOrDefault("actionUrl", "")).trim();
        String actionText = String.valueOf(vars.getOrDefault("actionText", "")).trim();
        String recipientRole = String.valueOf(vars.getOrDefault("role", vars.getOrDefault("recipientRole", ""))).toLowerCase().trim();

        // Xác định đối tượng người nhận để điều hướng Deep Link (Mobile App học viên) hay Web Console
        boolean isStudent = recipientRole.contains("student")
                || recipientRole.contains("học viên")
                || "REMINDER".equalsIgnoreCase(templateType)
                || "HOMEWORK_ASSIGNED".equalsIgnoreCase(templateType)
                || "HOMEWORK_REMINDER".equalsIgnoreCase(templateType)
                || "STREAK_WARNING".equalsIgnoreCase(templateType)
                || "AI_EVALUATION_READY".equalsIgnoreCase(templateType)
                || ("GENERAL".equalsIgnoreCase(templateType) && !recipientRole.contains("admin") && !recipientRole.contains("teacher"));

        if (actionText.isBlank()) {
            actionText = isStudent ? "Tiếp tục học ngay" : "Vào trang quản lý";
        }

        if (actionUrl.isBlank()) {
            // Đối với học viên: Deep link mở trực tiếp app mobile hoặc cổng học tập
            actionUrl = isStudent ? "smartenglish://learning" : "http://localhost:5173/app";
        }

        String actionButton = "AUTH_OTP".equalsIgnoreCase(templateType) ? "" :
                "    <div style='margin-top:24px; text-align:center;'>" +
                "      <a href='" + escapeHtml(actionUrl) + "' target='_blank' style='background:#1e3a8a; color:#ffffff !important; text-decoration:none; padding:12px 28px; border-radius:10px; font-size:14px; font-weight:700; display:inline-block; letter-spacing:0.3px; box-shadow:0 3px 8px rgba(30,58,138,0.25);'>" + escapeHtml(actionText) + "</a>" +
                (isStudent ? "<div style='margin-top:10px; font-size:11px; color:#64748b;'>Hoặc mở ứng dụng <strong>SmartEnglish</strong> đã cài đặt trên điện thoại của bạn.</div>" : "") +
                "    </div>";

        return "<!DOCTYPE html>" +
                "<html><head>" +
                "<meta charset='utf-8'>" +
                "<meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                "<meta name='color-scheme' content='light'>" +
                "<meta name='supported-color-schemes' content='light'>" +
                "<style>:root { color-scheme: light; supported-color-schemes: light; }</style>" +
                "</head>" +
                "<body style='font-family:-apple-system,BlinkMacSystemFont,\'Segoe UI\',Roboto,Helvetica,Arial,sans-serif; background-color:#f8fafc; padding:16px 8px; color:#0f172a; margin:0;'>" +
                "<div style='max-width:480px; width:100%; margin:0 auto; background-color:#ffffff; border-radius:16px; overflow:hidden; border:1px solid #e2e8f0; box-shadow:0 4px 12px rgba(15,23,42,0.06);'>" +
                "  <div style='background-color:#1e3a8a; padding:26px 20px; text-align:center; color:#ffffff;'>" +
                "    <div style='font-size:22px; font-weight:800; letter-spacing:0.5px; color:#ffffff;'>SmartEnglish</div>" +
                "    <div style='margin-top:6px; display:inline-block; background-color:rgba(255,255,255,0.18); color:#ffffff; font-size:11px; font-weight:700; text-transform:uppercase; letter-spacing:0.8px; padding:3px 12px; border-radius:20px;'>" + escapeHtml(headerTitle) + "</div>" +
                "  </div>" +
                "  <div style='padding:28px 24px; line-height:1.6; color:#334155; font-size:14px;'>" +
                mainContent +
                actionButton +
                "  </div>" +
                "  <div style='background-color:#f8fafc; border-top:1px solid #e2e8f0; padding:16px 20px; text-align:center; font-size:11px; color:#94a3b8; line-height:1.6;'>" +
                "    <p style='margin:0 0 2px 0; font-weight:600; color:#64748b;'>© 2026 SmartEnglish AI • Nền tảng học tiếng Anh thông minh cá nhân hóa</p>" +
                "    <p style='margin:0; color:#94a3b8;'>Email tự động gửi từ hệ thống học tập SmartEnglish.</p>" +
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
