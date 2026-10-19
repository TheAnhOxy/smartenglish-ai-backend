package com.smartenglish.auth.service.impl;

import com.smartenglish.auth.converter.UserAuthConverter;
import com.smartenglish.auth.dto.request.LoginRequestDTO;
import com.smartenglish.auth.dto.request.RefreshTokenRequestDTO;
import com.smartenglish.auth.dto.request.RegisterRequestDTO;
import com.smartenglish.auth.dto.response.AuthTokenResponseDTO;
import com.smartenglish.auth.dto.response.UserProfileResponseDTO;
import com.smartenglish.auth.entity.RefreshToken;
import com.smartenglish.auth.entity.User;
import com.smartenglish.auth.enums.UserRole;
import com.smartenglish.auth.exception.ForBiddenException;
import com.smartenglish.auth.exception.InvalidDataException;
import com.smartenglish.auth.exception.ResourceNotFoundException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartenglish.auth.dto.request.TeacherRegistrationRequestDTO;
import com.smartenglish.auth.dto.response.TeacherRegistrationResponseDTO;
import com.smartenglish.auth.entity.TeacherRegistration;
import com.smartenglish.auth.enums.SubscriptionPlan;
import com.smartenglish.auth.repository.TeacherRegistrationRepository;
import org.modelmapper.ModelMapper;
import com.smartenglish.auth.repository.RefreshTokenRepository;
import com.smartenglish.auth.repository.UserRepository;
import com.smartenglish.auth.security.JwtProvider;
import com.smartenglish.auth.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final TeacherRegistrationRepository teacherRegistrationRepository;
    private final UserAuthConverter userAuthConverter;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final ObjectMapper objectMapper;
    private final ModelMapper modelMapper;
    private final com.smartenglish.auth.client.NotificationProducerClient notificationProducerClient;

    @Override
    @Transactional
    public AuthTokenResponseDTO register(RegisterRequestDTO request) {
        log.info("Xử lý đăng ký tài khoản cho email: {}", request.getEmail());
        if (userRepository.existsByEmail(request.getEmail().trim().toLowerCase())) {
            throw new InvalidDataException("Email đã được sử dụng trong hệ thống");
        }
        if (request.getUsername() != null && !request.getUsername().isBlank() && userRepository.existsByUsername(request.getUsername().trim())) {
            throw new InvalidDataException("Tên người dùng (username) đã được sử dụng");
        }
        if (request.getPhone() != null && !request.getPhone().isBlank() && userRepository.existsByPhone(request.getPhone().trim())) {
            throw new InvalidDataException("Số điện thoại đã được sử dụng trong hệ thống");
        }

        User user = userAuthConverter.toEntity(request);
        user = userRepository.save(user);

        // Phát sự kiện Chào mừng học viên mới sang notification-service (Async)
        notificationProducerClient.sendAuthWelcome(user.getId(), user.getEmail(), user.getDisplayName());

        return buildAuthTokenResponse(user);
    }

    @Override
    @Transactional
    public AuthTokenResponseDTO login(LoginRequestDTO request) {
        log.info("Xử lý đăng nhập cho email/username: {}", request.getEmailOrUsername());
        User user = authenticateUser(request);
        return buildAuthTokenResponse(user);
    }

    @Override
    @Transactional
    public AuthTokenResponseDTO adminLogin(LoginRequestDTO request) {
        log.info("Xử lý đăng nhập cổng Quản trị (Admin/Teacher) cho email/username: {}", request.getEmailOrUsername());
        User user = authenticateUser(request);

        // Chặn tuyệt đối tài khoản học viên (Student) truy cập vào Web Quản trị
        if (user.getRole() == UserRole.STUDENT) {
            log.warn("Tài khoản học viên {} cố tình đăng nhập vào cổng quản trị", user.getEmail());
            throw new ForBiddenException("Tài khoản học viên không có quyền truy cập trang Quản trị. Vui lòng sử dụng ứng dụng di động SmartEnglish!");
        }

        return buildAuthTokenResponse(user);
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

    private User authenticateUser(LoginRequestDTO request) {
        String input = request.getEmailOrUsername().trim();
        User user = userRepository.findByEmail(input.toLowerCase())
                .orElseGet(() -> userRepository.findByUsername(input)
                        .orElseThrow(() -> new ResourceNotFoundException("Tài khoản hoặc mật khẩu không chính xác")));

        if (!user.getIsActive()) {
            throw new InvalidDataException("Tài khoản đã bị khóa hoặc chưa kích hoạt");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            short failedAttempts = (short) ((user.getFailedLoginAttempts() != null ? user.getFailedLoginAttempts() : 0) + 1);
            user.setFailedLoginAttempts(failedAttempts);
            userRepository.save(user);
            throw new InvalidDataException("Tài khoản hoặc mật khẩu không chính xác");
        }

        user.setFailedLoginAttempts((short) 0);
        user.setLastLoginAt(OffsetDateTime.now());
        return userRepository.save(user);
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

        User user = token.getUser();
        token.setLastUsedAt(OffsetDateTime.now());
        refreshTokenRepository.save(token);

        return buildAuthTokenResponse(user);
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            refreshTokenRepository.findByTokenHashAndRevokedAtIsNull(refreshToken).ifPresent(token -> {
                token.setRevokedAt(OffsetDateTime.now());
                refreshTokenRepository.save(token);
            });
        }
    }

    private AuthTokenResponseDTO buildAuthTokenResponse(User user) {
        String accessToken = jwtProvider.generateAccessToken(user);
        String refreshTokenStr = jwtProvider.generateRefreshToken(user);

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(refreshTokenStr)
                .expiresAt(OffsetDateTime.now().plusDays(30))
                .createdAt(OffsetDateTime.now())
                .build();
        refreshTokenRepository.save(refreshToken);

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
