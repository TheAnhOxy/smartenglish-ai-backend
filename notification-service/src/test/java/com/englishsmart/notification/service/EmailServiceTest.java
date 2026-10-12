package com.englishsmart.notification.service;

import com.englishsmart.notification.dto.request.SendEmailRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private EmailService emailService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(emailService, "fromEmail", "noreply@smartenglish.vn");
        ReflectionTestUtils.setField(emailService, "mailPassword", ""); // stub mode by default
    }

    @Test
    @DisplayName("EmailTemplate: Sinh template PAYMENT_RECEIPT chứa thông tin đơn hàng và thoát XSS")
    void testGenerateHtmlContent_PaymentReceipt() {
        SendEmailRequest req = SendEmailRequest.builder()
                .to("student@gmail.com")
                .subject("Biên lai")
                .templateType("PAYMENT_RECEIPT")
                .templateVariables(Map.of(
                        "planName", "VIP 6 Months <script>alert(1)</script>",
                        "amount", "499,000",
                        "orderId", "ORD-999"
                ))
                .build();

        String html = emailService.generateHtmlContent(req);

        assertTrue(html.contains("VIP 6 Months &lt;script&gt;alert(1)&lt;/script&gt;"));
        assertTrue(html.contains("499,000"));
        assertTrue(html.contains("ORD-999"));
        assertTrue(html.contains("unsubscribe?email=student@gmail.com"));
        assertFalse(html.contains("<script>"));
    }

    @Test
    @DisplayName("EmailTemplate: Sinh template AUTH_OTP hiển thị mã xác thực nổi bật")
    void testGenerateHtmlContent_AuthOtp() {
        SendEmailRequest req = SendEmailRequest.builder()
                .to("user@smartenglish.vn")
                .templateType("AUTH_OTP")
                .templateVariables(Map.of("otp", "849201"))
                .build();

        String html = emailService.generateHtmlContent(req);

        assertTrue(html.contains("849201"));
        assertTrue(html.contains("Mã xác thực bảo mật OTP"));
    }

    @Test
    @DisplayName("EmailTemplate: Sinh template STREAK_WARNING chứa số ngày chuỗi")
    void testGenerateHtmlContent_StreakWarning() {
        SendEmailRequest req = SendEmailRequest.builder()
                .to("streak@smartenglish.vn")
                .templateType("STREAK_WARNING")
                .templateVariables(Map.of("streakCount", "14"))
                .build();

        String html = emailService.generateHtmlContent(req);

        assertTrue(html.contains("14 ngày"));
        assertTrue(html.contains("Đừng để đứt chuỗi học tập"));
    }

    @Test
    @DisplayName("EmailTemplate: Sinh template AI_EVALUATION_READY chứa điểm phát âm")
    void testGenerateHtmlContent_AiEvaluationReady() {
        SendEmailRequest req = SendEmailRequest.builder()
                .to("ai@smartenglish.vn")
                .templateType("AI_EVALUATION_READY")
                .templateVariables(Map.of("score", "92", "feedback", "Phát âm rất chuẩn!"))
                .build();

        String html = emailService.generateHtmlContent(req);

        assertTrue(html.contains("92/100"));
        assertTrue(html.contains("Phát âm rất chuẩn!"));
    }

    @Test
    @DisplayName("EmailService: Ném IllegalArgumentException khi địa chỉ email nhận bị rỗng")
    void testSendEmailDirect_ThrowsOnMissingTo() {
        SendEmailRequest req = SendEmailRequest.builder()
                .to("")
                .subject("Test")
                .build();

        assertThrows(IllegalArgumentException.class, () -> emailService.sendEmailDirect(req));
    }

    @Test
    @DisplayName("EmailService: Chế độ Stub ghi log thành công khi chưa cấu hình mật khẩu SMTP")
    void testSendEmailDirect_StubModeWhenPasswordBlank() {
        SendEmailRequest req = SendEmailRequest.builder()
                .to("test@smartenglish.vn")
                .subject("Test Stub")
                .build();

        assertDoesNotThrow(() -> emailService.sendEmailDirect(req));
    }
}
