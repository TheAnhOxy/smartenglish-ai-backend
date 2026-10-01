package com.englishsmart.social.dto.request;

import com.englishsmart.social.enums.ReportContentType;
import com.englishsmart.social.enums.ReportSeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class CreateReportRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "Mã đối tượng bị báo cáo (targetId) không được để trống")
    private String targetId;

    @NotNull(message = "Loại nội dung vi phạm (contentType) không được để trống")
    private ReportContentType contentType; // POST, COMMENT, USER_PROFILE, MESSAGE

    private Long reportedUserId;

    @Size(max = 100, message = "Tên người bị báo cáo tối đa 100 ký tự")
    private String reportedUserName;

    @Size(max = 100, message = "Handle người bị báo cáo tối đa 100 ký tự")
    private String reportedUserHandle;

    private String reportedUserAvatar;

    @NotBlank(message = "Lý do báo cáo không được để trống")
    @Size(max = 255, message = "Lý do báo cáo tối đa 255 ký tự")
    private String reason; // Ngôn từ kích động, Spam / Quảng cáo, v.v.

    @Size(max = 1000, message = "Ghi chú chi tiết tối đa 1000 ký tự")
    private String note;

    @Size(max = 2000, message = "Nội dung trích dẫn tối đa 2000 ký tự")
    private String contentPreview;

    private ReportSeverity severity;

    private Long reporterId;

    @Size(max = 100, message = "Tên người báo cáo tối đa 100 ký tự")
    private String reporterName;

    private String reporterAvatar;
}
