package com.smartenglish.auth.service.impl;

import com.smartenglish.auth.converter.UserAuthConverter;
import com.smartenglish.auth.dto.request.AdminOtpResendRequestDTO;
import com.smartenglish.auth.dto.request.AdminOtpVerifyRequestDTO;
import com.smartenglish.auth.dto.request.GoogleLoginRequestDTO;
import com.smartenglish.auth.dto.request.LoginRequestDTO;
import com.smartenglish.auth.dto.request.RefreshTokenRequestDTO;
import com.smartenglish.auth.dto.request.RegisterRequestDTO;
import com.smartenglish.auth.dto.request.ResendOtpRequestDTO;
import com.smartenglish.auth.dto.request.TeacherRegistrationRequestDTO;
import com.smartenglish.auth.dto.request.VerifyOtpRequestDTO;
import com.smartenglish.auth.dto.response.AdminLoginChallengeDTO;
import com.smartenglish.auth.dto.response.AuthTokenResponseDTO;
import com.smartenglish.auth.dto.response.RegisterResponseDTO;
import com.smartenglish.auth.dto.response.TeacherRegistrationResponseDTO;
import com.smartenglish.auth.dto.response.UserProfileResponseDTO;
import com.smartenglish.auth.entity.OAuthAccount;
import com.smartenglish.auth.entity.RefreshToken;
import com.smartenglish.auth.entity.TeacherRegistration;
import com.smartenglish.auth.entity.User;
import com.smartenglish.auth.entity.VerificationToken;
import com.smartenglish.auth.enums.OAuthProvider;
import com.smartenglish.auth.enums.SubscriptionPlan;
import com.smartenglish.auth.enums.UserRole;
import com.smartenglish.auth.enums.VerificationChannel;
import com.smartenglish.auth.enums.VerificationPurpose;
import com.smartenglish.auth.exception.ForBiddenException;
import com.smartenglish.auth.exception.InvalidDataException;
import com.smartenglish.auth.exception.ResourceNotFoundException;
import com.smartenglish.auth.repository.OAuthAccountRepository;
import com.smartenglish.auth.repository.RefreshTokenRepository;
import com.smartenglish.auth.repository.TeacherRegistrationRepository;
import com.smartenglish.auth.repository.UserRepository;
import com.smartenglish.auth.repository.VerificationTokenRepository;
import com.smartenglish.auth.security.JwtProvider;
import com.smartenglish.auth.service.AuthService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final TeacherRegistrationRepository teacherRegistrationRepository;
    private final VerificationTokenRepository verificationTokenRepository;
    private final OAuthAccountRepository oAuthAccountRepository;
    private final UserAuthConverter userAuthConverter;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final ObjectMapper objectMapper;
    private final ModelMapper modelMapper;
    private final com.smartenglish.auth.client.NotificationProducerClient notificationProducerClient;
    private final com.smartenglish.auth.security.SessionRevocationStore sessionRevocationStore;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private final SecureRandom secureRandom = new SecureRandom();

    private static final long ADMIN_OTP_TTL_SEC = 300;
    private static final long ADMIN_OTP_RESEND_SEC = 60;
    private static final long ADMIN_OTP_RESEND_WINDOW_MIN = 15;
    private static final int ADMIN_OTP_MAX_ATTEMPTS = 5;

    @Override
    @Transactional
    public RegisterResponseDTO register(RegisterRequestDTO request) {
        String cleanEmail = request.getEmail().trim().toLowerCase();
        log.info("Xử lý đăng ký tài khoản cho email: {}", cleanEmail);
        Optional<User> existing = userRepository.findByEmail(cleanEmail);
        if (existing.isPresent()) {
            User pending = existing.get();
            if (Boolean.TRUE.equals(pending.getIsEmailVerified())) {
                throw new InvalidDataException("Email đã được sử dụng trong hệ thống");
            }
            // Email đã đăng ký nhưng chưa xác thực (VD: lần trước mail OTP không tới): cập nhật mật khẩu mới
            // và gửi lại OTP thay vì báo trùng. Vẫn an toàn vì phải nhập đúng OTP gửi tới email mới đăng nhập được.
            pending.setPasswordHash(passwordEncoder.encode(request.getPassword()));
            userRepository.save(pending);
            resendOtp(ResendOtpRequestDTO.builder().email(cleanEmail).build());
            return RegisterResponseDTO.builder()
                    .email(pending.getEmail())
                    .displayName(pending.getDisplayName())
                    .requireOtp(true)
                    .expiresInSec(300L)
                    .message("Email này đã đăng ký nhưng chưa xác thực. Mã OTP mới đã được gửi về email của bạn.")
                    .build();
        }
        if (request.getUsername() != null && !request.getUsername().isBlank() && userRepository.existsByUsername(request.getUsername().trim())) {
            throw new InvalidDataException("Tên người dùng (username) đã được sử dụng");
        }
        if (request.getPhone() != null && !request.getPhone().isBlank() && userRepository.existsByPhone(request.getPhone().trim())) {
            throw new InvalidDataException("Số điện thoại đã được sử dụng trong hệ thống");
        }

        User user = userAuthConverter.toEntity(request);
        user.setIsEmailVerified(false); // Chưa xác thực email, cần mã OTP
        user = userRepository.save(user);

        // Sinh mã OTP 6 số ngẫu nhiên
        String otpCode = String.format("%06d", secureRandom.nextInt(1_000_000));

        VerificationToken token = VerificationToken.builder()
                .user(user)
                .purpose(VerificationPurpose.EMAIL_VERIFY)
                .channel(VerificationChannel.EMAIL)
                .otpCode(otpCode)
                .tokenHash(UUID.randomUUID().toString())
                .attempts((short) 0)
                .expiresAt(OffsetDateTime.now().plusMinutes(5))
                .build();
        verificationTokenRepository.save(token);

        // Gửi mã OTP xác thực qua email (Async)
        notificationProducerClient.sendAuthOtp(user.getId(), user.getEmail(), otpCode);

        return RegisterResponseDTO.builder()
                .email(user.getEmail())
                .displayName(user.getDisplayName())
                .requireOtp(true)
                .expiresInSec(300L)
                .message("Đăng ký tài khoản thành công! Mã OTP xác thực 6 số đã được gửi về email của bạn. Vui lòng xác thực trước khi đăng nhập.")
                .build();
    }

    @Override
    @Transactional
    public AuthTokenResponseDTO verifyOtp(VerifyOtpRequestDTO request) {
        String cleanEmail = request.getEmail().trim().toLowerCase();
        log.info("Xử lý xác thực mã OTP cho email: {}", cleanEmail);

        User user = userRepository.findByEmail(cleanEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản với email: " + cleanEmail));

        if (Boolean.TRUE.equals(user.getIsEmailVerified())) {
            log.info("Tài khoản {} đã được xác thực email trước đó", cleanEmail);
            return buildAuthTokenResponse(user);
        }

        VerificationToken token = verificationTokenRepository
                .findTopByUserAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(user, VerificationPurpose.EMAIL_VERIFY)
                .orElseThrow(() -> new InvalidDataException("Không tìm thấy mã OTP nào đang chờ xác thực cho tài khoản này. Vui lòng nhấn gửi lại mã."));

        if (token.getExpiresAt().isBefore(OffsetDateTime.now())) {
            throw new InvalidDataException("Mã OTP đã hết hạn (hiệu lực 5 phút). Vui lòng nhấn Gửi lại mã.");
        }

        if (token.getAttempts() != null && token.getAttempts() >= 5) {
            throw new InvalidDataException("Bạn đã nhập sai mã OTP quá 5 lần. Vui lòng nhấn Gửi lại mã mới để tiếp tục.");
        }

        if (!token.getOtpCode().equals(request.getOtpCode().trim())) {
            short attempts = (short) ((token.getAttempts() != null ? token.getAttempts() : 0) + 1);
            token.setAttempts(attempts);
            verificationTokenRepository.save(token);
            int remaining = 5 - attempts;
            if (remaining > 0) {
                throw new InvalidDataException("Mã OTP không chính xác. Bạn còn " + remaining + " lần thử.");
            } else {
                throw new InvalidDataException("Bạn đã nhập sai mã OTP quá số lần cho phép. Vui lòng nhấn Gửi lại mã mới.");
            }
        }

        // OTP chính xác
        token.setUsedAt(OffsetDateTime.now());
        verificationTokenRepository.save(token);

        user.setIsEmailVerified(true);
        user.setIsActive(true);
        user.setLastLoginAt(OffsetDateTime.now());
        user = userRepository.save(user);

        // Phát sự kiện chào mừng học viên sau khi kích hoạt thành công
        notificationProducerClient.sendAuthWelcome(user.getId(), user.getEmail(), user.getDisplayName());

        return buildAuthTokenResponse(user);
    }

    @Override
    @Transactional
    public void resendOtp(ResendOtpRequestDTO request) {
        String cleanEmail = request.getEmail().trim().toLowerCase();
        log.info("Xử lý gửi lại mã OTP cho email: {}", cleanEmail);

        User user = userRepository.findByEmail(cleanEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản với email: " + cleanEmail));

        if (Boolean.TRUE.equals(user.getIsEmailVerified())) {
            throw new InvalidDataException("Tài khoản này đã được xác thực email trước đó. Vui lòng đăng nhập.");
        }

        // Rate limit: tối thiểu 60 giây giữa các lần gửi
        Optional<VerificationToken> lastTokenOpt = verificationTokenRepository
                .findTopByUserAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(user, VerificationPurpose.EMAIL_VERIFY);

        if (lastTokenOpt.isPresent()) {
            VerificationToken lastToken = lastTokenOpt.get();
            if (lastToken.getCreatedAt() != null && lastToken.getCreatedAt().plusSeconds(60).isAfter(OffsetDateTime.now())) {
                throw new InvalidDataException("Vui lòng đợi 60 giây trước khi yêu cầu gửi lại mã OTP mới.");
            }
            // Hủy mã cũ
            lastToken.setUsedAt(OffsetDateTime.now());
            verificationTokenRepository.save(lastToken);
        }

        String otpCode = String.format("%06d", secureRandom.nextInt(1_000_000));
        VerificationToken newToken = VerificationToken.builder()
                .user(user)
                .purpose(VerificationPurpose.EMAIL_VERIFY)
                .channel(VerificationChannel.EMAIL)
                .otpCode(otpCode)
                .tokenHash(UUID.randomUUID().toString())
                .attempts((short) 0)
                .expiresAt(OffsetDateTime.now().plusMinutes(5))
                .build();
        verificationTokenRepository.save(newToken);

        notificationProducerClient.sendAuthOtp(user.getId(), user.getEmail(), otpCode);
    }

    @Override
    @Transactional
    public AuthTokenResponseDTO googleLogin(GoogleLoginRequestDTO request) {
        log.info("Xử lý đăng nhập bằng Google ID Token");
        Map<String, Object> googleClaims = verifyGoogleIdToken(request.getIdToken());

        String googleSub = (String) googleClaims.get("sub");
        String googleEmail = ((String) googleClaims.get("email")).trim().toLowerCase();
        String googleName = (String) googleClaims.getOrDefault("name", googleEmail.split("@")[0]);
        String googlePicture = (String) googleClaims.get("picture");

        // 1. Kiểm tra xem tài khoản Google này đã từng liên kết trong bảng oauth_accounts chưa
        Optional<OAuthAccount> oauthOpt = oAuthAccountRepository.findByProviderAndProviderUid(OAuthProvider.GOOGLE, googleSub);
        User user;

        if (oauthOpt.isPresent()) {
            user = oauthOpt.get().getUser();
            log.info("Đăng nhập Google thành công với tài khoản đã liên kết trước đó: {}", googleEmail);
        } else {
            // 2. Kiểm tra xem Email đã tồn tại trong bảng users chưa (trường hợp đăng ký thông thường trước đó)
            Optional<User> existingUserOpt = userRepository.findByEmail(googleEmail);
            if (existingUserOpt.isPresent()) {
                // ĐÃ TỒN TẠI TÀI KHOẢN EMAIL -> TỰ ĐỘNG LIÊN KẾT (SEAMLESS ACCOUNT LINKING)
                user = existingUserOpt.get();
                log.info("Tài khoản email {} đã tồn tại. Thực hiện tự động liên kết với Google Sub: {}", googleEmail, googleSub);

                // Nếu tài khoản trước đó chưa xác thực OTP hoặc chưa kích hoạt, Google đã chứng minh chính chủ nên tự động kích hoạt
                user.setIsEmailVerified(true);
                user.setIsActive(true);
                if (user.getAvatarUrl() == null && googlePicture != null) {
                    user.setAvatarUrl(googlePicture);
                }
                user = userRepository.save(user);
            } else {
                // CHƯA TỒN TẠI TÀI KHOẢN -> TẠO MỚI HỌC VIÊN
                log.info("Tạo mới tài khoản học viên qua Google Sign-In: {}", googleEmail);
                String username = googleEmail.split("@")[0] + "_" + UUID.randomUUID().toString().substring(0, 6);
                user = User.builder()
                        .email(googleEmail)
                        .username(username)
                        .displayName(googleName)
                        .avatarUrl(googlePicture)
                        .role(UserRole.STUDENT)
                        .plan(SubscriptionPlan.FREE)
                        .cefrLevel("A1")
                        .targetGoal("Cải thiện giao tiếp")
                        .uiLanguage("vi")
                        .timezone("Asia/Ho_Chi_Minh")
                        .ttsVoice("US")
                        .ttsSpeed(BigDecimal.valueOf(1.0))
                        .isActive(true)
                        .isEmailVerified(true)
                        .referralCode("REF_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                        .dailyGoalXp((short) 50)
                        .onboardingCompleted(false)
                        .failedLoginAttempts((short) 0)
                        .build();
                user = userRepository.save(user);

                notificationProducerClient.sendAuthWelcome(user.getId(), user.getEmail(), user.getDisplayName());
            }

            // Lưu liên kết vào bảng oauth_accounts
            OAuthAccount oauthAccount = OAuthAccount.builder()
                    .user(user)
                    .provider(OAuthProvider.GOOGLE)
                    .providerUid(googleSub)
                    .profileData(googleClaims)
                    .build();
            oAuthAccountRepository.save(oauthAccount);
        }

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new ForBiddenException("Tài khoản của bạn đã bị khóa hoặc tạm ngưng hoạt động.");
        }

        if (user.getRole() != UserRole.STUDENT) {
            throw new ForBiddenException("Tài khoản Giáo viên/Quản trị viên vui lòng sử dụng cổng quản trị Web!");
        }

        user.setFailedLoginAttempts((short) 0);
        user.setLastLoginAt(OffsetDateTime.now());
        user = userRepository.save(user);

        return buildAuthTokenResponse(user);
    }

    private Map<String, Object> verifyGoogleIdToken(String tokenStr) {
        if (tokenStr == null || tokenStr.isBlank()) {
            throw new InvalidDataException("Google Token không được để trống");
        }
        String cleanToken = tokenStr.trim();
        try {
            // 1. Thử xác thực dưới dạng id_token
            String idTokenUrl = "https://oauth2.googleapis.com/tokeninfo?id_token=" + URLEncoder.encode(cleanToken, StandardCharsets.UTF_8);
            HttpRequest req1 = HttpRequest.newBuilder().uri(URI.create(idTokenUrl)).timeout(Duration.ofSeconds(6)).GET().build();
            HttpResponse<String> res1 = httpClient.send(req1, HttpResponse.BodyHandlers.ofString());

            if (res1.statusCode() == 200) {
                Map<String, Object> claims = objectMapper.readValue(res1.body(), new TypeReference<>() {});
                if (claims != null && claims.containsKey("email")) {
                    return claims;
                }
            }

            // 2. Thử xác thực dưới dạng access_token qua Google UserInfo endpoint
            String userinfoUrl = "https://www.googleapis.com/oauth2/v3/userinfo";
            HttpRequest req2 = HttpRequest.newBuilder()
                    .uri(URI.create(userinfoUrl))
                    .timeout(Duration.ofSeconds(6))
                    .header("Authorization", "Bearer " + cleanToken)
                    .GET()
                    .build();
            HttpResponse<String> res2 = httpClient.send(req2, HttpResponse.BodyHandlers.ofString());

            if (res2.statusCode() == 200) {
                Map<String, Object> claims = objectMapper.readValue(res2.body(), new TypeReference<>() {});
                if (claims != null && claims.containsKey("email")) {
                    return claims;
                }
            }

            log.warn("Google verify thất bại cả id_token (HTTP {}) và userinfo (HTTP {})", res1.statusCode(), res2.statusCode());
            throw new InvalidDataException("Mã xác thực Google không hợp lệ hoặc đã hết hạn.");
        } catch (InvalidDataException e) {
            throw e;
        } catch (Exception e) {
            log.error("Lỗi khi kết nối xác thực Google Token: {}", e.getMessage(), e);
            throw new InvalidDataException("Không thể xác thực với Google lúc này. Vui lòng thử lại sau.");
        }
    }

    @Override
    @Transactional
    public AuthTokenResponseDTO login(LoginRequestDTO request) {
        log.info("Xử lý đăng nhập học viên cho email: {}", request.getEmailOrUsername());
        String input = request.getEmailOrUsername().trim();

        // Ràng buộc nghiêm ngặt: Học viên chỉ cho phép đăng nhập bằng Gmail / Email, không cho phép số điện thoại hay username
        if (!input.contains("@")) {
            throw new InvalidDataException("Vui lòng đăng nhập bằng địa chỉ email/Gmail (hệ thống không hỗ trợ đăng nhập bằng số điện thoại).");
        }

        User user = userRepository.findByEmail(input.toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("Tài khoản hoặc mật khẩu không chính xác"));

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new InvalidDataException("Tài khoản đã bị khóa hoặc chưa kích hoạt");
        }

        // Kiểm tra xem đã xác thực email (OTP) chưa
        if (!Boolean.TRUE.equals(user.getIsEmailVerified())) {
            throw new InvalidDataException("Tài khoản chưa được xác thực email. Vui lòng xác thực mã OTP trước khi đăng nhập.");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            short failedAttempts = (short) ((user.getFailedLoginAttempts() != null ? user.getFailedLoginAttempts() : 0) + 1);
            user.setFailedLoginAttempts(failedAttempts);
            userRepository.save(user);
            throw new InvalidDataException("Tài khoản hoặc mật khẩu không chính xác");
        }

        user.setFailedLoginAttempts((short) 0);
        user.setLastLoginAt(OffsetDateTime.now());
        user = userRepository.save(user);

        return buildAuthTokenResponse(user);
    }

    @Override
    @Transactional
    public AdminLoginChallengeDTO adminLogin(LoginRequestDTO request) {
        log.info("Xử lý đăng nhập cổng Quản trị (Admin/Teacher) cho email/username: {}", request.getEmailOrUsername());
        String input = request.getEmailOrUsername().trim();
        User user = userRepository.findByEmail(input.toLowerCase())
                .orElseGet(() -> userRepository.findByUsername(input)
                        .orElseThrow(() -> new ResourceNotFoundException("Tài khoản hoặc mật khẩu không chính xác")));

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new InvalidDataException("Tài khoản đã bị khóa hoặc chưa kích hoạt");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            short failedAttempts = (short) ((user.getFailedLoginAttempts() != null ? user.getFailedLoginAttempts() : 0) + 1);
            user.setFailedLoginAttempts(failedAttempts);
            userRepository.save(user);
            throw new InvalidDataException("Tài khoản hoặc mật khẩu không chính xác");
        }

        // Chặn tuyệt đối tài khoản học viên (Student) truy cập vào Web Quản trị
        if (user.getRole() == UserRole.STUDENT) {
            log.warn("Tài khoản học viên {} cố tình đăng nhập vào cổng quản trị", user.getEmail());
            throw new ForBiddenException("Tài khoản học viên không có quyền truy cập trang Quản trị. Vui lòng sử dụng ứng dụng di động SmartEnglish!");
        }

        user.setFailedLoginAttempts((short) 0);
        userRepository.save(user);

        // Bước 1 chỉ xác nhận mật khẩu: chưa cấp token. Token chỉ cấp ở bước 2 khi OTP đúng.
        verificationTokenRepository
                .findTopByUserAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(user, VerificationPurpose.ADMIN_LOGIN)
                .ifPresent(old -> {
                    old.setUsedAt(OffsetDateTime.now());
                    verificationTokenRepository.save(old);
                });
        return issueAdminLoginOtp(user);
    }

    @Override
    @Transactional
    public AuthTokenResponseDTO verifyAdminLoginOtp(AdminOtpVerifyRequestDTO request) {
        VerificationToken token = verificationTokenRepository
                .findByTokenHashAndPurpose(request.getChallengeId().trim(), VerificationPurpose.ADMIN_LOGIN)
                .orElseThrow(() -> new InvalidDataException("Phiên xác thực không hợp lệ. Vui lòng đăng nhập lại."));

        if (token.getUsedAt() != null) {
            throw new InvalidDataException("Mã xác thực đã được dùng hoặc đã được thay bằng mã mới. Vui lòng đăng nhập lại.");
        }
        if (token.getExpiresAt().isBefore(OffsetDateTime.now())) {
            throw new InvalidDataException("Mã xác thực đã hết hạn (hiệu lực 5 phút). Vui lòng nhấn Gửi lại mã.");
        }
        if (token.getAttempts() != null && token.getAttempts() >= ADMIN_OTP_MAX_ATTEMPTS) {
            throw new InvalidDataException("Bạn đã nhập sai quá 5 lần. Vui lòng nhấn Gửi lại mã.");
        }

        boolean matches = MessageDigest.isEqual(
                token.getOtpCode().getBytes(StandardCharsets.UTF_8),
                request.getOtpCode().trim().getBytes(StandardCharsets.UTF_8));
        if (!matches) {
            short attempts = (short) ((token.getAttempts() != null ? token.getAttempts() : 0) + 1);
            token.setAttempts(attempts);
            verificationTokenRepository.save(token);
            int remaining = ADMIN_OTP_MAX_ATTEMPTS - attempts;
            throw new InvalidDataException(remaining > 0
                    ? "Mã xác thực không chính xác. Bạn còn " + remaining + " lần thử."
                    : "Bạn đã nhập sai quá 5 lần. Vui lòng nhấn Gửi lại mã.");
        }

        User user = token.getUser();
        // Tài khoản có thể bị khóa hoặc đổi vai trò trong lúc chờ nhập mã
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new InvalidDataException("Tài khoản đã bị khóa hoặc chưa kích hoạt");
        }
        if (user.getRole() == UserRole.STUDENT) {
            throw new ForBiddenException("Tài khoản học viên không có quyền truy cập trang Quản trị.");
        }

        token.setUsedAt(OffsetDateTime.now());
        verificationTokenRepository.save(token);

        user.setLastLoginAt(OffsetDateTime.now());
        user = userRepository.save(user);
        return buildAuthTokenResponse(user);
    }

    @Override
    @Transactional
    public AdminLoginChallengeDTO resendAdminLoginOtp(AdminOtpResendRequestDTO request) {
        VerificationToken token = verificationTokenRepository
                .findByTokenHashAndPurpose(request.getChallengeId().trim(), VerificationPurpose.ADMIN_LOGIN)
                .orElseThrow(() -> new InvalidDataException("Phiên xác thực không hợp lệ. Vui lòng đăng nhập lại."));

        if (token.getUsedAt() != null) {
            throw new InvalidDataException("Phiên xác thực đã kết thúc. Vui lòng đăng nhập lại.");
        }
        if (token.getCreatedAt() != null
                && token.getCreatedAt().plusSeconds(ADMIN_OTP_RESEND_SEC).isAfter(OffsetDateTime.now())) {
            throw new InvalidDataException("Vui lòng đợi 60 giây trước khi yêu cầu gửi lại mã.");
        }
        // Chỉ gửi lại trong thời gian ngắn sau khi nhập đúng mật khẩu, tránh dùng mã phiên cũ để gửi mail liên tục
        if (token.getCreatedAt() != null
                && token.getCreatedAt().plusMinutes(ADMIN_OTP_RESEND_WINDOW_MIN).isBefore(OffsetDateTime.now())) {
            throw new InvalidDataException("Phiên xác thực đã quá hạn. Vui lòng đăng nhập lại.");
        }

        token.setUsedAt(OffsetDateTime.now());
        verificationTokenRepository.save(token);
        return issueAdminLoginOtp(token.getUser());
    }

    /** Sinh OTP 6 số, lưu kèm mã phiên ngẫu nhiên, gửi qua email bằng kênh nội bộ của notification-service. */
    private AdminLoginChallengeDTO issueAdminLoginOtp(User user) {
        String otpCode = String.format("%06d", secureRandom.nextInt(1_000_000));
        String challengeId = UUID.randomUUID().toString();

        VerificationToken token = VerificationToken.builder()
                .user(user)
                .purpose(VerificationPurpose.ADMIN_LOGIN)
                .channel(VerificationChannel.EMAIL)
                .otpCode(otpCode)
                .tokenHash(challengeId)
                .attempts((short) 0)
                .expiresAt(OffsetDateTime.now().plusSeconds(ADMIN_OTP_TTL_SEC))
                .build();
        verificationTokenRepository.save(token);

        notificationProducerClient.sendAuthOtp(user.getId(), user.getEmail(), otpCode);

        return AdminLoginChallengeDTO.builder()
                .requireOtp(true)
                .challengeId(challengeId)
                .maskedEmail(maskEmail(user.getEmail()))
                .expiresInSec(ADMIN_OTP_TTL_SEC)
                .resendAfterSec(ADMIN_OTP_RESEND_SEC)
                .build();
    }

    private static String maskEmail(String email) {
        if (email == null || !email.contains("@")) return "";
        int at = email.indexOf('@');
        String name = email.substring(0, at);
        String shown = name.length() <= 2 ? name.substring(0, 1) : name.substring(0, 2);
        return shown + "***" + email.substring(at);
    }

    private void revokeSessions(java.util.List<RefreshToken> sessions) {
        if (sessions.isEmpty()) return;
        OffsetDateTime now = OffsetDateTime.now();
        sessions.forEach(s -> s.setRevokedAt(now));
        refreshTokenRepository.saveAll(sessions);
        sessionRevocationStore.markRevoked(sessions.stream().map(RefreshToken::getId).toList());
        log.info("Đã đăng xuất {} phiên cũ của tài khoản quản trị {}", sessions.size(), sessions.get(0).getUser().getId());
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponseDTO getCurrentUser(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new InvalidDataException("Token xác thực không hợp lệ hoặc thiếu tiền tố Bearer");
        }
        String token = authHeader.substring(7).trim();
        if (!jwtProvider.validateToken(token)) {
            throw new InvalidDataException("Token xác thực không hợp lệ hoặc đã hết hạn");
        }

        var claims = jwtProvider.parseToken(token);
        String userIdStr = claims.getSubject();
        Long userId = Long.valueOf(userIdStr);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin người dùng với ID: " + userId));

        if (!user.getIsActive()) {
            throw new ForBiddenException("Tài khoản đã bị khóa");
        }

        return userAuthConverter.toProfileResponse(user);
    }


    @Override
    @Transactional
    public AuthTokenResponseDTO refreshToken(RefreshTokenRequestDTO request) {
        log.info("Xử lý cấp mới access token từ refresh token");
        RefreshToken token = refreshTokenRepository.findByTokenHashAndRevokedAtIsNull(request.getRefreshToken())
                .orElseThrow(() -> new InvalidDataException("Refresh token không hợp lệ hoặc đã bị thu hồi"));

        if (token.getExpiresAt() != null && token.getExpiresAt().isBefore(OffsetDateTime.now())) {
            token.setRevokedAt(OffsetDateTime.now());
            refreshTokenRepository.save(token);
            throw new InvalidDataException("Refresh token đã hết hạn");
        }

        // Xoay vòng ngay trên cùng phiên: token cũ mất hiệu lực, phiên (thiết bị) giữ nguyên id
        User user = token.getUser();
        String newRefresh = jwtProvider.generateRefreshToken(user);
        token.setTokenHash(newRefresh);
        token.setLastUsedAt(OffsetDateTime.now());
        token.setExpiresAt(OffsetDateTime.now().plusDays(REFRESH_TOKEN_DAYS));
        refreshTokenRepository.save(token);

        return toTokenResponse(user, jwtProvider.generateAccessToken(user, token.getId()), newRefresh);
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            refreshTokenRepository.findByTokenHashAndRevokedAtIsNull(refreshToken).ifPresent(token -> {
                token.setRevokedAt(OffsetDateTime.now());
                refreshTokenRepository.save(token);
                sessionRevocationStore.markRevoked(java.util.List.of(token.getId()));
            });
        }
    }

    private static final int REFRESH_TOKEN_DAYS = 30;

    /** Mỗi lần đăng nhập tạo một phiên mới (một dòng refresh_tokens) kèm thông tin thiết bị của request. */
    private AuthTokenResponseDTO buildAuthTokenResponse(User user) {
        // Tài khoản quản trị chỉ được đăng nhập trên một thiết bị: đăng nhập mới đẩy các phiên cũ ra ngay
        java.util.List<RefreshToken> previousSessions = user.getRole() == UserRole.ADMIN
                ? refreshTokenRepository.findByUser_IdAndRevokedAtIsNullAndExpiresAtAfterOrderByLastUsedAtDesc(user.getId(), OffsetDateTime.now())
                : java.util.List.of();
        revokeSessions(previousSessions);

        String refreshTokenStr = jwtProvider.generateRefreshToken(user);
        com.smartenglish.auth.security.RequestDeviceInfo device =
                com.smartenglish.auth.security.RequestDeviceInfo.fromCurrentRequest();

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(refreshTokenStr)
                .deviceInfo(device.asMap())
                .ipAddress(device.ipAddress())
                .userAgent(device.userAgent())
                .lastUsedAt(OffsetDateTime.now())
                .expiresAt(OffsetDateTime.now().plusDays(REFRESH_TOKEN_DAYS))
                .createdAt(OffsetDateTime.now())
                .build();
        refreshToken = refreshTokenRepository.save(refreshToken);

        return toTokenResponse(user, jwtProvider.generateAccessToken(user, refreshToken.getId()), refreshTokenStr);
    }

    private AuthTokenResponseDTO toTokenResponse(User user, String accessToken, String refreshTokenStr) {
        return AuthTokenResponseDTO.builder()
                .tokenType("Bearer")
                .accessToken(accessToken)
                .refreshToken(refreshTokenStr)
                .expiresInSec(86400L)
                .user(userAuthConverter.toProfileResponse(user))
                .build();
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "teacher_registrations_page", allEntries = true),
            @CacheEvict(value = "teacher_pending_count", allEntries = true)
    })
    public TeacherRegistrationResponseDTO registerTeacher(TeacherRegistrationRequestDTO request) {
        String cleanEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        log.info("Xử lý nộp hồ sơ đăng ký giáo viên cho email: {}", cleanEmail);

        // 1. Kiểm tra nếu đã có hồ sơ đang chờ duyệt
        Optional<TeacherRegistration> existingPendingOpt = teacherRegistrationRepository.findByEmail(cleanEmail);
        if (existingPendingOpt.isPresent() && "pending".equalsIgnoreCase(existingPendingOpt.get().getStatus())) {
            throw new InvalidDataException("Email này đã nộp hồ sơ và đang chờ Ban Quản Trị xét duyệt. Vui lòng không nộp lại.");
        }

        // 2. Kiểm tra nếu user đã tồn tại và đã là giáo viên đang hoạt động
        Optional<User> existingUserOpt = userRepository.findByEmail(cleanEmail);
        if (existingUserOpt.isPresent()) {
            User existingUser = existingUserOpt.get();
            if (existingUser.getRole() == UserRole.TEACHER && Boolean.TRUE.equals(existingUser.getIsActive())) {
                throw new InvalidDataException("Tài khoản email này đã là Giáo viên chính thức trong hệ thống. Vui lòng đăng nhập.");
            }
        }

        // 3. Chuẩn bị tài khoản User (tạo mới hoặc liên kết user hiện tại)
        User targetUser;
        if (existingUserOpt.isPresent()) {
            targetUser = existingUserOpt.get();
            if (request.getPhone() != null && !request.getPhone().trim().isEmpty() && targetUser.getPhone() == null) {
                targetUser.setPhone(request.getPhone().trim());
                userRepository.save(targetUser);
            }
        } else {
            String username = cleanEmail.split("@")[0] + "_" + (System.currentTimeMillis() % 10000);
            String encodedName = URLEncoder.encode(request.getFullName().trim(), StandardCharsets.UTF_8);
            String avatarUrl = "https://ui-avatars.com/api/?name=" + encodedName + "&background=6366F1&color=fff";
            String cleanPhone = (request.getPhone() != null && !request.getPhone().trim().isEmpty())
                    ? request.getPhone().trim()
                    : null;

            targetUser = User.builder()
                    .email(cleanEmail)
                    .displayName(request.getFullName().trim())
                    .phone(cleanPhone)
                    .username(username)
                    .avatarUrl(avatarUrl)
                    .passwordHash(passwordEncoder.encode(request.getPassword()))
                    .role(UserRole.TEACHER)
                    .plan(SubscriptionPlan.FREE) // Chưa kích hoạt Teacher Pro cho đến khi Admin duyệt
                    .cefrLevel("C1")
                    .targetGoal("Giảng dạy tiếng Anh & Luyện thi")
                    .bio(request.getEducation() != null ? request.getEducation() : "Giảng viên tiếng Anh chuyên nghiệp")
                    .countryCode("VN")
                    .referralCode("REF" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase())
                    .referredBy(null)
                    .dailyGoalXp((short) 100)
                    .onboardingCompleted(true)
                    .failedLoginAttempts((short) 0)
                    .ttsVoice("en-US")
                    .ttsSpeed(BigDecimal.valueOf(1.0))
                    .isActive(false) // Chưa kích hoạt! Đợi admin phê duyệt
                    .isEmailVerified(true)
                    .lastLoginAt(null)
                    .uiLanguage("vi")
                    .timezone("Asia/Ho_Chi_Minh")
                    .build();
            targetUser = userRepository.save(targetUser);
            log.info("Tạo trước bản ghi User ID: {} (isActive=false) cho hồ sơ giáo viên", targetUser.getId());
        }

        // 4. Chuyển đổi tệp minh chứng sang chuỗi JSONB
        String proofFilesJson = "[]";
        if (request.getProofFiles() != null && !request.getProofFiles().isEmpty()) {
            try {
                proofFilesJson = objectMapper.writeValueAsString(request.getProofFiles());
            } catch (Exception e) {
                log.warn("Lỗi serialize proofFiles sang JSON: {}", e.getMessage());
            }
        }

        // 5. Lưu hồ sơ TeacherRegistration
        TeacherRegistration reg = existingPendingOpt.orElseGet(TeacherRegistration::new);
        reg.setUserId(targetUser.getId());
        reg.setFullName(request.getFullName().trim());
        reg.setEmail(cleanEmail);
        reg.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);
        reg.setIdentityCard(request.getIdentityCard() != null ? request.getIdentityCard().trim() : null);
        reg.setEducation(request.getEducation());
        reg.setCertificateType(request.getCertificateType());
        reg.setExperienceYears(request.getExperienceYears() != null ? request.getExperienceYears() : 0);
        reg.setSpecialty(request.getSpecialty());
        reg.setProofFiles(proofFilesJson);
        reg.setStatus("pending");
        reg.setNote(null);
        reg.setReviewedAt(null);
        reg.setReviewedBy(null);
        reg.setSubmittedAt(OffsetDateTime.now());

        TeacherRegistration saved = teacherRegistrationRepository.save(reg);
        log.info("Đã lưu hồ sơ đăng ký giáo viên thành công, ID: {}", saved.getId());

        return mapTeacherRegistrationToDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public TeacherRegistrationResponseDTO getTeacherRegistrationStatus(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new InvalidDataException("Vui lòng cung cấp email tra cứu");
        }
        String cleanEmail = email.trim().toLowerCase(Locale.ROOT);
        TeacherRegistration reg = teacherRegistrationRepository.findByEmail(cleanEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ đăng ký giáo viên nào với email: " + cleanEmail));
        return mapTeacherRegistrationToDTO(reg);
    }

    private TeacherRegistrationResponseDTO mapTeacherRegistrationToDTO(TeacherRegistration reg) {
        if (reg == null) return null;
        Object parsedProofFiles = null;
        if (reg.getProofFiles() != null && !reg.getProofFiles().trim().isEmpty()) {
            try {
                parsedProofFiles = objectMapper.readValue(reg.getProofFiles(), new TypeReference<>() {});
            } catch (Exception e) {
                parsedProofFiles = reg.getProofFiles();
            }
        }
        TeacherRegistrationResponseDTO dto = modelMapper.map(reg, TeacherRegistrationResponseDTO.class);
        dto.setProofFiles(parsedProofFiles);
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public com.smartenglish.auth.dto.response.SudoVerifyResponseDTO verifySudoPassword(String authHeader, String password) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new InvalidDataException("Phiên đăng nhập không hợp lệ hoặc thiếu tiền tố Bearer");
        }
        String token = authHeader.substring(7).trim();
        if (!jwtProvider.validateToken(token)) {
            throw new InvalidDataException("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại!");
        }

        var claims = jwtProvider.parseToken(token);
        String userIdStr = claims.getSubject();
        Long userId = Long.valueOf(userIdStr);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin tài khoản ID: " + userId));

        if (!user.getIsActive()) {
            throw new ForBiddenException("Tài khoản đã bị tạm khóa");
        }

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            log.warn("Xác thực Sudo thất bại cho tài khoản: {}", user.getEmail());
            throw new InvalidDataException("Mật khẩu xác thực quản trị viên không chính xác. Vui lòng kiểm tra lại!");
        }

        log.info("Xác thực Sudo Mode thành công cho Admin ID: {}, hiệu lực 15 phút", user.getId());
        return com.smartenglish.auth.dto.response.SudoVerifyResponseDTO.builder()
                .success(true)
                .expiresInSeconds(900)
                .unlockedAt(System.currentTimeMillis())
                .message("Xác thực phiên bảo mật Sudo Mode thành công")
                .build();
    }
}
