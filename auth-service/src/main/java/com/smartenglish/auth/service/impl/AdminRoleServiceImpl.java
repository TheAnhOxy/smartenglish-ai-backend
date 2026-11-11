package com.smartenglish.auth.service.impl;

import com.smartenglish.auth.dto.request.RoleCreateRequestDTO;
import com.smartenglish.auth.dto.request.RoleUpdateRequestDTO;
import com.smartenglish.auth.dto.response.RoleResponseDTO;
import com.smartenglish.auth.entity.SystemRole;
import com.smartenglish.auth.enums.UserRole;
import com.smartenglish.auth.exception.InvalidDataException;
import com.smartenglish.auth.exception.ResourceNotFoundException;
import com.smartenglish.auth.repository.SystemRoleRepository;
import com.smartenglish.auth.repository.UserRepository;
import com.smartenglish.auth.service.AdminAuditLogService;
import com.smartenglish.auth.service.AdminRoleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminRoleServiceImpl implements AdminRoleService {

    private final SystemRoleRepository roleRepository;
    private final UserRepository userRepository;
    private final AdminAuditLogService auditLogService;
    private final ModelMapper modelMapper;

    public static final String CACHE_SYSTEM_ROLES = "system_roles";
    public static final String CACHE_SYSTEM_ROLE_DETAIL = "system_role_detail";

    // Danh sách 20 quyền chuẩn của hệ thống (bao gồm cả Mobile Học viên/Khách & Web Giáo viên/Admin)
    public static final List<String> ALL_PERMISSION_KEYS = List.of(
            // 1. Nhóm Học tập & Trải nghiệm trên Mobile (Học viên & Khách vãng lai)
            "learn_flashcard", "learn_courses", "take_quiz_exam", "use_ai_scan", "join_class_submit", "use_community",
            // 2. Nhóm Lớp học & Học viên (Giáo viên & Admin)
            "view_students", "edit_students", "delete_students", "create_classes", "assign_homework",
            // 3. Nhóm Học liệu, Đề thi & Trợ lý AI
            "access_ai_tools", "create_lessons", "approve_public_content", "publish_exams",
            // 4. Nhóm Doanh thu & Gói dịch vụ
            "view_revenue", "manage_pricing",
            // 5. Nhóm Hệ thống & Kiểm duyệt
            "view_audit_logs", "manage_reports", "manage_settings"
    );

    @Override
    @Transactional
    @Cacheable(value = CACHE_SYSTEM_ROLES, key = "'all'")
    public List<RoleResponseDTO> getAllRoles() {
        List<SystemRole> list = roleRepository.findAllByOrderByIsSystemDescCreatedAtAsc();
        if (list.isEmpty()) {
            initDefaultRolesIfEmpty();
            list = roleRepository.findAllByOrderByIsSystemDescCreatedAtAsc();
        } else {
            // Tự động bổ sung các khóa quyền mới (như quyền Mobile) nếu DB cũ chưa có
            boolean anyUpdated = false;
            for (SystemRole role : list) {
                Map<String, Boolean> defaults = getDefaultPermissionsForRole(role.getId(), role.getCode());
                Map<String, Boolean> current = role.getPermissions() != null
                        ? new HashMap<>(role.getPermissions())
                        : new HashMap<>();
                boolean roleChanged = false;
                for (Map.Entry<String, Boolean> entry : defaults.entrySet()) {
                    if (!current.containsKey(entry.getKey())) {
                        current.put(entry.getKey(), entry.getValue());
                        roleChanged = true;
                    }
                }
                if (roleChanged) {
                    role.setPermissions(current);
                    roleRepository.save(role);
                    anyUpdated = true;
                }
            }
            if (anyUpdated) {
                list = roleRepository.findAllByOrderByIsSystemDescCreatedAtAsc();
            }
        }
        return new java.util.ArrayList<>(list.stream().map(this::toResponseDTO).toList());
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_SYSTEM_ROLE_DETAIL, key = "#id")
    public RoleResponseDTO getRoleById(String id) {
        SystemRole role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vai trò với mã: " + id));
        return toResponseDTO(role);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_SYSTEM_ROLES, allEntries = true),
            @CacheEvict(value = CACHE_SYSTEM_ROLE_DETAIL, allEntries = true)
    })
    public RoleResponseDTO createRole(RoleCreateRequestDTO request, Long actorId) {
        String name = request.getName().trim();
        String code = request.getCode() != null && !request.getCode().isBlank()
                ? request.getCode().trim().toUpperCase().replace(" ", "_")
                : name.toUpperCase().replace(" ", "_");

        if (roleRepository.existsByCodeIgnoreCase(code)) {
            throw new InvalidDataException("Mã vai trò '" + code + "' đã tồn tại trong hệ thống");
        }

        String id = "role_" + System.currentTimeMillis();

        Map<String, Boolean> perms = new HashMap<>();
        // Mặc định tắt hết
        for (String key : ALL_PERMISSION_KEYS) {
            perms.put(key, false);
        }

        // Nếu có cloneFromRole, sao chép quyền từ vai trò đó
        if (request.getCloneFromRole() != null && !request.getCloneFromRole().isBlank()) {
            roleRepository.findById(request.getCloneFromRole()).ifPresent(base -> {
                if (base.getPermissions() != null) {
                    perms.putAll(base.getPermissions());
                }
            });
        }

        // Ghi đè quyền cụ thể nếu request có gửi
        if (request.getPermissions() != null) {
            perms.putAll(request.getPermissions());
        }

        SystemRole role = SystemRole.builder()
                .id(id)
                .name(name)
                .code(code)
                .description(request.getDescription() != null && !request.getDescription().isBlank()
                        ? request.getDescription().trim()
                        : "Vai trò tùy chỉnh mới")
                .status("active")
                .isSystem(false)
                .dataScope(request.getDataScope() != null && !request.getDataScope().isBlank()
                        ? request.getDataScope().trim().toUpperCase()
                        : "PUBLIC")
                .permissions(perms)
                .build();

        SystemRole saved = roleRepository.save(role);

        // Ghi nhận Audit Log
        auditLogService.recordLog(
                actorId != null ? actorId : 1L,
                "Create System Role: " + saved.getName(),
                "auth-service",
                "system_role",
                null,
                null,
                Map.of("id", saved.getId(), "name", saved.getName(), "code", saved.getCode()),
                "Tạo vai trò tùy chỉnh mới",
                "127.0.0.1"
        );

        return toResponseDTO(saved);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_SYSTEM_ROLES, allEntries = true),
            @CacheEvict(value = CACHE_SYSTEM_ROLE_DETAIL, allEntries = true)
    })
    public RoleResponseDTO updateRole(String id, RoleUpdateRequestDTO request, Long actorId) {
        SystemRole role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vai trò với mã: " + id));

        Map<String, Object> beforeData = Map.of(
                "name", role.getName(),
                "permissions", role.getPermissions() != null ? new HashMap<>(role.getPermissions()) : Map.of()
        );

        if (request.getName() != null && !request.getName().isBlank()) {
            role.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            role.setDescription(request.getDescription().trim());
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            role.setStatus(request.getStatus().trim());
        }
        if (request.getDataScope() != null && !request.getDataScope().isBlank()) {
            role.setDataScope(request.getDataScope().trim().toUpperCase());
        }
        if (request.getPermissions() != null) {
            Map<String, Boolean> currentPerms = role.getPermissions() != null
                    ? new HashMap<>(role.getPermissions())
                    : new HashMap<>();
            currentPerms.putAll(request.getPermissions());
            role.setPermissions(currentPerms);
        }

        SystemRole updated = roleRepository.save(role);

        // Ghi nhận Audit Log
        auditLogService.recordLog(
                actorId != null ? actorId : 1L,
                "Update Role Permissions: " + updated.getName(),
                "auth-service",
                "system_role",
                null,
                beforeData,
                Map.of("name", updated.getName(), "permissions", updated.getPermissions()),
                "Cập nhật cấu hình phân quyền cho vai trò " + updated.getName(),
                "127.0.0.1"
        );

        return toResponseDTO(updated);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_SYSTEM_ROLES, allEntries = true),
            @CacheEvict(value = CACHE_SYSTEM_ROLE_DETAIL, allEntries = true)
    })
    public void deleteRole(String id, Long actorId) {
        SystemRole role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vai trò với mã: " + id));

        if (Boolean.TRUE.equals(role.getIsSystem())) {
            throw new InvalidDataException("Không thể xoá vai trò mặc định của hệ thống (" + role.getName() + ")");
        }

        roleRepository.delete(role);

        // Ghi nhận Audit Log
        auditLogService.recordLog(
                actorId != null ? actorId : 1L,
                "Delete System Role: " + role.getName(),
                "auth-service",
                "system_role",
                null,
                Map.of("id", role.getId(), "name", role.getName(), "code", role.getCode()),
                null,
                "Xoá vai trò tùy chỉnh",
                "127.0.0.1"
        );
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_SYSTEM_ROLES, allEntries = true),
            @CacheEvict(value = CACHE_SYSTEM_ROLE_DETAIL, allEntries = true)
    })
    public RoleResponseDTO resetRoleDefaults(String id, Long actorId) {
        SystemRole role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vai trò với mã: " + id));

        Map<String, Boolean> defaultPerms = getDefaultPermissionsForRole(role.getId(), role.getCode());
        role.setPermissions(defaultPerms);

        SystemRole updated = roleRepository.save(role);

        auditLogService.recordLog(
                actorId != null ? actorId : 1L,
                "Reset Role Default Permissions: " + updated.getName(),
                "auth-service",
                "system_role",
                null,
                null,
                Map.of("name", updated.getName(), "permissions", defaultPerms),
                "Khôi phục quyền mặc định của hệ thống cho vai trò " + updated.getName(),
                "127.0.0.1"
        );

        return toResponseDTO(updated);
    }

    @Override
    public List<Map<String, Object>> getPermissionGroups() {
        return List.of(
                Map.of(
                        "key", "mobile_learning",
                        "title", "Học tập & Trải nghiệm trên Mobile (Học viên & Khách)",
                        "icon", "Smartphone",
                        "items", List.of(
                                Map.of("key", "learn_flashcard", "label", "Học từ vựng & Thẻ ghi nhớ (Flashcard SRS)"),
                                Map.of("key", "learn_courses", "label", "Học bài giảng Khóa học (Ngữ pháp, Đọc, Nghe, Phát âm)"),
                                Map.of("key", "take_quiz_exam", "label", "Làm bài tập trắc nghiệm (Quiz) & Thi thử"),
                                Map.of("key", "use_ai_scan", "label", "Quét ảnh nhận diện từ vựng AI (AI Camera Scan)"),
                                Map.of("key", "join_class_submit", "label", "Tham gia lớp học, xem và nộp bài tập về nhà"),
                                Map.of("key", "use_community", "label", "Tham gia Cộng đồng, Bảng xếp hạng & Nhắn tin")
                        )
                ),
                Map.of(
                        "key", "classes",
                        "title", "Quản lý Lớp học & Học viên",
                        "icon", "GraduationCap",
                        "items", List.of(
                                Map.of("key", "view_students", "label", "Xem danh sách học viên trong lớp"),
                                Map.of("key", "edit_students", "label", "Thêm, duyệt và cập nhật học viên"),
                                Map.of("key", "delete_students", "label", "Xóa học viên khỏi lớp học"),
                                Map.of("key", "create_classes", "label", "Tạo và quản lý lớp học"),
                                Map.of("key", "assign_homework", "label", "Giao bài tập và chấm điểm")
                        )
                ),
                Map.of(
                        "key", "content_ai",
                        "title", "Học liệu, Khóa học & Trợ lý AI",
                        "icon", "BookOpen",
                        "items", List.of(
                                Map.of("key", "access_ai_tools", "label", "Sử dụng Trợ lý AI (Luyện nói Mascot, Chấm điểm & Tạo nội dung AI)"),
                                Map.of("key", "create_lessons", "label", "Quản lý khóa học và bài giảng (Từ vựng, Ngữ pháp, Đọc, Nghe, Phát âm)"),
                                Map.of("key", "publish_exams", "label", "Quản lý ngân hàng đề thi và bài kiểm tra"),
                                Map.of("key", "approve_public_content", "label", "Phê duyệt học liệu và nội dung công khai")
                        )
                ),
                Map.of(
                        "key", "business",
                        "title", "Doanh thu & Gói dịch vụ",
                        "icon", "CreditCard",
                        "items", List.of(
                                Map.of("key", "view_revenue", "label", "Xem báo cáo doanh thu và hóa đơn giao dịch"),
                                Map.of("key", "manage_pricing", "label", "Quản lý gói cước và mã giảm giá")
                        )
                ),
                Map.of(
                        "key", "system",
                        "title", "Hệ thống & Kiểm duyệt",
                        "icon", "Shield",
                        "items", List.of(
                                Map.of("key", "manage_reports", "label", "Kiểm duyệt cộng đồng và xử lý báo cáo vi phạm"),
                                Map.of("key", "manage_settings", "label", "Cấu hình cài đặt hệ thống và phân quyền"),
                                Map.of("key", "view_audit_logs", "label", "Xem nhật ký hoạt động hệ thống")
                        )
                )
        );
    }

    private RoleResponseDTO toResponseDTO(SystemRole role) {
        if (role == null) return null;
        Long userCount = calculateUserCount(role);

        // Ánh xạ các trường entity sang DTO qua ModelMapper
        RoleResponseDTO dto = modelMapper.map(role, RoleResponseDTO.class);

        // Đảm bảo permissions không bị null và có đủ các key chuẩn
        Map<String, Boolean> perms = new HashMap<>();
        for (String k : ALL_PERMISSION_KEYS) {
            perms.put(k, false);
        }
        if (role.getPermissions() != null) {
            perms.putAll(role.getPermissions());
        }

        dto.setUserCount(userCount);
        dto.setPermissions(perms);
        dto.setDataScope(role.getDataScope() != null ? role.getDataScope() : "PUBLIC");
        if (dto.getStatus() == null) {
            dto.setStatus("active");
        }
        return dto;
    }

    private Long calculateUserCount(SystemRole role) {
        if (role.getCode() != null) {
            String codeUpper = role.getCode().toUpperCase();
            if ("TEACHER".equals(codeUpper)) {
                return userRepository.countByRole(UserRole.TEACHER);
            } else if ("STUDENT".equals(codeUpper)) {
                return userRepository.countByRole(UserRole.STUDENT);
            } else if ("ADMIN".equals(codeUpper)) {
                return userRepository.countByRole(UserRole.ADMIN);
            } else if ("GUEST".equals(codeUpper)) {
                return 0L;
            }
        }
        return 0L;
    }

    private Map<String, Boolean> getDefaultPermissionsForRole(String id, String code) {
        Map<String, Boolean> map = new HashMap<>();
        for (String key : ALL_PERMISSION_KEYS) {
            map.put(key, false);
        }

        String target = (code != null ? code : id).toUpperCase();
        if ("ADMIN".equals(target)) {
            for (String key : ALL_PERMISSION_KEYS) {
                map.put(key, true);
            }
        } else if ("TEACHER".equals(target)) {
            // Quyền trên Mobile / Học liệu chung
            map.put("learn_flashcard", true);
            map.put("learn_courses", true);
            map.put("take_quiz_exam", true);
            map.put("use_ai_scan", true);
            map.put("join_class_submit", true);
            map.put("use_community", true);
            // Quyền giảng dạy & quản lý lớp học trên Web + Companion App
            map.put("view_students", true);
            map.put("edit_students", true);
            map.put("delete_students", true);
            map.put("create_classes", true);
            map.put("assign_homework", true);
            map.put("access_ai_tools", true);
            map.put("create_lessons", true);
            map.put("publish_exams", true);
            map.put("view_revenue", true);
            map.put("view_audit_logs", true);
        } else if ("STUDENT".equals(target)) {
            // Đầy đủ 7 quyền học tập & tương tác trên Mobile cho Học viên
            map.put("learn_flashcard", true);
            map.put("learn_courses", true);
            map.put("take_quiz_exam", true);
            map.put("use_ai_scan", true);
            map.put("join_class_submit", true);
            map.put("use_community", true);
            map.put("access_ai_tools", true);
        } else if ("GUEST".equals(target)) {
            // 4 quyền trải nghiệm học thử cho Khách vãng lai trên Mobile
            map.put("learn_flashcard", true);
            map.put("learn_courses", true);
            map.put("take_quiz_exam", true);
            map.put("access_ai_tools", true);
        }
        return map;
    }

    private void initDefaultRolesIfEmpty() {
        if (roleRepository.count() == 0) {
            SystemRole teacher = SystemRole.builder()
                    .id("teacher")
                    .name("Giáo viên")
                    .code("TEACHER")
                    .description("Quyền quản lý lớp học, học viên, tạo đề thi và chấm điểm bài tập tự động bằng AI.")
                    .status("active")
                    .isSystem(true)
                    .dataScope("SELF")
                    .permissions(getDefaultPermissionsForRole("teacher", "TEACHER"))
                    .build();

            SystemRole student = SystemRole.builder()
                    .id("student")
                    .name("Học viên")
                    .code("STUDENT")
                    .description("Người học tham gia làm bài tập, thi thử, nộp bài ghi âm và luyện tập kỹ năng với AI.")
                    .status("active")
                    .isSystem(true)
                    .dataScope("SELF")
                    .permissions(getDefaultPermissionsForRole("student", "STUDENT"))
                    .build();

            SystemRole admin = SystemRole.builder()
                    .id("admin")
                    .name("Quản trị viên")
                    .code("ADMIN")
                    .description("Toàn quyền truy cập hệ thống, quản lý người dùng, cài đặt và cấu hình tài chính.")
                    .status("active")
                    .isSystem(true)
                    .dataScope("ALL")
                    .permissions(getDefaultPermissionsForRole("admin", "ADMIN"))
                    .build();

            SystemRole guest = SystemRole.builder()
                    .id("guest")
                    .name("Khách vãng lai")
                    .code("GUEST")
                    .description("Người dùng chưa đăng nhập hoặc dùng thử, tra cứu từ vựng, xem khóa học công khai và thi thử mẫu.")
                    .status("active")
                    .isSystem(true)
                    .dataScope("PUBLIC")
                    .permissions(getDefaultPermissionsForRole("guest", "GUEST"))
                    .build();

            roleRepository.saveAll(List.of(teacher, student, admin, guest));
        }
    }
}
