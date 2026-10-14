package com.smartenglish.auth.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartenglish.auth.dto.response.PageResponseDTO;
import com.smartenglish.auth.dto.response.TeacherRegistrationResponseDTO;
import com.smartenglish.auth.entity.TeacherRegistration;
import com.smartenglish.auth.entity.User;
import com.smartenglish.auth.enums.SubscriptionPlan;
import com.smartenglish.auth.enums.UserRole;
import com.smartenglish.auth.exception.ResourceNotFoundException;
import com.smartenglish.auth.repository.TeacherRegistrationRepository;
import com.smartenglish.auth.repository.UserRepository;
import com.smartenglish.auth.service.AdminTeacherService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminTeacherServiceImpl implements AdminTeacherService {

    private final TeacherRegistrationRepository teacherRegistrationRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;
    private final org.modelmapper.ModelMapper modelMapper;
    private final com.smartenglish.auth.client.NotificationProducerClient notificationProducerClient;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "teacher_registrations_page", key = "{#status, #page, #size}")
    public PageResponseDTO<TeacherRegistrationResponseDTO> getRegistrations(String status, int page, int size) {
        int pageIndex = Math.max(0, page - 1);
        int pageSize = Math.max(1, Math.min(100, size));
        Pageable pageable = PageRequest.of(pageIndex, pageSize, Sort.by(Sort.Direction.DESC, "submittedAt"));

        Specification<TeacherRegistration> spec = (root, query, cb) -> {
            if (status != null && !status.trim().isEmpty() && !"all".equalsIgnoreCase(status.trim())) {
                return cb.equal(cb.lower(root.get("status")), status.trim().toLowerCase(Locale.ROOT));
            }
            return cb.conjunction();
        };

        Page<TeacherRegistration> resultPage = teacherRegistrationRepository.findAll(spec, pageable);
        List<TeacherRegistrationResponseDTO> dtos = resultPage.getContent().stream()
                .map(this::mapToDTO)
                .toList();

        return PageResponseDTO.<TeacherRegistrationResponseDTO>builder()
                .items(dtos)
                .total(resultPage.getTotalElements())
                .page(page)
                .size(pageSize)
                .totalPages(resultPage.getTotalPages())
                .build();
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "teacher_registrations_page", allEntries = true),
            @CacheEvict(value = "teacher_pending_count", allEntries = true),
            @CacheEvict(value = "users_page", allEntries = true),
            @CacheEvict(value = "users_detail", allEntries = true)
    })
    public TeacherRegistrationResponseDTO approveRegistration(Long id, String note) {
        TeacherRegistration reg = teacherRegistrationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ đăng ký giáo viên với ID: " + id));

        reg.setStatus("approved");
        reg.setReviewedAt(OffsetDateTime.now());
        if (note != null && !note.trim().isEmpty()) {
            reg.setNote(note.trim());
        } else {
            reg.setNote("Đã xác minh bằng cấp & cấp quyền Teacher Pro");
        }

        // Check if user already exists with this email
        Optional<User> existingUserOpt = userRepository.findByEmail(reg.getEmail().trim().toLowerCase(Locale.ROOT));
        User teacherUser;
        if (existingUserOpt.isPresent()) {
            teacherUser = existingUserOpt.get();
            teacherUser.setRole(UserRole.TEACHER);
            teacherUser.setPlan(SubscriptionPlan.TEACHER_PRO);
            teacherUser.setIsActive(true); // Kích hoạt tài khoản giáo viên ngay khi admin phê duyệt
            if (reg.getPhone() != null && (teacherUser.getPhone() == null || teacherUser.getPhone().isEmpty())) {
                teacherUser.setPhone(reg.getPhone());
            }
            teacherUser = userRepository.save(teacherUser);
            log.info("Upgraded existing user ID: {} to TEACHER with TEACHER_PRO and isActive=true", teacherUser.getId());
        } else {
            String username = reg.getEmail().split("@")[0] + "_" + System.currentTimeMillis() % 10000;
            String encodedName = URLEncoder.encode(reg.getFullName().trim(), StandardCharsets.UTF_8);
            String avatarUrl = "https://ui-avatars.com/api/?name=" + encodedName + "&background=6366F1&color=fff";
            String cleanPhone = (reg.getPhone() != null && !reg.getPhone().trim().isEmpty())
                    ? reg.getPhone().trim()
                    : null;

            teacherUser = User.builder()
                    .email(reg.getEmail().trim().toLowerCase(Locale.ROOT))
                    .displayName(reg.getFullName().trim())
                    .phone(cleanPhone)
                    .username(username)
                    .avatarUrl(avatarUrl)
                    .passwordHash(passwordEncoder.encode("Teacher123@"))
                    .role(UserRole.TEACHER)
                    .plan(SubscriptionPlan.TEACHER_PRO)
                    .cefrLevel("C1")
                    .targetGoal("Giảng dạy tiếng Anh & Luyện thi")
                    .bio(reg.getEducation() != null ? reg.getEducation() : "Giảng viên tiếng Anh chuyên nghiệp")
                    .countryCode("VN")
                    .referralCode("REF" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase())
                    .referredBy(null)
                    .dailyGoalXp((short) 100)
                    .onboardingCompleted(true)
                    .failedLoginAttempts((short) 0)
                    .ttsVoice("en-US")
                    .ttsSpeed(BigDecimal.valueOf(1.0))
                    .isActive(true)
                    .isEmailVerified(true)
                    .lastLoginAt(null)
                    .uiLanguage("vi")
                    .timezone("Asia/Ho_Chi_Minh")
                    .build();
            teacherUser = userRepository.save(teacherUser);
            log.info("Created new TEACHER user ID: {} for approved registration", teacherUser.getId());
        }

        reg.setUserId(teacherUser.getId());
        TeacherRegistration updated = teacherRegistrationRepository.save(reg);

        // Phát sự kiện Duyệt hồ sơ Giảng viên sang notification-service (Async)
        notificationProducerClient.sendTeacherApproved(teacherUser.getId(), teacherUser.getEmail(), reg.getFullName());

        return mapToDTO(updated);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "teacher_registrations_page", allEntries = true),
            @CacheEvict(value = "teacher_pending_count", allEntries = true)
    })
    public TeacherRegistrationResponseDTO rejectRegistration(Long id, String note) {
        TeacherRegistration reg = teacherRegistrationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ đăng ký giáo viên với ID: " + id));

        reg.setStatus("rejected");
        reg.setReviewedAt(OffsetDateTime.now());
        if (note != null && !note.trim().isEmpty()) {
            reg.setNote(note.trim());
        } else {
            reg.setNote("Hồ sơ minh chứng chưa đáp ứng yêu cầu");
        }

        TeacherRegistration updated = teacherRegistrationRepository.save(reg);
        log.info("Rejected teacher registration ID: {}", id);

        // Phát sự kiện Từ chối hồ sơ Giảng viên sang notification-service (Async)
        notificationProducerClient.sendTeacherRejected(reg.getUserId(), reg.getEmail(), reg.getFullName(), reg.getNote());

        return mapToDTO(updated);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "teacher_registrations_page", allEntries = true),
            @CacheEvict(value = "teacher_pending_count", allEntries = true)
    })
    public void deleteRegistration(Long id) {
        TeacherRegistration reg = teacherRegistrationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ đăng ký giáo viên với ID: " + id));
        teacherRegistrationRepository.delete(reg);
        log.info("Deleted teacher registration ID: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "teacher_pending_count")
    public long countPendingRegistrations() {
        return teacherRegistrationRepository.countByStatus("pending");
    }

    private TeacherRegistrationResponseDTO mapToDTO(TeacherRegistration reg) {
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
}
