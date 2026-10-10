package com.englishsmart.payment.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceDetailDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    // Mã hóa đơn và mã giao dịch
    private String invoiceNumber;      // e.g. "INV-20261010-48291"
    private String invoiceSerial;      // e.g. "SE/26E"
    private Long orderId;
    private String orderCode;          // e.g. "ORD-202610-101"
    private String gatewayTxnId;       // e.g. "TXN-1728562391-9214"
    private String status;             // "SUCCESS", "COMPLETED", "REFUNDED"
    private OffsetDateTime issuedAt;

    // Cổng và phương thức thanh toán
    private String gateway;            // "STRIPE", "VNPAY", "MOMO", "BANK_TRANSFER"
    private String paymentMethodName;  // "Thẻ quốc tế Visa/Mastercard (Stripe)", v.v.
    private String billingCycle;       // "Năm (12 tháng)" hoặc "Tháng (1 tháng)"
    private OffsetDateTime periodStart;
    private OffsetDateTime periodEnd;

    // Thông tin người mua hàng (Khách hàng)
    private Long customerId;
    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private String customerRole;

    // Thông tin đơn vị bán hàng (SmartEnglish AI EdTech)
    private String sellerCompanyName;
    private String sellerBrandName;
    private String sellerTaxCode;
    private String sellerAddress;
    private String sellerHotline;
    private String sellerEmail;
    private String sellerWebsite;

    // Danh sách dòng sản phẩm / dịch vụ
    private List<InvoiceItemDTO> items;

    // Tổng tiền và thuế
    private BigDecimal amountOriginal;
    private BigDecimal discountAmount;
    private Integer vatPercent;        // 0% theo luật thuế GTGT cho đào tạo giáo dục
    private BigDecimal vatAmount;
    private BigDecimal amountFinal;
    private String currency;           // "VND"
    private String amountInWords;      // "Ba triệu chín trăm chín mươi nghìn đồng chẵn"

    // Chữ ký điện tử & QR xác thực
    private String signedBy;
    private OffsetDateTime signedAt;
    private String verificationCode;
    private String qrVerificationUrl;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InvoiceItemDTO implements Serializable {
        private static final long serialVersionUID = 1L;

        private Integer index;
        private String planCode;
        private String planName;
        private String description;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal discount;
        private BigDecimal total;
    }
}
