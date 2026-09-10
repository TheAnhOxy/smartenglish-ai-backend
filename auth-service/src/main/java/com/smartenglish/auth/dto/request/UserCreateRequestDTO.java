package com.smartenglish.auth.dto.request;

import com.smartenglish.auth.enums.SubscriptionPlan;
import com.smartenglish.auth.enums.UserRole;
import jakarta.validation.constraints.Email;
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
public class UserCreateRequestDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "Họ tên không được để trống")
    @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
    private String displayName;

    @NotBlank(message = "Email không được để trống")
    @Email(message = "Email không đúng định dạng")
    private String email;

    @NotBlank(message = "Mật khẩu không được để trống")
    @Size(min = 6, message = "Mật khẩu tối thiểu 6 ký tự")
    private String password;

    private String phone;

    private String username;

    private String avatarUrl;

    @Builder.Default
    private UserRole role = UserRole.STUDENT;

    @Builder.Default
    private SubscriptionPlan plan = SubscriptionPlan.FREE;

    private String cefrLevel;

    private String targetGoal;

    private String bio;
}
