package com.englishsmart.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * DTO yêu cầu hoàn tiền từ người dùng (Học viên hoặc Giáo viên)
 * Chứa ràng buộc xác thực dữ liệu chặt chẽ bảo vệ giao dịch tài chính
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserRefundRequestDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "Lý do yêu cầu hoàn tiền không được để trống")
    @Size(min = 5, max = 500, message = "Lý do hoàn tiền phải từ 5 đến 500 ký tự")
    private String reason;

    @NotBlank(message = "Tên ngân hàng nhận tiền hoàn không được để trống")
    @Size(max = 100, message = "Tên ngân hàng không được vượt quá 100 ký tự")
    private String bankName;

    @NotBlank(message = "Số tài khoản nhận tiền hoàn không được để trống")
    @Pattern(regexp = "^[0-9A-Za-z]{6,30}$", message = "Số tài khoản ngân hàng không hợp lệ (6-30 ký tự số/chữ)")
    private String accountNumber;

    @NotBlank(message = "Tên chủ tài khoản thụ hưởng không được để trống")
    @Size(min = 2, max = 100, message = "Tên chủ tài khoản thụ hưởng phải từ 2 đến 100 ký tự")
    private String accountHolderName;
}
