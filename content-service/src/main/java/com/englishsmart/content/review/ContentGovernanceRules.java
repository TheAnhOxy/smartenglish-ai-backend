package com.englishsmart.content.review;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Quy tắc kiểm duyệt học liệu của giáo viên: request nào phải vào hàng chờ duyệt,
 * request nào giáo viên không được gọi (duyệt nội dung là quyền của quản trị viên).
 */
public final class ContentGovernanceRules {

    private ContentGovernanceRules() {}

    public record Change(String resourceType, String resourceId, String action) {}

    /** Tiền tố đường dẫn → loại học liệu. */
    static final Map<String, String> RESOURCES = new LinkedHashMap<>();

    static {
        RESOURCES.put("/admin/courses", "COURSE");
        RESOURCES.put("/admin/lessons", "LESSON");
        RESOURCES.put("/admin/grammar-lessons", "GRAMMAR_LESSON");
        RESOURCES.put("/admin/reading-passages", "READING_PASSAGE");
        RESOURCES.put("/admin/readings", "READING_PASSAGE");
        RESOURCES.put("/admin/listening-lessons", "LISTENING_LESSON");
        RESOURCES.put("/admin/listenings", "LISTENING_LESSON");
        RESOURCES.put("/admin/pronunciation-lessons", "PRONUNCIATION_LESSON");
        RESOURCES.put("/admin/phrases", "PRONUNCIATION_LESSON");
        RESOURCES.put("/admin/words", "WORD");
        RESOURCES.put("/admin/topics", "TOPIC");
        RESOURCES.put("/admin/exams", "EXAM");
        RESOURCES.put("/admin/ai/contents", "AI_CONTENT");
    }

    /** Các POST chỉ đọc / xem trước, không thay đổi dữ liệu. */
    private static final Set<String> READ_ONLY_POSTS = Set.of(
            "/admin/exams/validate",
            "/admin/lessons/generate-ai",
            "/admin/words/check-duplicates",
            "/admin/words/extract-pdf",
            "/admin/words/topics/sync-counts"
    );

    /** Duyệt / từ chối / huỷ duyệt nội dung AI: chỉ quản trị viên. */
    private static final Pattern AI_REVIEW = Pattern.compile("^/admin/ai/contents/(bulk-approve|[^/]+/(approve|reject|revoke))$");

    private static final Pattern ID = Pattern.compile("^[A-Za-z0-9_-]{1,60}$");

    /** Bỏ tiền tố /api/v1 hoặc /api và dấu / cuối. */
    public static String normalize(String path) {
        if (path == null) return "";
        String p = path;
        if (p.startsWith("/api/v1/")) p = p.substring(7);
        else if (p.startsWith("/api/")) p = p.substring(4);
        while (p.length() > 1 && p.endsWith("/")) p = p.substring(0, p.length() - 1);
        return p;
    }

    public static boolean isTeacher(String role) {
        if (role == null) return false;
        String r = role.trim().toUpperCase();
        if (r.startsWith("ROLE_")) r = r.substring(5);
        return "TEACHER".equals(r);
    }

    public static boolean isAdmin(String role) {
        if (role == null) return false;
        String r = role.trim().toUpperCase();
        if (r.startsWith("ROLE_")) r = r.substring(5);
        return "ADMIN".equals(r) || "SUPER_ADMIN".equals(r);
    }

    public static boolean isReviewOnlyForAdmin(String method, String path) {
        return !"GET".equalsIgnoreCase(method) && AI_REVIEW.matcher(normalize(path)).matches();
    }

    /** Thay đổi học liệu cần duyệt, hoặc rỗng nếu request được đi thẳng. */
    public static Optional<Change> classify(String method, String rawPath) {
        String m = method == null ? "" : method.toUpperCase();
        if (!Set.of("POST", "PUT", "PATCH", "DELETE").contains(m)) return Optional.empty();
        String path = normalize(rawPath);
        if (READ_ONLY_POSTS.contains(path)) return Optional.empty();

        for (Map.Entry<String, String> e : RESOURCES.entrySet()) {
            String prefix = e.getKey();
            if (!path.equals(prefix) && !path.startsWith(prefix + "/")) continue;
            String type = e.getValue();
            String rest = path.substring(prefix.length());
            String[] parts = rest.isEmpty() ? new String[0] : rest.substring(1).split("/");

            // Nội dung AI có quy trình duyệt riêng (tạo/sửa đều về trạng thái chờ duyệt): chỉ chặn xoá
            if ("AI_CONTENT".equals(type)) {
                return "DELETE".equals(m) && parts.length == 1
                        ? Optional.of(new Change(type, parts[0], "DELETE"))
                        : Optional.empty();
            }

            String id = parts.length > 0 && ID.matcher(parts[0]).matches() && !isVerb(parts[0]) ? parts[0] : null;
            String sub = parts.length > 1 ? parts[parts.length - 1] : (id == null && parts.length == 1 ? parts[0] : null);
            String action = switch (m) {
                case "DELETE" -> "DELETE";
                case "POST" -> sub == null || "auto-import".equals(sub) ? "CREATE"
                        : sub.contains("import") ? "IMPORT"
                        : "duplicate".equals(sub) ? "CREATE"
                        : "UPDATE";
                default -> "publish".equals(sub) ? "PUBLISH" : "restore".equals(sub) ? "RESTORE" : "UPDATE";
            };
            return Optional.of(new Change(type, id, action));
        }
        return Optional.empty();
    }

    private static boolean isVerb(String segment) {
        return segment.contains("import") || segment.equals("bulk") || segment.equals("reorder") || segment.equals("tree");
    }
}
