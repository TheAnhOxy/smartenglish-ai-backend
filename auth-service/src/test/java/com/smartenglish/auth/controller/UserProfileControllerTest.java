package com.smartenglish.auth.controller;

import com.smartenglish.auth.dto.request.ChangePasswordRequestDTO;
import com.smartenglish.auth.dto.request.UpdateProfileRequestDTO;
import com.smartenglish.auth.dto.response.UserProfileResponseDTO;
import com.smartenglish.auth.exception.GlobalExceptionHandling;
import com.smartenglish.auth.exception.InvalidDataException;
import com.smartenglish.auth.security.JwtProvider;
import com.smartenglish.auth.service.UserProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UserProfileControllerTest {

    private MockMvc mockMvc;

    @Mock
    private UserProfileService userProfileService;

    @Mock
    private JwtProvider jwtProvider;

    @InjectMocks
    private UserProfileController userProfileController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(userProfileController)
                .setControllerAdvice(new GlobalExceptionHandling())
                .build();
    }

    @Test
    @DisplayName("GET /users/me mà không có Authorization header thì trả về 401 Unauthorized")
    void getProfile_missingToken_returns401() throws Exception {
        when(jwtProvider.extractUserId(null))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Yêu cầu đăng nhập"));

        mockMvc.perform(get("/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("GET /users/me với token hợp lệ thì lấy đúng hồ sơ từ subject và không phụ thuộc query param")
    void getProfile_validToken_returnsProfileFromSubject() throws Exception {
        String token = "Bearer valid.jwt.token";
        when(jwtProvider.extractUserId(token)).thenReturn(42L);
        when(userProfileService.getUserProfile(42L)).thenReturn(
                UserProfileResponseDTO.builder()
                        .id(42L)
                        .displayName("Nguyễn Văn A")
                        .email("nguyenvana@example.com")
                        .build()
        );

        // Truyền thêm query param giả định client xấu cố ý gửi ?userId=1
        mockMvc.perform(get("/users/me?userId=1")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data.id").value(42L))
                .andExpect(jsonPath("$.data.displayName").value("Nguyễn Văn A"));

        // Xác thực chắc chắn service được gọi với 42L từ JWT chứ không phải 1L từ query
        verify(userProfileService).getUserProfile(42L);
        verify(userProfileService, never()).getUserProfile(1L);
    }

    @Test
    @DisplayName("PUT /users/me/password nếu sai mật khẩu cũ thì trả về 409 Conflict")
    void changePassword_wrongOldPassword_returnsConflict() throws Exception {
        String token = "Bearer valid.jwt.token";
        when(jwtProvider.extractUserId(token)).thenReturn(42L);
        doThrow(new InvalidDataException("Mật khẩu hiện tại không chính xác"))
                .when(userProfileService).changePassword(eq(42L), any(ChangePasswordRequestDTO.class));

        mockMvc.perform(put("/users/me/password")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "oldPassword": "WrongPassword123!",
                                    "newPassword": "NewPassword123!",
                                    "confirmPassword": "NewPassword123!"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Mật khẩu hiện tại không chính xác"));
    }

    @Test
    @DisplayName("PUT /users/me cập nhật hồ sơ chỉ áp dụng cho người dùng được xác thực bởi token")
    void updateProfile_validToken_updatesOnlyAuthenticatedUser() throws Exception {
        String token = "Bearer valid.jwt.token";
        when(jwtProvider.extractUserId(token)).thenReturn(99L);
        when(userProfileService.updateProfile(eq(99L), any(UpdateProfileRequestDTO.class)))
                .thenReturn(UserProfileResponseDTO.builder()
                        .id(99L)
                        .displayName("Tên Mới")
                        .build());

        mockMvc.perform(put("/users/me?userId=1")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "displayName": "Tên Mới"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data.displayName").value("Tên Mới"));

        verify(userProfileService).updateProfile(eq(99L), any(UpdateProfileRequestDTO.class));
        verify(userProfileService, never()).updateProfile(eq(1L), any());
    }
}
