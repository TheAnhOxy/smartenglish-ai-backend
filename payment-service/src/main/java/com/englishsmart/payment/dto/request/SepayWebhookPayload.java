package com.englishsmart.payment.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * DTO nhận dữ liệu Webhook gửi đến từ SePay khi có biến động số dư tiền vào
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SepayWebhookPayload implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * ID giao dịch duy nhất do SePay cấp
     */
    @NotNull(message = "ID giao dịch SePay không được để trống")
    @Positive(message = "ID giao dịch SePay phải là số dương")
    private Long id;

    /**
     * Ngân hàng nhận tiền (VD: MBBank, Vietcombank, VietinBank)
     */
    @Size(max = 50, message = "Tên cổng ngân hàng không được vượt quá 50 ký tự")
    private String gateway;

    /**
     * Thời gian giao dịch phía ngân hàng (Định dạng: YYYY-MM-DD HH:mm:ss)
     */
    @Size(max = 30, message = "Định dạng ngày giao dịch không hợp lệ")
    private String transactionDate;

    /**
     * Số tài khoản ngân hàng nhận tiền
     */
    @Size(max = 50, message = "Số tài khoản ngân hàng không được vượt quá 50 ký tự")
    private String accountNumber;

    /**
     * Mã code nhận diện nếu SePay bóc tách được từ nội dung
     */
    @Size(max = 50, message = "Mã bóc tách không được vượt quá 50 ký tự")
    private String code;

    /**
     * Nội dung chuyển khoản gốc từ ngân hàng
     */
    @Size(max = 500, message = "Nội dung chuyển khoản không được vượt quá 500 ký tự")
    private String content;

    /**
     * Loại giao dịch: "in" (tiền vào) hoặc "out" (tiền ra)
     */
    @Size(max = 20, message = "Loại giao dịch không được vượt quá 20 ký tự")
    private String transferType;

    /**
     * Số tiền giao dịch ghi có
     */
    @NotNull(message = "Số tiền chuyển khoản không được để trống")
    @Positive(message = "Số tiền chuyển khoản phải là số dương")
    private BigDecimal transferAmount;

    /**
     * Số dư tích lũy của tài khoản sau giao dịch
     */
    private BigDecimal accumulated;

    /**
     * Tài khoản phụ (nếu có)
     */
    @Size(max = 50, message = "Tài khoản phụ không được vượt quá 50 ký tự")
    private String subAccount;

    /**
     * Mã tham chiếu ngân hàng (FT / Ref No)
     */
    @Size(max = 100, message = "Mã tham chiếu không được vượt quá 100 ký tự")
    private String referenceCode;

    /**
     * Mô tả thêm từ cổng thanh toán
     */
    @Size(max = 255, message = "Mô tả không được vượt quá 255 ký tự")
    private String description;
}
