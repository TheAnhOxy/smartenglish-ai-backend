package com.englishsmart.content.review;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Chủ sở hữu học liệu: giáo viên chỉ được thao tác trên học liệu do chính mình tạo.
 * Quyền sở hữu được ghi khi yêu cầu tạo của giáo viên được duyệt.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ContentOwnershipService {

    private final JdbcTemplate jdbc;
    private final org.springframework.beans.factory.ObjectProvider<org.springframework.cache.CacheManager> cacheManager;

    /** Bảng có cột created_by (số): ghi luôn người tạo để giao diện nhận ra học liệu của giáo viên. */
    private static final Map<String, String> CREATED_BY_TABLES = Map.of(
            "COURSE", "content.courses",
            "GRAMMAR_LESSON", "content.grammar_lessons",
            "READING_PASSAGE", "content.reading_passages",
            "PRONUNCIATION_LESSON", "content.pronunciation_lessons",
            "EXAM", "content.exams");

    public void record(String resourceType, String resourceId, Long ownerId) {
        if (resourceType == null || resourceId == null || ownerId == null) return;
        jdbc.update("""
                INSERT INTO content.content_owners(resource_type, resource_id, owner_id) VALUES (?, ?, ?)
                ON CONFLICT (resource_type, resource_id) DO UPDATE SET owner_id = EXCLUDED.owner_id
                """, resourceType, resourceId, ownerId);
        String table = CREATED_BY_TABLES.get(resourceType);
        if (table != null) {
            try {
                jdbc.update("UPDATE " + table + " SET created_by = ? WHERE id = ?", ownerId, Long.parseLong(resourceId));
                if ("COURSE".equals(resourceType)) evictCourseCaches();
            } catch (NumberFormatException e) {
                log.warn("Bỏ qua ghi người tạo cho {} #{}: id không phải số", resourceType, resourceId);
            }
        }
    }

    private void evictCourseCaches() {
        org.springframework.cache.CacheManager manager = cacheManager.getIfAvailable();
        if (manager == null) return;
        for (String name : List.of("courses_curriculum", "courses_list", "courses_detail")) {
            org.springframework.cache.Cache cache = manager.getCache(name);
            if (cache != null) cache.clear();
        }
    }

    public boolean isOwner(String resourceType, String resourceId, Long teacherId, String teacherEmail) {
        if (resourceId == null || teacherId == null) return false;
        if (owned(resourceType, resourceId, teacherId)) return true;
        try {
            String table = CREATED_BY_TABLES.get(resourceType);
            if (table != null) {
                List<Long> creator = jdbc.queryForList("SELECT created_by FROM " + table + " WHERE id = ?", Long.class, Long.parseLong(resourceId));
                if (!creator.isEmpty() && teacherId.equals(creator.get(0))) return true;
            }
            if ("LESSON".equals(resourceType)) {
                // Bài học thuộc khoá học của giáo viên thì giáo viên đó được sửa
                List<Long> course = jdbc.queryForList("SELECT course_id FROM content.lessons WHERE id = ?", Long.class, Long.parseLong(resourceId));
                return !course.isEmpty() && owned("COURSE", String.valueOf(course.get(0)), teacherId);
            }
            if ("AI_CONTENT".equals(resourceType)) {
                List<String> author = jdbc.queryForList("SELECT created_by FROM content.ai_contents WHERE id = ?", String.class, resourceId);
                return !author.isEmpty() && author.get(0) != null
                        && (author.get(0).equals(String.valueOf(teacherId)) || author.get(0).equalsIgnoreCase(teacherEmail));
            }
        } catch (NumberFormatException ignored) {
            return false;
        }
        return false;
    }

    /** Loại học liệu → danh sách id giáo viên sở hữu (để giao diện lọc "Của tôi" và ẩn nút sửa/xoá). */
    public Map<String, List<String>> ownedBy(Long teacherId) {
        Map<String, Set<String>> result = new LinkedHashMap<>();
        jdbc.query("SELECT resource_type, resource_id FROM content.content_owners WHERE owner_id = ?",
                rs -> {
                    result.computeIfAbsent(rs.getString(1), k -> new LinkedHashSet<>()).add(rs.getString(2));
                }, teacherId);
        // Học liệu có sẵn cột created_by (dữ liệu mẫu của giáo viên, bản ghi trước khi có bảng chủ sở hữu)
        CREATED_BY_TABLES.forEach((type, table) -> jdbc.query("SELECT id FROM " + table + " WHERE created_by = ?",
                rs -> {
                    result.computeIfAbsent(type, k -> new LinkedHashSet<>()).add(rs.getString(1));
                }, teacherId));
        Map<String, List<String>> out = new LinkedHashMap<>();
        result.forEach((k, v) -> out.put(k, new ArrayList<>(v)));
        return out;
    }

    /** Lấy id học liệu vừa tạo từ phản hồi {data: {id}} hoặc {data: id}. */
    public static String createdId(JsonNode body) {
        if (body == null) return null;
        JsonNode data = body.has("data") ? body.get("data") : body;
        if (data == null || data.isNull()) return null;
        if (data.isValueNode()) return data.asText();
        JsonNode id = data.get("id");
        return id == null || id.isNull() ? null : id.asText();
    }

    private boolean owned(String resourceType, String resourceId, Long teacherId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM content.content_owners WHERE resource_type = ? AND resource_id = ? AND owner_id = ?",
                Integer.class, resourceType, resourceId, teacherId);
        return n != null && n > 0;
    }
}
