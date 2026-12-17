package com.englishsmart.content.review;

import com.englishsmart.content.exception.ForBiddenException;
import com.englishsmart.content.exception.InvalidDataException;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.*;

/**
 * Hàng chờ duyệt học liệu của giáo viên.
 * <p>Sửa nhiều lần khi yêu cầu còn chờ: gộp vào cùng một yêu cầu (lấy bản mới nhất, tăng số lần sửa),
 * nên quản trị viên chỉ duyệt một lần. Xoá khi đang chờ sửa: yêu cầu sửa bị thay bằng yêu cầu xoá.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ContentChangeService {

    public static final String REPLAY_HEADER = "X-Content-Review-Replay";
    static final int MAX_PAYLOAD_BYTES = 5 * 1024 * 1024;

    /** Khoá nội bộ sinh khi khởi động: chỉ chính dịch vụ này mới áp dụng lại được yêu cầu đã duyệt. */
    private final String replayToken = UUID.randomUUID().toString();

    private final ContentChangeRequestRepository repository;
    private final ObjectMapper objectMapper;
    private final ContentOwnershipService ownership;

    @Value("${server.port:8082}")
    private int serverPort;

    public boolean isReplay(String token) {
        return token != null && replayToken.equals(token);
    }

    @Transactional
    public ContentChangeRequest submit(ContentGovernanceRules.Change change, String method, String path, String query,
                                       String contentType, byte[] body, Long teacherId, String teacherEmail) {
        if (body != null && body.length > MAX_PAYLOAD_BYTES) {
            throw new InvalidDataException("Nội dung gửi duyệt quá lớn (tối đa 5MB). Hãy tải tệp lên trước rồi gửi lại.");
        }
        OffsetDateTime now = OffsetDateTime.now();
        String payload = body == null || body.length == 0 ? null : Base64.getEncoder().encodeToString(body);
        String title = extractTitle(contentType, body);
        if (title == null) title = queryParam(query, "word");

        if (change.resourceId() == null && "CREATE".equals(change.action())) {
            // Gửi lại đúng nội dung đang chờ (bấm lưu nhiều lần) thì gộp, không tạo yêu cầu trùng
            for (ContentChangeRequest existing : repository.findByRequestedByAndStatusAndRequestPathAndResourceIdIsNull(
                    teacherId, ContentChangeRequest.PENDING, path)) {
                if (java.util.Objects.equals(existing.getPayloadBase64(), payload)
                        && java.util.Objects.equals(existing.getQueryString(), query)) {
                    existing.setRevision(existing.getRevision() + 1);
                    existing.setUpdatedAt(now);
                    return repository.save(existing);
                }
            }
        }

        if (change.resourceId() != null) {
            List<ContentChangeRequest> pending = repository.findByResourceTypeAndResourceIdAndStatus(
                    change.resourceType(), change.resourceId(), ContentChangeRequest.PENDING);
            for (ContentChangeRequest existing : pending) {
                boolean sameRequest = existing.getRequestedBy().equals(teacherId)
                        && existing.getAction().equals(change.action())
                        && existing.getRequestPath().equals(path)
                        && existing.getHttpMethod().equalsIgnoreCase(method);
                if (sameRequest) {
                    existing.setPayloadBase64(payload);
                    existing.setContentType(contentType);
                    existing.setQueryString(query);
                    if (title != null) existing.setTitle(title);
                    existing.setRevision(existing.getRevision() + 1);
                    existing.setUpdatedAt(now);
                    return repository.save(existing);
                }
                if ("DELETE".equals(change.action()) && existing.getRequestedBy().equals(teacherId)) {
                    existing.setStatus(ContentChangeRequest.SUPERSEDED);
                    existing.setReviewNote("Được thay bằng yêu cầu xoá");
                    existing.setUpdatedAt(now);
                    if (title == null) title = existing.getTitle();
                    repository.save(existing);
                }
            }

            // Sửa lại đúng thay đổi vừa bị từ chối: mở lại chính yêu cầu đó thay vì tạo yêu cầu mới
            ContentChangeRequest rejected = repository.findByResourceTypeAndResourceIdAndStatus(
                            change.resourceType(), change.resourceId(), ContentChangeRequest.REJECTED).stream()
                    .filter(r -> r.getRequestedBy().equals(teacherId)
                            && r.getAction().equals(change.action())
                            && r.getRequestPath().equals(path)
                            && r.getHttpMethod().equalsIgnoreCase(method))
                    .max(java.util.Comparator.comparing(ContentChangeRequest::getId))
                    .orElse(null);
            if (rejected != null) {
                rejected.setPayloadBase64(payload);
                rejected.setContentType(contentType);
                rejected.setQueryString(query);
                if (title != null) rejected.setTitle(title);
                return reopen(rejected, now);
            }
        }

        return repository.save(ContentChangeRequest.builder()
                .resourceType(change.resourceType())
                .resourceId(change.resourceId())
                .action(change.action())
                .httpMethod(method.toUpperCase())
                .requestPath(path)
                .queryString(query)
                .contentType(contentType)
                .payloadBase64(payload)
                .title(title)
                .requestedBy(teacherId)
                .requestedByEmail(teacherEmail)
                .status(ContentChangeRequest.PENDING)
                .revision(1)
                .createdAt(now)
                .updatedAt(now)
                .build());
    }

    public Page<ContentChangeRequest> list(String status, String type, Long requesterOnly, int page, int size) {
        PageRequest pr = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        String st = status == null || status.isBlank() || "ALL".equalsIgnoreCase(status) ? null : status.toUpperCase();
        String ty = type == null || type.isBlank() || "ALL".equalsIgnoreCase(type) ? null : type.toUpperCase();
        return repository.search(st, ty, requesterOnly, pr);
    }

    /** Số yêu cầu đang chờ theo loại học liệu; giáo viên chỉ đếm yêu cầu của mình. */
    public Map<String, Object> pendingCount(Long requesterOnly) {
        Map<String, Long> byType = new LinkedHashMap<>();
        long total = 0;
        List<Object[]> rows = requesterOnly == null ? repository.countPendingByType() : repository.countPendingByTypeFor(requesterOnly);
        for (Object[] row : rows) {
            long c = ((Number) row[1]).longValue();
            byType.put(String.valueOf(row[0]), c);
            total += c;
        }
        return Map.of("total", total, "byType", byType);
    }

    public ContentChangeRequest get(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu duyệt #" + id));
    }

    /** Áp dụng thay đổi bằng cách gửi lại đúng request gốc (danh tính giáo viên) tới chính dịch vụ này. */
    @Transactional
    public ContentChangeRequest approve(Long id, Long adminId, String note) {
        ContentChangeRequest req = requirePending(id);
        byte[] body = req.getPayloadBase64() == null ? new byte[0] : Base64.getDecoder().decode(req.getPayloadBase64());
        String uri = "http://localhost:" + serverPort + req.getRequestPath()
                + (req.getQueryString() == null || req.getQueryString().isBlank() ? "" : "?" + req.getQueryString());
        try {
            RestClient.RequestBodySpec spec = RestClient.builder()
                    .requestFactory(new JdkClientHttpRequestFactory())
                    .build()
                    .method(HttpMethod.valueOf(req.getHttpMethod()))
                    .uri(uri)
                    .header(REPLAY_HEADER, replayToken)
                    .header("X-Gateway-User-Id", String.valueOf(req.getRequestedBy()))
                    .header("X-Gateway-User-Role", "TEACHER");
            if (req.getRequestedByEmail() != null) spec.header("X-Gateway-User-Email", req.getRequestedByEmail());
            if (req.getContentType() != null) spec.header("Content-Type", req.getContentType());
            if (body.length > 0) spec.body(body);
            String response = spec.retrieve().body(String.class);
            if ("CREATE".equals(req.getAction())) {
                String createdId = ContentOwnershipService.createdId(readJson(response));
                if (createdId != null) {
                    ownership.record(req.getResourceType(), createdId, req.getRequestedBy());
                    req.setResultResourceId(createdId);
                }
            }
        } catch (RestClientResponseException ex) {
            String detail = ex.getResponseBodyAsString(StandardCharsets.UTF_8);
            log.warn("Áp dụng yêu cầu duyệt #{} thất bại: {} {}", id, ex.getStatusCode(), detail);
            throw new InvalidDataException("Không áp dụng được thay đổi (" + ex.getStatusCode().value() + "): "
                    + messageOf(detail) + ". Hãy từ chối và nhờ giáo viên gửi lại.");
        }
        req.setStatus(ContentChangeRequest.APPROVED);
        req.setReviewedBy(adminId);
        req.setReviewNote(note);
        req.setReviewedAt(OffsetDateTime.now());
        req.setUpdatedAt(OffsetDateTime.now());
        return repository.save(req);
    }

    @Transactional
    public ContentChangeRequest reject(Long id, Long adminId, String reason) {
        if (reason == null || reason.isBlank()) throw new InvalidDataException("Hãy nhập lý do từ chối để giáo viên biết cần sửa gì.");
        ContentChangeRequest req = requirePending(id);
        req.setStatus(ContentChangeRequest.REJECTED);
        req.setReviewedBy(adminId);
        req.setReviewNote(reason.trim());
        req.setReviewedAt(OffsetDateTime.now());
        req.setUpdatedAt(OffsetDateTime.now());
        return repository.save(req);
    }

    /**
     * Giáo viên sửa nội dung yêu cầu của mình: đang chờ thì cập nhật tại chỗ;
     * đã bị từ chối thì sửa xong gửi duyệt lại trên chính yêu cầu đó (giữ lý do từ chối lần trước).
     */
    @Transactional
    public ContentChangeRequest revise(Long id, Long teacherId, String contentType, byte[] body) {
        ContentChangeRequest req = get(id);
        boolean wasRejected = ContentChangeRequest.REJECTED.equals(req.getStatus());
        if (!wasRejected && !ContentChangeRequest.PENDING.equals(req.getStatus())) {
            throw new InvalidDataException("Yêu cầu này đã được xử lý (" + req.getStatus() + ")");
        }
        if (!req.getRequestedBy().equals(teacherId)) throw new ForBiddenException("Chỉ người gửi mới sửa được yêu cầu này");
        if ("DELETE".equals(req.getAction())) throw new InvalidDataException("Yêu cầu xoá không có nội dung để sửa");
        if (body == null || body.length == 0) throw new InvalidDataException("Nội dung sửa không được để trống");
        if (body.length > MAX_PAYLOAD_BYTES) {
            throw new InvalidDataException("Nội dung gửi duyệt quá lớn (tối đa 5MB). Hãy tải tệp lên trước rồi gửi lại.");
        }
        req.setPayloadBase64(Base64.getEncoder().encodeToString(body));
        req.setContentType(contentType);
        String title = extractTitle(contentType, body);
        if (title != null) req.setTitle(title);
        if (wasRejected) return reopen(req, OffsetDateTime.now());
        req.setRevision(req.getRevision() + 1);
        req.setUpdatedAt(OffsetDateTime.now());
        return repository.save(req);
    }

    /** Đưa yêu cầu bị từ chối về chờ duyệt; reviewNote giữ lý do từ chối lần trước để quản trị viên đối chiếu. */
    private ContentChangeRequest reopen(ContentChangeRequest req, OffsetDateTime now) {
        req.setStatus(ContentChangeRequest.PENDING);
        req.setRevision(req.getRevision() + 1);
        req.setUpdatedAt(now);
        return repository.save(req);
    }

    @Transactional
    public ContentChangeRequest cancel(Long id, Long teacherId) {
        ContentChangeRequest req = requirePending(id);
        if (!req.getRequestedBy().equals(teacherId)) throw new ForBiddenException("Chỉ người gửi mới huỷ được yêu cầu này");
        req.setStatus(ContentChangeRequest.CANCELLED);
        req.setUpdatedAt(OffsetDateTime.now());
        return repository.save(req);
    }

    /** Dữ liệu hiển thị cho trang duyệt: kèm nội dung gửi lên (JSON) để quản trị viên xem trước. */
    public Map<String, Object> toView(ContentChangeRequest r, boolean withPayload) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("resourceType", r.getResourceType());
        m.put("resourceId", r.getResourceId());
        m.put("action", r.getAction());
        m.put("method", r.getHttpMethod());
        m.put("path", r.getRequestPath());
        m.put("title", r.getTitle());
        m.put("requestedBy", r.getRequestedBy());
        m.put("requestedByEmail", r.getRequestedByEmail());
        m.put("status", r.getStatus());
        m.put("revision", r.getRevision());
        m.put("reviewNote", r.getReviewNote());
        // Đang chờ mà vẫn còn lý do từ chối → giáo viên đã sửa và gửi lại sau lần bị từ chối
        m.put("resubmitted", ContentChangeRequest.PENDING.equals(r.getStatus()) && r.getReviewNote() != null);
        m.put("reviewedBy", r.getReviewedBy());
        m.put("createdAt", r.getCreatedAt());
        m.put("updatedAt", r.getUpdatedAt());
        m.put("reviewedAt", r.getReviewedAt());
        m.put("resultResourceId", r.getResultResourceId());
        if (withPayload && r.getPayloadBase64() != null && isJson(r.getContentType())) {
            try {
                m.put("payload", objectMapper.readTree(Base64.getDecoder().decode(r.getPayloadBase64())));
            } catch (Exception ignored) {
                m.put("payload", null);
            }
        }
        return m;
    }

    private ContentChangeRequest requirePending(Long id) {
        ContentChangeRequest req = get(id);
        if (!ContentChangeRequest.PENDING.equals(req.getStatus())) {
            throw new InvalidDataException("Yêu cầu này đã được xử lý (" + req.getStatus() + ")");
        }
        return req;
    }

    /** Tiêu đề lấy từ tham số query (VD: thêm một từ vựng qua /auto-import?word=...). */
    static String queryParam(String query, String key) {
        if (query == null || query.isBlank()) return null;
        for (String pair : query.split("&")) {
            int i = pair.indexOf('=');
            if (i > 0 && key.equals(pair.substring(0, i))) {
                String v = java.net.URLDecoder.decode(pair.substring(i + 1), StandardCharsets.UTF_8).trim();
                return v.isEmpty() ? null : v;
            }
        }
        return null;
    }

    private static boolean isJson(String contentType) {
        return contentType != null && contentType.toLowerCase().contains("json");
    }

    String extractTitle(String contentType, byte[] body) {
        if (body == null || body.length == 0 || !isJson(contentType)) return null;
        try {
            JsonNode node = objectMapper.readTree(body);
            for (String key : List.of("title", "titleEn", "name", "word", "titleVi", "topic")) {
                JsonNode v = node.get(key);
                if (v != null && v.isTextual() && !v.asText().isBlank()) {
                    String t = v.asText().trim();
                    return t.length() > 300 ? t.substring(0, 300) : t;
                }
            }
            if (node.isArray()) return node.size() + " mục";
        } catch (Exception ignored) {
            // không phải JSON hợp lệ: để trống tiêu đề
        }
        return null;
    }

    private JsonNode readJson(String body) {
        if (body == null || body.isBlank()) return null;
        try {
            return objectMapper.readTree(body);
        } catch (Exception e) {
            return null;
        }
    }

    private String messageOf(String body) {
        try {
            JsonNode n = objectMapper.readTree(body);
            if (n.hasNonNull("message")) return n.get("message").asText();
        } catch (Exception ignored) {
            // trả nguyên văn bên dưới
        }
        return body == null ? "" : body.substring(0, Math.min(body.length(), 200));
    }
}
