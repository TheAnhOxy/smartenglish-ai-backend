package com.smartenglish.auth.service.impl;

import com.smartenglish.auth.dto.request.UserCreateRequestDTO;
import com.smartenglish.auth.dto.request.UserUpdateRequestDTO;
import com.smartenglish.auth.dto.response.PageResponseDTO;
import com.smartenglish.auth.dto.response.UserResponseDTO;
import com.smartenglish.auth.entity.User;
import com.smartenglish.auth.enums.SubscriptionPlan;
import com.smartenglish.auth.enums.UserRole;
import com.smartenglish.auth.exception.InvalidDataException;
import com.smartenglish.auth.exception.ResourceNotFoundException;
import com.smartenglish.auth.repository.UserRepository;
import com.smartenglish.auth.service.AdminUserService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminUserServiceImpl implements AdminUserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ModelMapper modelMapper;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "users_page", key = "{#page, #size, #search, #role, #plan, #sortBy, #sortDir}")
    public PageResponseDTO<UserResponseDTO> getUsers(
            int page,
            int size,
            String search,
            String role,
            String plan,
            String sortBy,
            String sortDir
    ) {
        int pageIndex = Math.max(0, page - 1);
        int pageSize = Math.max(1, Math.min(100, size));

        String sortProperty = resolveSortProperty(sortBy);
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(pageIndex, pageSize, Sort.by(direction, sortProperty));

        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. Search by name, email, phone, or username
            if (search != null && !search.trim().isEmpty()) {
                String searchKeyword = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                Predicate searchPredicate = cb.or(
                        cb.like(cb.lower(root.get("displayName")), searchKeyword),
                        cb.like(cb.lower(root.get("email")), searchKeyword),
                        cb.like(cb.lower(root.get("phone")), searchKeyword),
                        cb.like(cb.lower(root.get("username")), searchKeyword)
                );
                predicates.add(searchPredicate);
            }

            // 2. Filter by role ('student', 'teacher', 'admin')
            if (role != null && !role.trim().isEmpty() && !"all".equalsIgnoreCase(role.trim())) {
                UserRole roleEnum = UserRole.fromValue(role.trim());
                predicates.add(cb.equal(root.get("role"), roleEnum));
            }

            // 3. Filter by plan ('free', 'premium_monthly', 'premium_yearly', 'teacher_pro', etc.)
            if (plan != null && !plan.trim().isEmpty() && !"all".equalsIgnoreCase(plan.trim())) {
                SubscriptionPlan planEnum = SubscriptionPlan.fromValue(plan.trim());
                predicates.add(cb.equal(root.get("plan"), planEnum));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<User> userPage = userRepository.findAll(spec, pageable);
        List<UserResponseDTO> dtos = userPage.getContent().stream()
                .map(this::mapToDTO)
                .toList();

        return PageResponseDTO.<UserResponseDTO>builder()
                .items(dtos)
                .total(userPage.getTotalElements())
                .page(page)
                .size(pageSize)
                .totalPages(userPage.getTotalPages())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "users_detail", key = "#id")
    public UserResponseDTO getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng với ID: " + id));
        return mapToDTO(user);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "users_page", allEntries = true),
            @CacheEvict(value = "users_detail", allEntries = true)
    })
    public UserResponseDTO createUser(UserCreateRequestDTO request) {
        String cleanEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(cleanEmail)) {
            throw new InvalidDataException("Email '" + cleanEmail + "' đã được sử dụng!");
        }

        // Phone is optional: set null if empty to prevent PostgreSQL unique constraint violations on empty string
        String cleanPhone = (request.getPhone() != null && !request.getPhone().trim().isEmpty())
                ? request.getPhone().trim()
                : null;

        // Auto-generate unique username if not provided
        String username = request.getUsername();
        if (username == null || username.trim().isEmpty()) {
            username = cleanEmail.split("@")[0] + "_" + (System.currentTimeMillis() % 10000);
        }

        // Auto-generate avatar if not provided
        String avatarUrl = request.getAvatarUrl();
        if (avatarUrl == null || avatarUrl.trim().isEmpty()) {
            String encodedName = URLEncoder.encode(request.getDisplayName().trim(), StandardCharsets.UTF_8);
            avatarUrl = "https://ui-avatars.com/api/?name=" + encodedName + "&background=0D8ABC&color=fff";
        }

        // Admin Creation Protection: Tuyệt đối không cho phép tạo tài khoản Admin qua giao diện/API
        if (request.getRole() == UserRole.ADMIN) {
            log.warn("Blocked attempt to create Admin user via Admin API: email={}", cleanEmail);
            throw new InvalidDataException("Tài khoản Quản trị viên (Admin) chỉ được phép khởi tạo bởi Ban Kỹ thuật / Developer qua quy trình bảo mật hạ tầng!");
        }

        // Role & Plan defaults
        UserRole userRole = request.getRole() != null ? request.getRole() : UserRole.STUDENT;
        SubscriptionPlan userPlan = request.getPlan() != null ? request.getPlan() : SubscriptionPlan.FREE;

        // Calculate plan expiration
        OffsetDateTime planExpiresAt = null;
        if (userPlan == SubscriptionPlan.PREMIUM_MONTHLY) {
            planExpiresAt = OffsetDateTime.now().plusDays(30);
        } else if (userPlan == SubscriptionPlan.PREMIUM_YEARLY) {
            planExpiresAt = OffsetDateTime.now().plusYears(1);
        }

        // CEFR Level default
        String cefrLevel = (request.getCefrLevel() != null && !request.getCefrLevel().trim().isEmpty())
                ? request.getCefrLevel().trim()
                : "A2";

        // Target Goal default
        String targetGoal = (request.getTargetGoal() != null && !request.getTargetGoal().trim().isEmpty())
                ? request.getTargetGoal().trim()
                : "Giao tiếp hàng ngày & Nâng cao kỹ năng";

        // Bio default
        String bio = (request.getBio() != null && !request.getBio().trim().isEmpty())
                ? request.getBio().trim()
                : "Thành viên cộng đồng SmartEnglish AI";

        User user = User.builder()
                .email(cleanEmail)
                .displayName(request.getDisplayName().trim())
                .phone(cleanPhone)
                .username(username)
                .avatarUrl(avatarUrl)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(userRole)
                .plan(userPlan)
                .planExpiresAt(planExpiresAt)
                .cefrLevel(cefrLevel)
                .targetGoal(targetGoal)
                .uiLanguage("vi")
                .timezone("Asia/Ho_Chi_Minh")
                .ttsVoice("en-US")
                .ttsSpeed(BigDecimal.valueOf(1.0))
                .isActive(true)
                .isEmailVerified(true)
                .lastLoginAt(null)
                .bio(bio)
                .countryCode("VN")
                .referralCode("REF" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase())
                .referredBy(null)
                .dailyGoalXp((short) 50)
                .onboardingCompleted(true)
                .failedLoginAttempts((short) 0)
                .build();

        User saved = userRepository.save(user);
        log.info("Admin created new user ID: {}, email: {}, role: {}, plan: {}", saved.getId(), saved.getEmail(), saved.getRole(), saved.getPlan());
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "users_page", allEntries = true),
            @CacheEvict(value = "users_detail", key = "#id"),
            @CacheEvict(value = "user_profile", key = "#id")
    })
    public UserResponseDTO updateUser(Long id, UserUpdateRequestDTO request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng với ID: " + id));

        // Trim string fields before mapping
        if (request.getDisplayName() != null) request.setDisplayName(request.getDisplayName().trim());
        if (request.getPhone() != null) request.setPhone(request.getPhone().trim());
        if (request.getAvatarUrl() != null) request.setAvatarUrl(request.getAvatarUrl().trim());
        if (request.getBio() != null) request.setBio(request.getBio().trim());
        if (request.getCefrLevel() != null) request.setCefrLevel(request.getCefrLevel().trim());
        if (request.getTargetGoal() != null) request.setTargetGoal(request.getTargetGoal().trim());

        // Admin Protection: Không cho phép vô hiệu hóa tài khoản Quản trị viên
        if (user.getRole() == UserRole.ADMIN && Boolean.FALSE.equals(request.getIsActive())) {
            throw new InvalidDataException("Không thể vô hiệu hóa tài khoản Quản trị viên hệ thống (Admin Protection)!");
        }

        // Admin Elevation Protection: Không cho phép tự ý nâng cấp người dùng lên Quản trị viên qua giao diện
        if (user.getRole() != UserRole.ADMIN && request.getRole() == UserRole.ADMIN) {
            log.warn("Blocked attempt to elevate user ID {} to ADMIN via Admin API", id);
            throw new InvalidDataException("Không thể tự ý nâng cấp vai trò Quản trị viên qua giao diện. Vui lòng liên hệ Ban Kỹ thuật!");
        }

        // Map non-null fields from request into existing user entity via ModelMapper
        modelMapper.map(request, user);

        User updated = userRepository.save(user);
        log.info("Admin updated user ID: {}", updated.getId());
        return mapToDTO(updated);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "users_page", allEntries = true),
            @CacheEvict(value = "users_detail", key = "#id")
    })
    public UserResponseDTO toggleLockUser(Long id, boolean lock) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng với ID: " + id));

        // Admin Protection: Tuyệt đối không cho phép khóa tài khoản Quản trị viên
        if (lock && user.getRole() == UserRole.ADMIN) {
            log.warn("Blocked attempt to lock Admin account ID: {}", id);
            throw new InvalidDataException("Không thể khóa tài khoản có vai trò Quản trị viên (Admin Protection)!");
        }

        user.setIsActive(!lock);
        User updated = userRepository.save(user);
        log.info("Admin {} user ID: {}", lock ? "locked" : "unlocked", id);
        return mapToDTO(updated);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "users_page", allEntries = true),
            @CacheEvict(value = "users_detail", key = "#id")
    })
    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng với ID: " + id));

        // Admin Protection: Tuyệt đối không cho phép xóa tài khoản Quản trị viên
        if (user.getRole() == UserRole.ADMIN) {
            log.warn("Blocked attempt to delete Admin account ID: {}", id);
            throw new InvalidDataException("Không thể xóa tài khoản có vai trò Quản trị viên (Admin Protection)!");
        }

        userRepository.delete(user);
        log.info("Admin deleted user ID: {}", id);
    }

    private String resolveSortProperty(String sortBy) {
        if (sortBy == null || sortBy.trim().isEmpty()) {
            return "createdAt";
        }
        return switch (sortBy.trim()) {
            case "displayName" -> "displayName";
            case "lastLoginAt" -> "lastLoginAt";
            case "createdAt" -> "createdAt";
            case "email" -> "email";
            case "role" -> "role";
            default -> "createdAt";
        };
    }

    private UserResponseDTO mapToDTO(User user) {
        if (user == null) return null;
        return modelMapper.map(user, UserResponseDTO.class);
    }
}
