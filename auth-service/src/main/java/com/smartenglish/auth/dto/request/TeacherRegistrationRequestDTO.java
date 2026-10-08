package com.smartenglish.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeacherRegistrationRequestDTO {

    @NotBlank(message = "Họ và tên không được để trống")
    private String fullName;

    @NotBlank(message = "Email không được để trống")
    @Email(message = "Email không đúng định dạng")
    private String email;

    private String phone;

    @NotBlank(message = "Số CCCD/CMND không được để trống")
    private String identityCard;

    @NotBlank(message = "Mật khẩu không được để trống")
    @Size(min = 6, message = "Mật khẩu khởi tạo phải từ 6 ký tự trở lên")
    private String password;

    private String education;

    private String certificateType;

    private Integer experienceYears;

    private String specialty;

    /**
     * Danh sách thông tin tệp minh chứng đính kèm (Bằng cấp, CCCD, CV)
     * Mỗi phần tử chứa { name, size, type, dataUrl }
     */
    private List<Map<String, Object>> proofFiles;
}
