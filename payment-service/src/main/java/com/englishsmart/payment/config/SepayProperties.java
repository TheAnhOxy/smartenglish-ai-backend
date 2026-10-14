package com.englishsmart.payment.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Cấu hình bảo mật và thông số tích hợp cổng thanh toán SePay VietQR Napas 24/7
 */
@Component
@ConfigurationProperties(prefix = "sepay")
@Data
public class SepayProperties {

    /**
     * Số tài khoản ngân hàng thụ hưởng (cấu hình qua SEPAY_ACCOUNT_NUMBER)
     */
    private String accountNumber = "0963684871";

    /**
     * Mã ngân hàng Napas (VD: MB, VCB, CTG, ACB, TCB, VPB)
     */
    private String bankCode = "MB";

    /**
     * Tên chủ tài khoản ngân hàng thụ hưởng (chữ in hoa không dấu)
     */
    private String accountName = "NGUYEN TUAN ANH";

    /**
     * Merchant ID SePay cấp cho dự án (cấu hình qua SEPAY_MERCHANT_ID)
     */
    private String merchantId = "";

    /**
     * API Token / Secret Key dùng để gọi ngược kiểm tra tính xác thực của giao dịch (cấu hình qua SEPAY_API_TOKEN)
     */
    private String apiToken = "";

    /**
     * Chuỗi bí mật xác thực Header Authorization: Apikey <webhookToken> gửi từ SePay
     */
    private String webhookToken = "SmartEnglishSepayWebhook2026";

    /**
     * Template mã QR SePay: "compact" (gọn gàng), "qronly" (chỉ mã QR)
     */
    private String qrTemplate = "compact";

    /**
     * Base URL sinh ảnh VietQR chuẩn Napas 24/7 của SePay
     */
    private String qrBaseUrl = "https://qr.sepay.vn/img";
}
