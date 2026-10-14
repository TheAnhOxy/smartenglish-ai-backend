package com.englishsmart.payment.dto.request;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * DTO phê duyệt hoặc từ chối hoàn tiền từ Quản trị viên
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminRefundRequestDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Size(max = 500, message = "Lý do đối soát không được vượt quá 500 ký tự")
    private String reason;
}
