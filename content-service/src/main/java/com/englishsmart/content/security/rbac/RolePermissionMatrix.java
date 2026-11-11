package com.englishsmart.content.security.rbac;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;

/**
 * Ma trận phân quyền hệ thống chuẩn (RBAC Security Matrix).
 * Quản lý mối quan hệ: Role -> Permission -> Data Scope.
 */
public class RolePermissionMatrix {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PermissionRule {
        private String resource;
        private String action;
        private String permission;
        private String description;
        private boolean guestAllowed;
        private boolean studentAllowed;
        private boolean teacherAllowed;
        private boolean adminAllowed;
        private DataScope defaultScope;
    }

    private static final List<PermissionRule> MATRIX = new ArrayList<>();
    private static final Map<UserRole, Set<String>> ROLE_PERMISSIONS = new EnumMap<>(UserRole.class);
    private static final Map<UserRole, Map<String, DataScope>> ROLE_SCOPES = new EnumMap<>(UserRole.class);

    static {
        // Khởi tạo tập phân quyền
        for (UserRole role : UserRole.values()) {
            ROLE_PERMISSIONS.put(role, new HashSet<>());
            ROLE_SCOPES.put(role, new HashMap<>());
        }

        // 1. Phân hệ AUTH & PROFILE
        registerRule("AUTH", "READ", "profile:read", "Xem thông tin hồ sơ cá nhân", false, true, true, true, DataScope.SELF);
        registerRule("AUTH", "UPDATE", "profile:update", "Cập nhật thông tin cá nhân & mật khẩu", false, true, true, true, DataScope.SELF);

        // 2. Phân hệ KHO TỪ VỰNG (VOCABULARY)
        registerRule("VOCABULARY", "READ", "vocab:read_public", "Tra cứu từ điển và xem danh sách từ vựng công khai", true, true, true, true, DataScope.PUBLIC);
        registerRule("VOCABULARY", "READ", "vocab:read", "Xem kho từ vựng hệ thống", true, true, true, true, DataScope.PUBLIC);
        registerRule("VOCABULARY", "MANAGE", "vocab:manage", "Quản trị kho từ vựng (thêm, sửa, xóa, import file)", false, false, true, true, DataScope.ALL);

        // 3. Phân hệ KHÓA HỌC & BÀI HỌC (COURSES & LESSONS)
        registerRule("COURSE", "READ", "course:read_public", "Xem danh sách và giới thiệu khóa học công khai", true, true, true, true, DataScope.PUBLIC);
        registerRule("COURSE", "LEARN", "course:learn", "Học nội dung bài học, làm bài tập", false, true, true, true, DataScope.CLASS);
        registerRule("COURSE", "CREATE", "course:create", "Tạo bài học, soạn thảo giáo trình", false, false, true, true, DataScope.SELF);
        registerRule("COURSE", "PUBLISH", "course:publish", "Phê duyệt và xuất bản khóa học toàn sàn", false, false, false, true, DataScope.ALL);

        // 4. Phân hệ LỚP HỌC (CLASSES)
        registerRule("CLASS", "VIEW", "class:view", "Xem thông tin lớp học (học viên xem lớp học, giáo viên xem lớp dạy)", false, true, true, true, DataScope.CLASS);
        registerRule("CLASS", "CREATE", "class:create", "Tạo và cấu hình lớp học mới", false, false, true, true, DataScope.SELF);
        registerRule("CLASS", "MANAGE", "class:manage", "Quản lý học viên, phê duyệt vào lớp", false, false, true, true, DataScope.SELF);
        registerRule("CLASS", "ASSIGN", "class:assign_hw", "Giao bài tập và đề thi vào lớp", false, false, true, true, DataScope.SELF);

        // 5. Phân hệ HỌC VIÊN (STUDENT DATA)
        registerRule("STUDENT", "READ", "student:read", "Xem danh sách học viên (GV xem lớp mình, Admin xem tất cả)", false, false, true, true, DataScope.SELF);
        registerRule("STUDENT", "GRADE", "student:grade", "Chấm điểm, nhận xét bài nộp của học viên", false, false, true, true, DataScope.SELF);
        registerRule("STUDENT", "DELETE", "student:delete", "Xóa tài khoản hoặc đình chỉ học viên", false, false, false, true, DataScope.ALL);

        // 6. Phân hệ ĐỀ THI & QUIZ (EXAMS)
        registerRule("EXAM", "TAKE", "exam:take", "Tham gia thi thử, nộp bài trắc nghiệm", true, true, true, true, DataScope.SELF);
        registerRule("EXAM", "CREATE", "exam:create", "Tạo bộ đề thi, ngân hàng câu hỏi", false, false, true, true, DataScope.SELF);
        registerRule("EXAM", "PUBLISH", "exam:publish", "Mở khóa đề thi chính thức", false, false, true, true, DataScope.SELF);

        // 7. Phân hệ AI PRACTICE & SPEAKING
        registerRule("AI_PRACTICE", "SPEAK", "ai:basic_speak", "Luyện phát âm & khẩu hình AI cơ bản", true, true, true, true, DataScope.PUBLIC);
        registerRule("AI_PRACTICE", "ROLEPLAY", "ai:roleplay", "Hội thoại Roleplay với trợ lý AI", false, true, true, true, DataScope.SELF);
        registerRule("AI_PRACTICE", "CONFIG", "ai:config", "Cấu hình AI prompt, model, API keys", false, false, false, true, DataScope.ALL);

        // 8. Phân hệ DOANH THU & GÓI CƯỚC (BILLING & REVENUE)
        registerRule("BILLING", "READ", "revenue:read", "Xem báo cáo doanh thu & đối soát giao dịch", false, false, false, true, DataScope.ALL);
        registerRule("BILLING", "MANAGE", "pricing:manage", "Cấu hình gói dịch vụ & mã giảm giá", false, false, false, true, DataScope.ALL);

        // 9. Phân hệ QUẢN TRỊ HỆ THỐNG & AUDIT LOGS
        registerRule("SYSTEM", "AUDIT", "audit:read", "Xem nhật ký hoạt động hệ thống", false, false, true, true, DataScope.SELF);
        registerRule("SYSTEM", "SETTINGS", "settings:manage", "Cấu hình tham số toàn hệ thống", false, false, false, true, DataScope.ALL);
    }

    private static void registerRule(
            String resource,
            String action,
            String permission,
            String description,
            boolean guestAllowed,
            boolean studentAllowed,
            boolean teacherAllowed,
            boolean adminAllowed,
            DataScope defaultScope
    ) {
        PermissionRule rule = PermissionRule.builder()
                .resource(resource)
                .action(action)
                .permission(permission)
                .description(description)
                .guestAllowed(guestAllowed)
                .studentAllowed(studentAllowed)
                .teacherAllowed(teacherAllowed)
                .adminAllowed(adminAllowed)
                .defaultScope(defaultScope)
                .build();
        MATRIX.add(rule);

        if (guestAllowed) {
            ROLE_PERMISSIONS.get(UserRole.GUEST).add(permission);
            ROLE_SCOPES.get(UserRole.GUEST).put(permission, DataScope.PUBLIC);
        }
        if (studentAllowed) {
            ROLE_PERMISSIONS.get(UserRole.STUDENT).add(permission);
            ROLE_SCOPES.get(UserRole.STUDENT).put(permission, defaultScope == DataScope.ALL ? DataScope.CLASS : defaultScope);
        }
        if (teacherAllowed) {
            ROLE_PERMISSIONS.get(UserRole.TEACHER).add(permission);
            ROLE_SCOPES.get(UserRole.TEACHER).put(permission, defaultScope == DataScope.ALL ? DataScope.SELF : defaultScope);
        }
        if (adminAllowed) {
            ROLE_PERMISSIONS.get(UserRole.ADMIN).add(permission);
            ROLE_SCOPES.get(UserRole.ADMIN).put(permission, DataScope.ALL);
        }
    }

    public static boolean hasPermission(UserRole role, String permission) {
        if (role == null) {
            role = UserRole.GUEST;
        }
        if (role == UserRole.ADMIN) {
            return true; // Admin có toàn quyền
        }
        Set<String> perms = ROLE_PERMISSIONS.get(role);
        return perms != null && perms.contains(permission);
    }

    public static DataScope getDataScope(UserRole role, String permission) {
        if (role == null) return DataScope.PUBLIC;
        if (role == UserRole.ADMIN) return DataScope.ALL;
        Map<String, DataScope> scopeMap = ROLE_SCOPES.get(role);
        if (scopeMap != null && scopeMap.containsKey(permission)) {
            return scopeMap.get(permission);
        }
        return DataScope.SELF;
    }

    public static List<PermissionRule> getMatrix() {
        return Collections.unmodifiableList(MATRIX);
    }
}

