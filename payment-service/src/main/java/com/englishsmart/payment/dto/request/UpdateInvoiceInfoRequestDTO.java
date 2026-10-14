package com.englishsmart.payment.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * DTO cập nhật thông tin xuất hóa đơn đỏ (MST, cơ quan, địa chỉ)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateInvoiceInfoRequestDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Pattern(regexp = "^([0-9]{10}|[0-9]{10}-[0-9]{3}|[0-9]{13})?$", message = "Mã số thuế không đúng định dạng (10 số doanh nghiệp hoặc 13 số chi nhánh)")
    private String customerTaxCode;

    @Size(max = 255, message = "Tên cơ quan, trường học hoặc tổ chức không được vượt quá 255 ký tự")
    private String companyName;

    @Size(max = 255, message = "Địa chỉ xuất hóa đơn không được vượt quá 255 ký tự")
    private String customerAddress;

    @Email(message = "Email nhận hóa đơn điện tử không đúng định dạng")
    @Size(max = 120, message = "Email không được vượt quá 120 ký tự")
    private String customerEmail;
}
