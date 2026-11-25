package com.englishsmart.learning.controller;

import com.englishsmart.learning.dto.response.ApiResponse;
import com.englishsmart.learning.entity.StudySession;
import com.englishsmart.learning.repository.StudySessionRepository;
import com.englishsmart.learning.security.JwtIdentityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Ghi nhận kết quả bài nghe / bài đọc (học liệu riêng ở content-service, không phải đề thi)
 * để nhiệm vụ hằng ngày và thống kê tính đúng những gì học viên đã học trong ngày.
 */
@RestController
@RequestMapping("/learning/skill-practice")
@RequiredArgsConstructor
@Tag(name = "Skill Practice", description = "Kết quả luyện nghe, luyện đọc")
public class SkillPracticeController {

    static final Set<String> KINDS = Set.of("READING", "LISTENING");

    private final StudySessionRepository studySessionRepository;
    private final JwtIdentityService identityService;

    public record SkillPracticeResultRequest(String kind, String contentId, String title,
                                             Integer correct, Integer total, Integer durationSec,
                                             String platform) {}

    /** Cột study_sessions.platform chỉ nhận ANDROID / IOS / WEB; giá trị khác để trống. */
    static String normalizePlatform(String platform) {
        if (platform == null) return null;
        String p = platform.trim().toUpperCase(Locale.ROOT);
        return Set.of("ANDROID", "IOS", "WEB").contains(p) ? p : null;
    }

    @Operation(summary = "Lưu kết quả một bài nghe hoặc bài đọc")
    @PostMapping("/results")
    public ResponseEntity<ApiResponse> saveResult(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody SkillPracticeResultRequest request
    ) {
        Long userId = identityService.requireUser(authorization).id();
        String kind = request.kind() == null ? "" : request.kind().trim().toUpperCase(Locale.ROOT);
        if (!KINDS.contains(kind) || request.contentId() == null || request.contentId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Loại bài hoặc mã bài không hợp lệ");
        }
        int total = Math.max(0, request.total() == null ? 0 : request.total());
        int correct = Math.max(0, Math.min(total, request.correct() == null ? 0 : request.correct()));
        int duration = Math.max(0, Math.min(4 * 3600, request.durationSec() == null ? 0 : request.durationSec()));

        Map<String, Object> activity = new LinkedHashMap<>();
        activity.put("kind", kind);
        activity.put("contentId", request.contentId());
        if (request.title() != null) activity.put("title", request.title().length() > 200 ? request.title().substring(0, 200) : request.title());
        activity.put("correct", correct);
        activity.put("total", total);
        activity.put("scorePct", total > 0 ? Math.round(correct * 100.0 / total) : null);

        OffsetDateTime now = OffsetDateTime.now();
        StudySession saved = studySessionRepository.save(StudySession.builder()
                .userId(userId)
                .startedAt(now.minusSeconds(duration))
                .endedAt(now)
                .durationSec(duration)
                .activities(activity)
                .xpEarned(0)
                .wordsStudied(0)
                .platform(normalizePlatform(request.platform()))
                .build());

        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã lưu kết quả luyện tập")
                .data(Map.of("id", saved.getId(), "scorePct", activity.get("scorePct") == null ? 0 : activity.get("scorePct")))
                .build());
    }
}
