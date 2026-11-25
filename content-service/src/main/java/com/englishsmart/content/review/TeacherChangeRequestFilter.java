package com.englishsmart.content.review;

import com.englishsmart.content.exception.InvalidDataException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Giáo viên thêm / sửa / xoá học liệu: không áp dụng ngay mà đưa vào hàng chờ để quản trị viên duyệt.
 * Duyệt / từ chối nội dung AI là quyền riêng của quản trị viên.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
@RequiredArgsConstructor
@Slf4j
public class TeacherChangeRequestFilter extends OncePerRequestFilter {

    private final ContentChangeService changeService;
    private final ObjectMapper objectMapper;
    private final ContentOwnershipService ownership;

    private static final java.util.regex.Pattern AI_ITEM = java.util.regex.Pattern.compile("^/admin/ai/contents/([^/]+)(/restore)?$");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String role = request.getHeader("X-Gateway-User-Role");
        if (!ContentGovernanceRules.isTeacher(role) || changeService.isReplay(request.getHeader(ContentChangeService.REPLAY_HEADER))) {
            chain.doFilter(request, response);
            return;
        }

        String method = request.getMethod();
        String path = request.getRequestURI();
        if (ContentGovernanceRules.isReviewOnlyForAdmin(method, path)) {
            write(response, 403, "Chỉ quản trị viên mới được duyệt hoặc từ chối nội dung AI.", null);
            return;
        }

        Optional<ContentGovernanceRules.Change> change = ContentGovernanceRules.classify(method, path);
        boolean mutating = !"GET".equalsIgnoreCase(method) && !"HEAD".equalsIgnoreCase(method) && !"OPTIONS".equalsIgnoreCase(method);
        String normalized = ContentGovernanceRules.normalize(path);
        java.util.regex.Matcher aiItem = AI_ITEM.matcher(normalized);
        boolean aiCreate = "POST".equalsIgnoreCase(method) && "/admin/ai/contents".equals(normalized);
        if (change.isEmpty() && !(mutating && (aiItem.matches() || aiCreate))) {
            chain.doFilter(request, response);
            return;
        }

        Long teacherId;
        try {
            teacherId = Long.parseLong(request.getHeader("X-Gateway-User-Id"));
        } catch (Exception e) {
            write(response, 401, "Không xác định được tài khoản giáo viên.", null);
            return;
        }
        String email = request.getHeader("X-Gateway-User-Email");

        // Giáo viên chỉ được sửa / xoá / xuất bản học liệu do chính mình tạo
        String targetType = change.map(ContentGovernanceRules.Change::resourceType).orElse("AI_CONTENT");
        String targetId = change.isPresent() ? change.get().resourceId() : (aiItem.matches() ? aiItem.group(1) : null);
        boolean createsNew = change.map(c -> "CREATE".equals(c.action()) || "IMPORT".equals(c.action())).orElse(aiCreate);
        if (!createsNew && targetId != null && !ownership.isOwner(targetType, targetId, teacherId, email)) {
            write(response, 403, "Bạn chỉ được sửa hoặc xoá học liệu do chính mình tạo.", null);
            return;
        }

        if (change.isEmpty()) {
            // Nội dung AI: tạo / sửa đi thẳng (về trạng thái chờ duyệt), ghi lại người tạo
            if (aiCreate) {
                ContentCachingResponseWrapper wrapped = new ContentCachingResponseWrapper(response);
                chain.doFilter(request, wrapped);
                if (wrapped.getStatus() < 300) {
                    try {
                        String id = ContentOwnershipService.createdId(objectMapper.readTree(wrapped.getContentAsByteArray()));
                        ownership.record("AI_CONTENT", id, teacherId);
                    } catch (Exception e) {
                        log.warn("Không ghi được người tạo nội dung AI: {}", e.getMessage());
                    }
                }
                wrapped.copyBodyToResponse();
            } else {
                chain.doFilter(request, response);
            }
            return;
        }

        try {
            byte[] body = request.getInputStream().readAllBytes();
            ContentChangeRequest saved = changeService.submit(change.get(), method, path, request.getQueryString(),
                    request.getContentType(), body, teacherId, email);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("pendingReview", true);
            data.put("requestId", saved.getId());
            data.put("action", saved.getAction());
            data.put("revision", saved.getRevision());
            String msg = saved.getRevision() > 1
                    ? "Đã cập nhật yêu cầu đang chờ duyệt (lần sửa thứ " + saved.getRevision() + ")."
                    : "Đã gửi yêu cầu. Nội dung sẽ được áp dụng sau khi quản trị viên duyệt.";
            log.info("Giáo viên {} gửi duyệt {} {} {} -> yêu cầu #{}", teacherId, saved.getAction(),
                    saved.getResourceType(), saved.getResourceId(), saved.getId());
            write(response, 202, msg, data);
        } catch (InvalidDataException e) {
            write(response, 400, e.getMessage(), null);
        }
    }

    private void write(HttpServletResponse response, int status, String message, Object data) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status);
        body.put("message", message);
        if (data != null) body.put("data", data);
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
