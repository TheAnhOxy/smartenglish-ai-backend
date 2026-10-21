package com.englishsmart.payment.controller;

import com.englishsmart.payment.dto.request.ManualMatchRequestDTO;
import com.englishsmart.payment.dto.request.SepayWebhookPayload;
import com.englishsmart.payment.dto.response.ApiResponse;
import com.englishsmart.payment.dto.response.InvoiceDetailDTO;
import com.englishsmart.payment.dto.response.SepayTransactionDTO;
import com.englishsmart.payment.security.JwtIdentityService;
import com.englishsmart.payment.service.InvoiceService;
import com.englishsmart.payment.service.SepayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@Validated
@RestController
@RequestMapping
@RequiredArgsConstructor
@Tag(name = "SePay & E-Invoicing Controller", description = "Điểm tiếp nhận Webhook SePay VietQR và tra cứu Hóa đơn điện tử NĐ 123")
public class SepayWebhookController {

    private final SepayService sepayService;
    private final InvoiceService invoiceService;
    private final JwtIdentityService identityService;

    @Operation(summary = "Tiếp nhận Webhook biến động số dư từ SePay", description = "Xác thực token, chống Double Spending và tự động kích hoạt gói VIP")
    @PostMapping({"/api/v1/payment/webhook/sepay", "/api/v1/payment/webhooks/sepay", "/payment/webhook/sepay"})
    public ResponseEntity<Map<String, Object>> handleSepayWebhook(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @Valid @RequestBody SepayWebhookPayload payload
    ) {
        String maskedAccount = payload.getAccountNumber() != null
                ? payload.getAccountNumber().replaceAll(".(?=.{4})", "*")
                : "N/A";
        log.info("Incoming SePay Webhook: id={}, gateway={}, transferType={}, amount={}, maskedAccount={}, code={}",
                payload.getId(), payload.getGateway(), payload.getTransferType(), payload.getTransferAmount(), maskedAccount, payload.getCode());

        if (!sepayService.verifyWebhookAuthorization(authHeader)) {
            log.warn("Từ chối Webhook SePay: Sai Authorization webhook token header");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "success", false,
                    "message", "Unauthorized Webhook Access"
            ));
        }

        boolean success = sepayService.processSepayWebhook(payload);
        return ResponseEntity.ok(Map.of(
                "success", success,
                "message", success ? "Webhook processed successfully" : "Failed to process webhook"
            ));
    }

    @Operation(summary = "Kiểm tra trạng thái đơn hàng theo mã orderCode", description = "Dùng cho Frontend Web/Mobile lắng nghe kết quả khi khách hàng quét QR")
    @GetMapping({"/api/v1/payment/orders/{orderCode}/status", "/payment/orders/{orderCode}/status"})
    public ResponseEntity<ApiResponse> getOrderStatus(
            @PathVariable @Pattern(regexp = "^[A-Za-z0-9\\-_]{3,40}$", message = "Mã đơn hàng không hợp lệ") String orderCode
    ) {
        Map<String, Object> data = sepayService.getOrderStatus(orderCode);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy trạng thái đơn hàng thành công")
                .data(data)
                .build());
    }

    @Operation(summary = "Lấy thông tin mã VietQR tĩnh thu tại quầy", description = "Dùng cho modal QR tĩnh thu trực tiếp tại quầy hoặc tư vấn")
    @GetMapping({"/api/v1/payment/sepay/qr-static", "/admin/sepay/qr-static", "/payment/sepay/qr-static"})
    public ResponseEntity<ApiResponse> getStaticQr() {
        Map<String, Object> data = sepayService.getStaticQrData();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy mã QR tĩnh thu học phí thành công")
                .data(data)
                .build());
    }

    @Operation(summary = "Lấy danh sách sổ phụ SePay phục vụ Đối soát (Tab 2)", description = "Danh sách biến động số dư SePay đối soát với các đơn mua gói Premium")
    @GetMapping({"/api/v1/payment/admin/sepay-transactions", "/admin/sepay-transactions"})
    public ResponseEntity<ApiResponse> getSepayTransactions(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(required = false) String matchStatus
    ) {
        identityService.requireAdmin(authHeader);
        List<SepayTransactionDTO> list = sepayService.getSepayTransactions(matchStatus);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách đối soát SePay thành công")
                .data(list)
                .build());
    }

    @Operation(summary = "Khớp lệnh đối soát thủ công (Tab 2)", description = "Admin gạch nợ thủ công khi khách chuyển khoản gõ sai cú pháp")
    @PostMapping({"/api/v1/payment/admin/sepay-transactions/{id}/match", "/admin/sepay-transactions/{id}/match"})
    public ResponseEntity<ApiResponse> manualMatchTransaction(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable @Positive(message = "ID giao dịch phải là số dương") Long id,
            @Valid @RequestBody ManualMatchRequestDTO request
    ) {
        identityService.requireAdmin(authHeader);
        SepayTransactionDTO dto = sepayService.manualMatchTransaction(id, request.getOrderCode());
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã khớp lệnh và gạch nợ thành công cho đơn " + request.getOrderCode())
                .data(dto)
                .build());
    }

    @Operation(summary = "Lấy danh sách hóa đơn điện tử chuẩn NĐ 123 (Tab 1)", description = "Danh sách hóa đơn bán hàng cho các gói Premium")
    @GetMapping({"/api/v1/payment/invoices", "/admin/invoices", "/payment/admin/invoices"})
    public ResponseEntity<ApiResponse> getInvoices(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(required = false) String cqtStatus,
            @RequestParam(required = false) String status
    ) {
        identityService.requireAdmin(authHeader);
        List<InvoiceDetailDTO> list = invoiceService.getInvoices(cqtStatus, status);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách hóa đơn điện tử thành công")
                .data(list)
                .build());
    }
}
