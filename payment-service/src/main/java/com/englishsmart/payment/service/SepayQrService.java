package com.englishsmart.payment.service;

import com.englishsmart.payment.config.SepayProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Service sinh mã đơn hàng thông minh và tạo đường dẫn VietQR Napas 24/7 an toàn
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SepayQrService {

    private final SepayProperties sepayProperties;

    /**
     * Sinh mã đơn hàng ngắn gọn, bảo mật cao với tiền tố SEAI (SmartEnglish AI, VD: SEAI849502)
     */
    public String generateOrderCode(Long orderId) {
        String suffix = (orderId != null && orderId > 0) 
                ? String.format("%06d", (orderId * 10007L + 12345L) % 1000000L) 
                : String.format("%06d", (int) (Math.random() * 900000 + 100000));
        return "SEAI" + suffix;
    }

    /**
     * Sinh mã đơn định danh cho quầy thu ngân (VD: STATIC-87104827)
     */
    public String generateStaticOrderCode() {
        long hash = (System.currentTimeMillis() % 90000000L) + 10000000L;
        return "STATIC-" + hash;
    }

    /**
     * Sinh mã VietQR tĩnh không cố định số tiền dành cho thu ngân tại quầy trung tâm
     */
    public String generateStaticQrUrl() {
        return String.format("%s?acc=%s&bank=%s&template=%s",
                sepayProperties.getQrBaseUrl(),
                encode(sepayProperties.getAccountNumber()),
                encode(sepayProperties.getBankCode()),
                encode(sepayProperties.getQrTemplate()));
    }

    /**
     * Sinh mã VietQR động gắn kèm số tiền và mã đơn hàng (Napas 24/7)
     * Mã hóa URL chuẩn UTF-8 chống chèn ký tự lạ (URL Injection)
     */
    public String generateDynamicQrUrl(String orderCode, BigDecimal amount) {
        long roundedAmount = (amount != null && amount.compareTo(BigDecimal.ZERO) > 0)
                ? amount.longValue()
                : 0L;

        String safeCode = (orderCode != null) ? orderCode.trim() : "";

        return String.format("%s?acc=%s&bank=%s&amount=%d&des=%s&template=%s",
                sepayProperties.getQrBaseUrl(),
                encode(sepayProperties.getAccountNumber()),
                encode(sepayProperties.getBankCode()),
                roundedAmount,
                encode(safeCode),
                encode(sepayProperties.getQrTemplate()));
    }

    private String encode(String value) {
        if (value == null) return "";
        return URLEncoder.encode(value.trim(), StandardCharsets.UTF_8);
    }
}
