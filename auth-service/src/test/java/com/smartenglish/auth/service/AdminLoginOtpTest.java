package com.smartenglish.auth.service;

import com.smartenglish.auth.client.NotificationProducerClient;
import com.smartenglish.auth.converter.UserAuthConverter;
import com.smartenglish.auth.dto.request.AdminOtpResendRequestDTO;
import com.smartenglish.auth.dto.request.AdminOtpVerifyRequestDTO;
import com.smartenglish.auth.dto.request.LoginRequestDTO;
import com.smartenglish.auth.dto.response.AdminLoginChallengeDTO;
import com.smartenglish.auth.dto.response.AuthTokenResponseDTO;
import com.smartenglish.auth.entity.RefreshToken;
import com.smartenglish.auth.entity.User;
import com.smartenglish.auth.entity.VerificationToken;
import com.smartenglish.auth.enums.UserRole;
import com.smartenglish.auth.enums.VerificationPurpose;
import com.smartenglish.auth.exception.ForBiddenException;
import com.smartenglish.auth.exception.InvalidDataException;
import com.smartenglish.auth.repository.RefreshTokenRepository;
import com.smartenglish.auth.repository.UserRepository;
import com.smartenglish.auth.repository.VerificationTokenRepository;
import com.smartenglish.auth.security.JwtProvider;
import com.smartenglish.auth.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Đăng nhập Web Portal 2 bước: mật khẩu -> OTP do auth-service sinh và kiểm tra -> token. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminLoginOtpTest {

    @Mock private UserRepository userRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private VerificationTokenRepository verificationTokenRepository;
    @Mock private UserAuthConverter userAuthConverter;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtProvider jwtProvider;
    @Mock private NotificationProducerClient notificationProducerClient;

    @InjectMocks private AuthServiceImpl authService;

    private User teacher;

    @BeforeEach
    void setUp() {
        teacher = User.builder().id(5L).email("teacher@example.com").username("teacher1")
                .passwordHash("hash").role(UserRole.TEACHER).isActive(true).build();
        when(userRepository.findByEmail("teacher@example.com")).thenReturn(Optional.of(teacher));
        when(userRepository.findByUsername(anyString())).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(passwordEncoder.matches("Secret@123", "hash")).thenReturn(true);
        when(verificationTokenRepository.save(any(VerificationToken.class))).thenAnswer(inv -> inv.getArgument(0));
        when(verificationTokenRepository.findTopByUserAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(any(), any()))
                .thenReturn(Optional.empty());
        when(jwtProvider.generateRefreshToken(any())).thenReturn("refresh-token");
        when(jwtProvider.generateAccessToken(any(), any())).thenReturn("access-token");
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> {
            RefreshToken rt = inv.getArgument(0);
            rt.setId(99L);
            return rt;
        });
        when(refreshTokenRepository.findByUser_IdAndRevokedAtIsNullAndExpiresAtAfterOrderByLastUsedAtDesc(anyLong(), any()))
                .thenReturn(List.of());
    }

    private LoginRequestDTO login(String who, String password) {
        LoginRequestDTO req = new LoginRequestDTO();
        req.setEmailOrUsername(who);
        req.setPassword(password);
        return req;
    }

    private VerificationToken pendingToken(String otp, int attempts, OffsetDateTime createdAt, OffsetDateTime expiresAt) {
        return VerificationToken.builder().user(teacher).purpose(VerificationPurpose.ADMIN_LOGIN)
                .otpCode(otp).tokenHash("challenge-1").attempts((short) attempts)
                .createdAt(createdAt).expiresAt(expiresAt).build();
    }

    private void givenChallenge(VerificationToken token) {
        when(verificationTokenRepository.findByTokenHashAndPurpose("challenge-1", VerificationPurpose.ADMIN_LOGIN))
                .thenReturn(Optional.of(token));
    }

    @Test
    @DisplayName("Bước 1: mật khẩu đúng chỉ gửi OTP, không cấp token")
    void adminLogin_correctPassword_issuesChallengeWithoutTokens() {
        AdminLoginChallengeDTO result = authService.adminLogin(login("teacher@example.com", "Secret@123"));

        assertTrue(result.getRequireOtp());
        assertNotNull(result.getChallengeId());
        assertEquals("te***@example.com", result.getMaskedEmail());
        assertEquals(300L, result.getExpiresInSec());

        ArgumentCaptor<VerificationToken> saved = ArgumentCaptor.forClass(VerificationToken.class);
        verify(verificationTokenRepository).save(saved.capture());
        VerificationToken token = saved.getValue();
        assertEquals(VerificationPurpose.ADMIN_LOGIN, token.getPurpose());
        assertTrue(token.getOtpCode().matches("\\d{6}"));
        assertEquals(result.getChallengeId(), token.getTokenHash());

        verify(notificationProducerClient).sendAuthOtp(5L, "teacher@example.com", token.getOtpCode());
        verify(jwtProvider, never()).generateAccessToken(any(), any());
        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    @DisplayName("Bước 1: sai mật khẩu không gửi OTP")
    void adminLogin_wrongPassword_noOtp() {
        assertThrows(InvalidDataException.class, () -> authService.adminLogin(login("teacher@example.com", "wrong")));
        verify(notificationProducerClient, never()).sendAuthOtp(any(), any(), any());
        verify(verificationTokenRepository, never()).save(any());
    }

    @Test
    @DisplayName("Bước 1: học viên bị chặn, không gửi OTP")
    void adminLogin_student_forbidden() {
        teacher.setRole(UserRole.STUDENT);
        assertThrows(ForBiddenException.class, () -> authService.adminLogin(login("teacher@example.com", "Secret@123")));
        verify(notificationProducerClient, never()).sendAuthOtp(any(), any(), any());
    }

    @Test
    @DisplayName("Bước 1: đăng nhập lại thì mã cũ đang chờ bị hủy")
    void adminLogin_again_invalidatesPreviousChallenge() {
        VerificationToken old = pendingToken("111111", 0, OffsetDateTime.now(), OffsetDateTime.now().plusMinutes(5));
        when(verificationTokenRepository.findTopByUserAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(teacher, VerificationPurpose.ADMIN_LOGIN))
                .thenReturn(Optional.of(old));

        authService.adminLogin(login("teacher@example.com", "Secret@123"));
        assertNotNull(old.getUsedAt());
    }

    @Test
    @DisplayName("Bước 2: OTP đúng thì cấp token và đánh dấu mã đã dùng")
    void verify_correctOtp_issuesTokens() {
        VerificationToken token = pendingToken("123456", 0, OffsetDateTime.now(), OffsetDateTime.now().plusMinutes(5));
        givenChallenge(token);

        AuthTokenResponseDTO tokens = authService.verifyAdminLoginOtp(
                AdminOtpVerifyRequestDTO.builder().challengeId("challenge-1").otpCode("123456").build());

        assertEquals("access-token", tokens.getAccessToken());
        assertEquals("refresh-token", tokens.getRefreshToken());
        assertNotNull(token.getUsedAt());
    }

    @Test
    @DisplayName("Bước 2: OTP sai tăng số lần thử, không cấp token")
    void verify_wrongOtp_countsAttempt() {
        VerificationToken token = pendingToken("123456", 0, OffsetDateTime.now(), OffsetDateTime.now().plusMinutes(5));
        givenChallenge(token);

        InvalidDataException ex = assertThrows(InvalidDataException.class, () -> authService.verifyAdminLoginOtp(
                AdminOtpVerifyRequestDTO.builder().challengeId("challenge-1").otpCode("000000").build()));
        assertTrue(ex.getMessage().contains("còn 4 lần"));
        assertEquals((short) 1, token.getAttempts());
        assertNull(token.getUsedAt());
        verify(jwtProvider, never()).generateAccessToken(any(), any());
    }

    @Test
    @DisplayName("Bước 2: sai đủ 5 lần thì mã bị khóa, kể cả nhập đúng sau đó")
    void verify_afterFiveFailures_locked() {
        VerificationToken token = pendingToken("123456", 5, OffsetDateTime.now(), OffsetDateTime.now().plusMinutes(5));
        givenChallenge(token);

        assertThrows(InvalidDataException.class, () -> authService.verifyAdminLoginOtp(
                AdminOtpVerifyRequestDTO.builder().challengeId("challenge-1").otpCode("123456").build()));
        verify(jwtProvider, never()).generateAccessToken(any(), any());
    }

    @Test
    @DisplayName("Bước 2: mã hết hạn hoặc đã dùng thì bị từ chối")
    void verify_expiredOrUsed_rejected() {
        VerificationToken expired = pendingToken("123456", 0, OffsetDateTime.now().minusMinutes(6), OffsetDateTime.now().minusMinutes(1));
        givenChallenge(expired);
        assertThrows(InvalidDataException.class, () -> authService.verifyAdminLoginOtp(
                AdminOtpVerifyRequestDTO.builder().challengeId("challenge-1").otpCode("123456").build()));

        VerificationToken used = pendingToken("123456", 0, OffsetDateTime.now(), OffsetDateTime.now().plusMinutes(5));
        used.setUsedAt(OffsetDateTime.now());
        givenChallenge(used);
        assertThrows(InvalidDataException.class, () -> authService.verifyAdminLoginOtp(
                AdminOtpVerifyRequestDTO.builder().challengeId("challenge-1").otpCode("123456").build()));
        verify(jwtProvider, never()).generateAccessToken(any(), any());
    }

    @Test
    @DisplayName("Bước 2: mã phiên không tồn tại bị từ chối")
    void verify_unknownChallenge_rejected() {
        when(verificationTokenRepository.findByTokenHashAndPurpose(anyString(), any())).thenReturn(Optional.empty());
        assertThrows(InvalidDataException.class, () -> authService.verifyAdminLoginOtp(
                AdminOtpVerifyRequestDTO.builder().challengeId("nope").otpCode("123456").build()));
    }

    @Test
    @DisplayName("Bước 2: tài khoản bị khóa trong lúc chờ mã thì không cấp token")
    void verify_userLockedMeanwhile_rejected() {
        VerificationToken token = pendingToken("123456", 0, OffsetDateTime.now(), OffsetDateTime.now().plusMinutes(5));
        givenChallenge(token);
        teacher.setIsActive(false);

        assertThrows(InvalidDataException.class, () -> authService.verifyAdminLoginOtp(
                AdminOtpVerifyRequestDTO.builder().challengeId("challenge-1").otpCode("123456").build()));
        verify(jwtProvider, never()).generateAccessToken(any(), any());
    }

    @Test
    @DisplayName("Gửi lại: phải đợi 60 giây")
    void resend_tooSoon_rejected() {
        givenChallenge(pendingToken("123456", 0, OffsetDateTime.now().minusSeconds(10), OffsetDateTime.now().plusMinutes(5)));
        assertThrows(InvalidDataException.class, () -> authService.resendAdminLoginOtp(
                AdminOtpResendRequestDTO.builder().challengeId("challenge-1").build()));
        verify(notificationProducerClient, never()).sendAuthOtp(any(), any(), any());
    }

    @Test
    @DisplayName("Gửi lại: sau 60 giây thì hủy mã cũ, sinh mã và mã phiên mới")
    void resend_afterWait_newChallenge() {
        VerificationToken old = pendingToken("123456", 2, OffsetDateTime.now().minusSeconds(70), OffsetDateTime.now().plusMinutes(4));
        givenChallenge(old);

        AdminLoginChallengeDTO result = authService.resendAdminLoginOtp(
                AdminOtpResendRequestDTO.builder().challengeId("challenge-1").build());

        assertNotNull(old.getUsedAt());
        assertNotEquals("challenge-1", result.getChallengeId());
        verify(notificationProducerClient).sendAuthOtp(eq(5L), eq("teacher@example.com"), anyString());
    }

    @Test
    @DisplayName("Gửi lại: mã phiên quá 15 phút không dùng được để gửi thư")
    void resend_staleChallenge_rejected() {
        givenChallenge(pendingToken("123456", 0, OffsetDateTime.now().minusMinutes(20), OffsetDateTime.now().minusMinutes(15)));
        assertThrows(InvalidDataException.class, () -> authService.resendAdminLoginOtp(
                AdminOtpResendRequestDTO.builder().challengeId("challenge-1").build()));
        verify(notificationProducerClient, never()).sendAuthOtp(any(), any(), any());
    }

    @Test
    @DisplayName("Cổng đăng nhập ứng dụng: giáo viên và học viên vẫn đăng nhập như cũ")
    void appLogin_teacherAndStudent_unchanged() {
        teacher.setIsEmailVerified(true);
        assertEquals("access-token", authService.login(login("teacher@example.com", "Secret@123")).getAccessToken());
        teacher.setRole(UserRole.STUDENT);
        assertEquals("access-token", authService.login(login("teacher@example.com", "Secret@123")).getAccessToken());
    }
}
