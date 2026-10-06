package com.englishsmart.social.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResolveReportRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "Hành động xử lý (action) không được để trống")
    private String action; // HIDE_CONTENT, WARN_USER, BAN_USER, DISMISS

    @Size(max = 1000, message = "Ghi chú xử lý tối đa 1000 ký tự")
    private String note;

    private Long reviewedBy;
}
