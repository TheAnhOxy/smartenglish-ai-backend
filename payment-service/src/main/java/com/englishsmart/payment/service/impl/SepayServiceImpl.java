package com.englishsmart.payment.service.impl;

import com.englishsmart.payment.config.SepayProperties;
import com.englishsmart.payment.dto.request.SepayWebhookPayload;
import com.englishsmart.payment.dto.response.SepayTransactionDTO;
import com.englishsmart.payment.entity.Order;
import com.englishsmart.payment.entity.SepayTransaction;
import com.englishsmart.payment.entity.WebhookEvent;
import com.englishsmart.payment.enums.OrderStatus;
import com.englishsmart.payment.exception.ResourceNotFoundException;
import com.englishsmart.payment.repository.OrderRepository;
import com.englishsmart.payment.repository.SepayTransactionRepository;
import com.englishsmart.payment.repository.WebhookEventRepository;
import com.englishsmart.payment.service.InvoiceService;
import com.englishsmart.payment.service.SepayQrService;
import com.englishsmart.payment.service.SepayService;
import com.englishsmart.payment.service.SubscriptionService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SepayServiceImpl implements SepayService {

    private final SepayProperties sepayProperties;
    private final SepayQrService sepayQrService;
    private final OrderRepository orderRepository;
    private final SepayTransactionRepository sepayTransactionRepository;
    private final WebhookEventRepository webhookEventRepository;
    @Lazy
    private final SubscriptionService subscriptionService;
    private final InvoiceService invoiceService;
    private final ModelMapper modelMapper;
    private final ObjectMapper objectMapper;

    // Pattern bóc tách mã đơn hàng từ nội dung chuyển khoản (VD: SEAI849502, KH2610051747, SE1024, ORD-102)
    private static final Pattern ORDER_CODE_PATTERN = Pattern.compile("(?i)(SEAI\\d+|SEAI[A-Za-z0-9_\\-]+|STATIC[\\-_\\d]+|KH\\d+|SE\\d+|ORD[\\-_\\d]+)");

    @Override
    public boolean verifyWebhookAuthorization(String authHeader) {
        String expected = sepayProperties.getWebhookToken();
        if (expected == null || expected.isBlank()) {
            log.error("LỖI CẤU HÌNH BẢO MẬT: Thiếu SEPAY_WEBHOOK_TOKEN trong biến môi trường!");
            return false;
        }
        if (authHeader == null || authHeader.isBlank()) {
            log.warn("Webhook SePay bị từ chối: Thiếu header Authorization");
            return false;
        }
        String cleaned = authHeader.replace("Apikey ", "").replace("Bearer ", "").trim();
        // Constant-time comparison chống Timing Attack
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                cleaned.getBytes(StandardCharsets.UTF_8)
        );
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "admin_revenue_stats", allEntries = true),
            @CacheEvict(value = "admin_revenue_monthly", allEntries = true),
            @CacheEvict(value = "admin_orders", allEntries = true),
            @CacheEvict(value = "admin_premium_stats", allEntries = true)
    })
    public boolean processSepayWebhook(SepayWebhookPayload payload) {
        if (payload == null || payload.getId() == null) {
            log.warn("Payload Webhook SePay không hợp lệ (null)");
            return false;
        }

        String eventId = String.valueOf(payload.getId());

        // 1. Chống Double Spending / Race Condition: Idempotency Key check
        if (webhookEventRepository.existsByGatewayAndGatewayEventId("SEPAY", eventId)) {
            log.info("Idempotency: Giao dịch SePay ID {} đã được xử lý trước đó, bỏ qua lặp lại", eventId);
            return true;
        }

        log.info("Xử lý Webhook SePay: ID={}, Ngân hàng={}, Số tiền={} VNĐ, Nội dung={}",
                payload.getId(), payload.getGateway(), payload.getTransferAmount(), payload.getContent());

        // 2. Bóc tách mã đơn hàng từ nội dung chuyển khoản
        String extractedCode = extractOrderCode(payload.getCode(), payload.getContent());
        OffsetDateTime txTime = parseTransactionDate(payload.getTransactionDate());

        // 3. Lưu vết sổ phụ ngân hàng SePay phục vụ Đối soát (Reconciliation)
        SepayTransaction sepayTx = SepayTransaction.builder()
                .sepayId(payload.getId())
                .bankAccount(payload.getAccountNumber())
                .bankName(payload.getGateway())
                .amountIn(payload.getTransferAmount() != null ? payload.getTransferAmount() : BigDecimal.ZERO)
                .transactionContent(payload.getContent() != null ? payload.getContent() : "")
                .extractedOrderCode(extractedCode)
                .referenceCode(payload.getReferenceCode())
                .matchStatus("UNMATCHED")
                .transactionTime(txTime)
                .build();

        Order matchedOrder = null;

        // 4. Khóa dòng bản ghi (Pessimistic Lock) và gạch nợ an toàn
        if (extractedCode != null && !extractedCode.isBlank()) {
            Optional<Order> orderOpt = orderRepository.findByOrderCodeForUpdate(extractedCode);
            if (orderOpt.isPresent()) {
                matchedOrder = orderOpt.get();
                sepayTx.setOrder(matchedOrder);

                BigDecimal requiredAmount = matchedOrder.getAmountFinal() != null ? matchedOrder.getAmountFinal() : BigDecimal.ZERO;
                BigDecimal transferred = payload.getTransferAmount() != null ? payload.getTransferAmount() : BigDecimal.ZERO;

                // Kiểm tra trạng thái và chống replay: chỉ xử lý đơn hàng đang PENDING
                if (matchedOrder.getStatus() != OrderStatus.PENDING) {
                    log.warn("Đơn hàng {} có trạng thái {} không phải PENDING, bỏ qua gạch nợ lại",
                            extractedCode, matchedOrder.getStatus());
                    sepayTx.setMatchStatus("ALREADY_PROCESSED");
                } else if (transferred.compareTo(requiredAmount) >= 0) {
                    matchedOrder.setStatus(OrderStatus.SUCCESS);
                    matchedOrder.setGatewayTxnId("SEPAY-" + payload.getId());
                    sepayTx.setMatchStatus("MATCHED");
                    orderRepository.save(matchedOrder);

                    log.info("Gạch nợ đơn hàng thành công: Mã đơn {}, Số tiền {} VNĐ", matchedOrder.getOrderCode(), transferred);

                    // 1. Tự động phát hành Hóa đơn điện tử chuẩn Nghị định 123 trước
                    try {
                        com.englishsmart.payment.entity.Invoice inv = invoiceService.issueInvoiceForOrder(matchedOrder);
                        if (inv != null && inv.getInvoiceNumber() != null) {
                            matchedOrder.setInvoiceNumber(inv.getInvoiceNumber());
                            orderRepository.save(matchedOrder);
                        }
                    } catch (Exception ex) {
                        log.error("Lỗi tự động xuất hóa đơn điện tử cho Order {}: {}", matchedOrder.getId(), ex.getMessage());
                    }

                    // 2. Kích hoạt quyền lợi gói VIP cho người dùng & gửi thông báo/email
                    try {
                        subscriptionService.activateSubscriptionForOrder(matchedOrder);
                    } catch (Exception ex) {
                        log.error("Lỗi kích hoạt quyền lợi gói VIP cho Order {}: {}", matchedOrder.getId(), ex.getMessage());
                    }
                } else {
                    log.warn("Cảnh báo chuyển thiếu tiền: Đơn {} cần {} nhưng khách chỉ chuyển {}!",
                            extractedCode, requiredAmount, transferred);
                    sepayTx.setMatchStatus("PARTIALLY_PAID");
                }
            } else {
                log.info("Không tìm thấy đơn hàng tương ứng với mã bóc tách: {}", extractedCode);
            }
        }

        sepayTransactionRepository.save(sepayTx);

        // 5. Ghi nhận sự kiện Idempotency vào bảng webhook_events (đã mask thông tin nhạy cảm)
        Map<String, Object> rawMap = null;
        try {
            rawMap = objectMapper.convertValue(payload, new TypeReference<Map<String, Object>>() {});
            if (rawMap != null) {
                if (rawMap.containsKey("accountNumber") && rawMap.get("accountNumber") != null) {
                    String acc = String.valueOf(rawMap.get("accountNumber"));
                    rawMap.put("accountNumber", acc.replaceAll(".(?=.{4})", "*"));
                }
                if (rawMap.containsKey("subAccount") && rawMap.get("subAccount") != null) {
                    String sub = String.valueOf(rawMap.get("subAccount"));
                    rawMap.put("subAccount", sub.replaceAll(".(?=.{4})", "*"));
                }
            }
        } catch (Exception ignored) {}

        WebhookEvent webhookEvent = WebhookEvent.builder()
                .gateway("SEPAY")
                .gatewayEventId(eventId)
                .order(matchedOrder)
                .payload(rawMap)
                .processedAt(OffsetDateTime.now())
                .build();
        webhookEventRepository.save(webhookEvent);

        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> getOrderStatus(String orderCode) {
        if (orderCode == null || !orderCode.matches("^[A-Za-z0-9\\-_]{3,40}$")) {
            throw new IllegalArgumentException("Mã đơn hàng không hợp lệ");
        }
        Order order = orderRepository.findByOrderCode(orderCode.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng với mã: " + orderCode));

        Map<String, Object> result = new HashMap<>();
        result.put("orderCode", order.getOrderCode());
        result.put("status", order.getStatus() != null ? order.getStatus().name() : "PENDING");
        result.put("amount", order.getAmountFinal());
        result.put("paidAt", order.getCreatedAt() != null ? order.getCreatedAt() : OffsetDateTime.now());
        result.put("isSuccess", order.getStatus() == OrderStatus.SUCCESS);
        return result;
    }

    @Override
    public Map<String, Object> getStaticQrData() {
        String qrUrl = sepayQrService.generateStaticQrUrl();
        return Map.of(
                "qrUrl", qrUrl,
                "accountNumber", sepayProperties.getAccountNumber() != null ? sepayProperties.getAccountNumber() : "",
                "accountName", sepayProperties.getAccountName() != null ? sepayProperties.getAccountName() : "",
                "bankCode", sepayProperties.getBankCode() != null ? sepayProperties.getBankCode() : "MB",
                "template", sepayProperties.getQrTemplate() != null ? sepayProperties.getQrTemplate() : "compact"
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<SepayTransactionDTO> getSepayTransactions(String matchStatus) {
        List<SepayTransaction> list = (matchStatus != null && !matchStatus.isBlank() && !matchStatus.equalsIgnoreCase("all"))
                ? sepayTransactionRepository.findByMatchStatusOrderByTransactionTimeDesc(matchStatus)
                : sepayTransactionRepository.findAllByOrderByTransactionTimeDesc();

        return list.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "admin_revenue_stats", allEntries = true),
            @CacheEvict(value = "admin_revenue_monthly", allEntries = true),
            @CacheEvict(value = "admin_orders", allEntries = true),
            @CacheEvict(value = "admin_premium_stats", allEntries = true)
    })
    public SepayTransactionDTO manualMatchTransaction(Long id, String orderCode) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("ID giao dịch không hợp lệ");
        }
        if (orderCode == null || !orderCode.matches("^[A-Za-z0-9\\-_]{3,40}$")) {
            throw new IllegalArgumentException("Mã đơn hàng không hợp lệ (3-40 ký tự)");
        }

        SepayTransaction tx = sepayTransactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch SePay với ID: " + id));

        Order order = orderRepository.findByOrderCode(orderCode.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng với mã: " + orderCode));

        order.setStatus(OrderStatus.SUCCESS);
        order.setGatewayTxnId("SEPAY-MANUAL-" + tx.getSepayId());
        orderRepository.save(order);

        // 1. Lập Hóa đơn điện tử NĐ 123 trước
        try {
            com.englishsmart.payment.entity.Invoice inv = invoiceService.issueInvoiceForOrder(order);
            if (inv != null && inv.getInvoiceNumber() != null) {
                order.setInvoiceNumber(inv.getInvoiceNumber());
                orderRepository.save(order);
            }
        } catch (Exception ex) {
            log.error("Lỗi xuất hóa đơn NĐ 123 khi khớp lệnh thủ công: {}", ex.getMessage());
        }

        // 2. Kích hoạt VIP và gửi thông báo/email
        try {
            subscriptionService.activateSubscriptionForOrder(order);
        } catch (Exception ex) {
            log.error("Lỗi kích hoạt VIP khi khớp lệnh thủ công: {}", ex.getMessage());
        }

        tx.setOrder(order);
        tx.setMatchStatus("MANUAL_MATCHED");
        tx.setExtractedOrderCode(orderCode);
        SepayTransaction savedTx = sepayTransactionRepository.save(tx);

        log.info("Admin đã khớp lệnh đối soát thủ công thành công cho giao dịch {} với đơn {}", id, orderCode);
        return mapToDTO(savedTx);
    }

    private SepayTransactionDTO mapToDTO(SepayTransaction tx) {
        if (tx == null) return null;
        SepayTransactionDTO dto = SepayTransactionDTO.builder()
                .id(tx.getId())
                .sepayId(tx.getSepayId())
                .bankAccount(tx.getBankAccount())
                .bankName(tx.getBankName())
                .amountIn(tx.getAmountIn())
                .transactionContent(tx.getTransactionContent())
                .extractedOrderCode(tx.getExtractedOrderCode())
                .referenceCode(tx.getReferenceCode())
                .matchStatus(tx.getMatchStatus())
                .transactionTime(tx.getTransactionTime())
                .build();

        if (tx.getOrder() != null) {
            dto.setOrderId(tx.getOrder().getId());
            dto.setOrderCode(tx.getOrder().getOrderCode());
        } else {
            dto.setOrderCode(tx.getExtractedOrderCode());
        }
        return dto;
    }

    private String extractOrderCode(String codeFromSepay, String content) {
        if (codeFromSepay != null && !codeFromSepay.isBlank()) {
            return codeFromSepay.trim().toUpperCase();
        }
        if (content == null || content.isBlank()) {
            return null;
        }
        Matcher matcher = ORDER_CODE_PATTERN.matcher(content);
        if (matcher.find()) {
            return matcher.group(1).toUpperCase();
        }
        return null;
    }

    private OffsetDateTime parseTransactionDate(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) {
            return OffsetDateTime.now();
        }
        try {
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            LocalDateTime ldt = LocalDateTime.parse(dateStr.trim(), dtf);
            return ldt.atOffset(ZoneOffset.ofHours(7)); // Múi giờ Việt Nam +07:00
        } catch (Exception e) {
            return OffsetDateTime.now();
        }
    }
}
