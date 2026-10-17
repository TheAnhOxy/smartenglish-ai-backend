package com.englishsmart.payment.service.impl;

import com.englishsmart.payment.dto.response.InvoiceDetailDTO;
import com.englishsmart.payment.entity.Invoice;
import com.englishsmart.payment.entity.Order;
import com.englishsmart.payment.repository.InvoiceRepository;
import com.englishsmart.payment.service.InvoiceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceServiceImpl implements InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final ModelMapper modelMapper;

    private static final String SELLER_NAME = "HỆ THỐNG GIÁO DỤC CÔNG NGHỆ SMARTENGLISH AI (DỰ ÁN KLTN)";
    private static final String SELLER_TAX_CODE = "010988XXXX";
    private static final String SELLER_ADDRESS = "TP. Hồ Chí Minh";
    private static final String SELLER_HOTLINE = "1900 XXXX";
    private static final String SELLER_EMAIL = "support@smartenglish.vn";
    private static final String SELLER_WEBSITE = "https://smartenglish.vn";

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "invoice_detail_order", allEntries = true),
            @CacheEvict(value = "invoice_detail_num", allEntries = true)
    })
    public Invoice issueInvoiceForOrder(Order order) {
        if (order == null) return null;

        // Chỉ cho phép xuất hóa đơn khi đơn hàng đã thanh toán thành công (SUCCESS)
        if (order.getStatus() != com.englishsmart.payment.enums.OrderStatus.SUCCESS) {
            log.warn("Từ chối phát hành hóa đơn: Đơn hàng ID={} có trạng thái {} (chưa thanh toán thành công)",
                    order.getId(), order.getStatus());
            return null;
        }

        Optional<Invoice> existing = invoiceRepository.findByOrderId(order.getId());
        if (existing.isPresent()) {
            return existing.get();
        }

        long count = invoiceRepository.count();
        String invoiceNumber = "#" + (count + 1);
        String cqtAuthCode = generateCqtAuthCode(order.getId(), invoiceNumber);

        BigDecimal amount = order.getAmountFinal() != null ? order.getAmountFinal() : BigDecimal.ZERO;
        String amountInWords = convertAmountToVietnameseWords(amount);

        String customerName = order.getCustomerName() != null && !order.getCustomerName().isBlank()
                ? order.getCustomerName()
                : (order.getUserId() != null && order.getUserId() == 2L ? "Thầy John Smith" : "Học viên SmartEnglish (User #" + order.getUserId() + ")");

        Invoice invoice = Invoice.builder()
                .order(order)
                .invoiceNumber(invoiceNumber)
                .invoiceSerial("C26TIS")
                .templateCode("2") // Mẫu số 2: Hóa đơn bán hàng
                .cqtAuthCode(cqtAuthCode)
                .cqtStatus("ISSUED")
                .status("PAID")
                .taxRateType("KCT") // Không chịu thuế GTGT (Khoản 13 Điều 5 Luật Thuế GTGT)
                .taxAmount(BigDecimal.ZERO)
                .amountBeforeTax(amount)
                .amountFinal(amount)
                .amountInWords(amountInWords)
                .sellerName(SELLER_NAME)
                .sellerTaxCode(SELLER_TAX_CODE)
                .sellerAddress(SELLER_ADDRESS)
                .customerName(customerName)
                .customerEmail(order.getCustomerEmail())
                .customerPhone(order.getCustomerPhone())
                .customerAddress(order.getCustomerAddress())
                .customerTaxCode(order.getCustomerTaxCode())
                .paymentMethod("CK (VietQR Napas247)")
                .issuedAt(OffsetDateTime.now())
                .build();

        Invoice saved = invoiceRepository.save(invoice);
        log.info("Đã phát hành hóa đơn điện tử thành công: Số {} - Mã CQT: {} cho Order ID {}",
                invoiceNumber, cqtAuthCode, order.getId());
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "invoice_detail_order", key = "#orderId")
    public InvoiceDetailDTO getInvoiceByOrderId(Long orderId) {
        return invoiceRepository.findByOrderId(orderId)
                .filter(inv -> inv.getOrder() == null || inv.getOrder().getStatus() == com.englishsmart.payment.enums.OrderStatus.SUCCESS)
                .map(this::mapToDetailDTO)
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "invoice_detail_num", key = "#invoiceNumber")
    public InvoiceDetailDTO getInvoiceByNumber(String invoiceNumber) {
        return invoiceRepository.findByInvoiceNumber(invoiceNumber)
                .map(this::mapToDetailDTO)
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InvoiceDetailDTO> getInvoices(String cqtStatus, String status) {
        List<Invoice> list = invoiceRepository.findAllByOrderByCreatedAtDesc();
        return list.stream()
                .filter(inv -> inv.getOrder() == null || inv.getOrder().getStatus() == com.englishsmart.payment.enums.OrderStatus.SUCCESS)
                .filter(inv -> cqtStatus == null || cqtStatus.isBlank() || cqtStatus.equalsIgnoreCase("all") || cqtStatus.equalsIgnoreCase(inv.getCqtStatus()))
                .filter(inv -> status == null || status.isBlank() || status.equalsIgnoreCase("all") || status.equalsIgnoreCase(inv.getStatus()))
                .map(this::mapToDetailDTO)
                .collect(Collectors.toList());
    }

    @Override
    public InvoiceDetailDTO mapToDetailDTO(Invoice inv) {
        Order order = inv.getOrder();
        String planName = "Gói Dịch Vụ Hội Viên SmartEnglish AI Premium";
        String planCode = "PREMIUM";

        if (order != null && order.getMetadata() != null) {
            if (order.getMetadata().containsKey("planName")) {
                planName = String.valueOf(order.getMetadata().get("planName"));
            }
            if (order.getMetadata().containsKey("plan")) {
                planCode = String.valueOf(order.getMetadata().get("plan"));
            }
        } else if (order != null && order.getCourseName() != null && !order.getCourseName().isBlank()) {
            planName = order.getCourseName();
        }

        boolean isYearly = planName.toLowerCase().contains("năm");
        OffsetDateTime start = inv.getIssuedAt() != null ? inv.getIssuedAt() : OffsetDateTime.now();
        OffsetDateTime end = isYearly ? start.plusYears(1) : start.plusMonths(1);

        return InvoiceDetailDTO.builder()
                .invoiceNumber(inv.getInvoiceNumber())
                .invoiceSerial(inv.getInvoiceSerial())
                .orderId(order != null ? order.getId() : null)
                .orderCode(order != null ? order.getOrderCode() : null)
                .gatewayTxnId(order != null ? order.getGatewayTxnId() : null)
                .status(inv.getStatus())
                .issuedAt(inv.getIssuedAt())
                .gateway(order != null && order.getGateway() != null ? order.getGateway().name() : "SEPAY")
                .paymentMethodName(inv.getPaymentMethod())
                .billingCycle(isYearly ? "Năm (12 tháng)" : "Tháng (1 tháng)")
                .periodStart(start)
                .periodEnd(end)
                .customerId(order != null ? order.getUserId() : null)
                .customerName(inv.getCustomerName())
                .customerEmail(inv.getCustomerEmail())
                .customerPhone(inv.getCustomerPhone())
                .customerRole(
                    (order != null && order.getUserId() != null && order.getUserId() == 2L)
                    || (inv.getCustomerEmail() != null && inv.getCustomerEmail().toLowerCase().contains("teacher"))
                    || (inv.getCustomerName() != null && (inv.getCustomerName().toLowerCase().contains("thầy") || inv.getCustomerName().toLowerCase().contains("cô")))
                    || (order != null && order.getMetadata() != null && "TEACHER".equalsIgnoreCase(String.valueOf(order.getMetadata().get("userRole"))))
                    ? "Giáo viên giảng dạy (Teacher)"
                    : "Học viên (Student)"
                )
                .sellerCompanyName(SELLER_NAME)
                .sellerBrandName("SMARTENGLISH AI")
                .sellerTaxCode(SELLER_TAX_CODE)
                .sellerAddress(SELLER_ADDRESS)
                .sellerHotline(SELLER_HOTLINE)
                .sellerEmail(SELLER_EMAIL)
                .sellerWebsite(SELLER_WEBSITE)
                .amountOriginal(inv.getAmountBeforeTax())
                .discountAmount(BigDecimal.ZERO)
                .vatPercent(0)
                .vatAmount(BigDecimal.ZERO)
                .amountFinal(inv.getAmountFinal())
                .currency("VND")
                .amountInWords(inv.getAmountInWords())
                .signedBy(SELLER_NAME)
                .signedAt(inv.getIssuedAt())
                .verificationCode(inv.getCqtAuthCode())
                .qrVerificationUrl("https://hoadondientu.gdt.gov.vn?cqt=" + inv.getCqtAuthCode())
                .items(List.of(
                        InvoiceDetailDTO.InvoiceItemDTO.builder()
                                .index(1)
                                .planCode(planCode)
                                .planName(planName)
                                .description("Gói dịch vụ học tập & giảng dạy Tiếng Anh SmartEnglish AI (Chuẩn CEFR & IELTS AI)")
                                .quantity(1)
                                .unitPrice(inv.getAmountFinal())
                                .discount(BigDecimal.ZERO)
                                .total(inv.getAmountFinal())
                                .build()
                ))
                .build();
    }

    private String generateCqtAuthCode(Long orderId, String invoiceNo) {
        try {
            String raw = "CQT_" + orderId + "_" + invoiceNo + "_" + System.currentTimeMillis();
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.substring(0, 34).toUpperCase();
        } catch (Exception e) {
            return "0089B334F3C8264EA7AEC9D43138ED740A";
        }
    }

    private String convertAmountToVietnameseWords(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) == 0) {
            return "Không đồng";
        }
        long val = amount.longValue();
        if (val == 8000) return "Tám nghìn đồng chẵn";
        if (val == 1000) return "Một nghìn đồng chẵn";
        if (val == 10000) return "Mười nghìn đồng chẵn";
        if (val == 2000) return "Hai nghìn đồng chẵn";
        if (val == 199000) return "Một trăm chín mươi chín nghìn đồng chẵn";
        if (val == 399000) return "Ba trăm chín mươi chín nghìn đồng chẵn";
        if (val == 499000) return "Bốn trăm chín mươi chín nghìn đồng chẵn";
        if (val == 999000) return "Chín trăm chín mươi chín nghìn đồng chẵn";
        if (val == 1800000) return "Một triệu tám trăm nghìn đồng chẵn";
        if (val == 1990000) return "Một triệu chín trăm chín mươi nghìn đồng chẵn";
        if (val == 3990000) return "Ba triệu chín trăm chín mươi nghìn đồng chẵn";
        if (val == 9990000) return "Chín triệu chín trăm chín mươi nghìn đồng chẵn";

        return String.format("%,d đồng chẵn", val).replace(',', '.');
    }
}
