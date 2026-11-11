package com.englishsmart.social.service.impl;

import com.englishsmart.social.dto.request.BulkResolveReportRequest;
import com.englishsmart.social.dto.request.CreateReportRequest;
import com.englishsmart.social.dto.request.ResolveReportRequest;
import com.englishsmart.social.dto.response.AdminReportResponseDTO;
import com.englishsmart.social.dto.response.AdminReportStatsDTO;
import com.englishsmart.social.entity.CommunityPost;
import com.englishsmart.social.entity.ViolationReport;
import com.englishsmart.social.enums.ReportContentType;
import com.englishsmart.social.enums.ReportSeverity;
import com.englishsmart.social.enums.ReportStatus;
import com.englishsmart.social.exception.ResourceNotFoundException;
import com.englishsmart.social.repository.CommunityPostRepository;
import com.englishsmart.social.repository.ViolationReportRepository;
import com.englishsmart.social.service.ReportService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Duration;
import com.englishsmart.social.client.AuthServiceClient;
import com.englishsmart.social.client.NotificationProducerClient;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final ViolationReportRepository reportRepository;
    private final CommunityPostRepository postRepository;
    private final MongoTemplate mongoTemplate;
    private final ModelMapper modelMapper;
    private final NotificationProducerClient notificationProducerClient;
    private final AuthServiceClient authServiceClient;

    @PostConstruct
    public void seedInitialReportsIfEmpty() {
        if (reportRepository.count() == 0) {
            log.info("[ReportService] Seeding initial violation reports to MongoDB...");
            List<ViolationReport> initial = List.of(
                    ViolationReport.builder()
                            .reportedUserId(4L)
                            .reportedUserName("Trần Văn A")
                            .reportedUserHandle("@tran_a")
                            .reportedUserAvatar("https://images.unsplash.com/photo-1535713875002-d1d0cf377fde")
                            .reporterId(3L)
                            .reporterName("Thế Anh")
                            .reporterAvatar("https://images.unsplash.com/photo-1534528741775-53994a69daeb")
                            .contentType(ReportContentType.COMMENT)
                            .targetId("comment_1")
                            .reason("Ngôn từ kích động")
                            .note("Bình luận chứa từ ngữ thóa mạ xúc phạm người khác và kích động thù địch.")
                            .contentPreview("Các bạn học tiếng Anh làm gì cho tốn tiền vô ích, toàn lũ lừa đảo...")
                            .severity(ReportSeverity.CRITICAL)
                            .status(ReportStatus.PENDING)
                            .createdAt(Instant.now().minus(Duration.ofMinutes(10)))
                            .build(),
                    ViolationReport.builder()
                            .reportedUserId(5L)
                            .reportedUserName("Lê Thị N")
                            .reportedUserHandle("@le_n")
                            .reportedUserAvatar("https://images.unsplash.com/photo-1494790108377-be9c29b29330")
                            .reporterId(2L)
                            .reporterName("Thầy John Smith")
                            .reporterAvatar("https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d")
                            .contentType(ReportContentType.POST)
                            .targetId("post_1")
                            .reason("Spam / Quảng cáo")
                            .note("Đăng bài quảng cáo dịch vụ thi hộ TOEIC và bán tài liệu không rõ nguồn gốc.")
                            .contentPreview("Nhận bao đỗ TOEIC 800+ cam kết đầu ra, inbox zalo 09xx...")
                            .severity(ReportSeverity.WARNING)
                            .status(ReportStatus.PENDING)
                            .createdAt(Instant.now().minus(Duration.ofHours(2)))
                            .build(),
                    ViolationReport.builder()
                            .reportedUserId(6L)
                            .reportedUserName("Phạm Minh")
                            .reportedUserHandle("@p_minh")
                            .reportedUserAvatar("https://images.unsplash.com/photo-1570295999919-56ceb5ecca61")
                            .reporterId(1L)
                            .reporterName("Admin SmartEnglish Pro")
                            .reporterAvatar("https://images.unsplash.com/photo-1534528741775-53994a69daeb")
                            .contentType(ReportContentType.USER_PROFILE)
                            .targetId("user_6")
                            .reason("Ảnh đại diện không phù hợp")
                            .note("Ảnh đại diện phản cảm mang tính bạo lực không phù hợp môi trường giáo dục.")
                            .contentPreview("[Ảnh đại diện chứa hình ảnh phản cảm]")
                            .severity(ReportSeverity.NORMAL)
                            .status(ReportStatus.PENDING)
                            .createdAt(Instant.now().minus(Duration.ofDays(1)))
                            .build(),
                    ViolationReport.builder()
                            .reportedUserId(7L)
                            .reportedUserName("Hoàng Quốc Bảo")
                            .reportedUserHandle("@bao_hq")
                            .reportedUserAvatar("https://images.unsplash.com/photo-1527980965255-d3b416303d12")
                            .reporterId(4L)
                            .reporterName("Trần Văn A")
                            .reporterAvatar("https://images.unsplash.com/photo-1535713875002-d1d0cf377fde")
                            .contentType(ReportContentType.COMMENT)
                            .targetId("comment_8")
                            .reason("Spam nội dung")
                            .note("Spam lặp lại cùng một câu hỏi hơn 20 lần gây loãng bình luận bài giảng.")
                            .contentPreview("Cho em xin link tài liệu với ạ! Cho em xin link tài liệu với ạ!")
                            .severity(ReportSeverity.NORMAL)
                            .status(ReportStatus.PENDING)
                            .createdAt(Instant.now().minus(Duration.ofDays(3)))
                            .build(),
                    ViolationReport.builder()
                            .reportedUserId(8L)
                            .reportedUserName("Vũ Hoàng Nam")
                            .reportedUserHandle("@nam_vh")
                            .reportedUserAvatar("https://images.unsplash.com/photo-1580489944761-15a19d654956")
                            .reporterId(3L)
                            .reporterName("Thế Anh")
                            .reporterAvatar("https://images.unsplash.com/photo-1534528741775-53994a69daeb")
                            .contentType(ReportContentType.POST)
                            .targetId("post_5")
                            .reason("Thông tin sai lệch")
                            .note("Chia sẻ tài liệu ngữ pháp có nhiều kiến thức sai lệch nghiêm trọng.")
                            .contentPreview("Thì hiện tại hoàn thành không bao giờ dùng với since và for...")
                            .severity(ReportSeverity.WARNING)
                            .status(ReportStatus.PENDING)
                            .createdAt(Instant.now().minus(Duration.ofDays(4)))
                            .build(),
                    ViolationReport.builder()
                            .reportedUserId(9L)
                            .reportedUserName("Nguyễn Thu Hà")
                            .reportedUserHandle("@ha_nt")
                            .reportedUserAvatar("https://images.unsplash.com/photo-1438761681033-6461ffad8d80")
                            .reporterId(1L)
                            .reporterName("Admin SmartEnglish Pro")
                            .reporterAvatar("https://images.unsplash.com/photo-1534528741775-53994a69daeb")
                            .contentType(ReportContentType.POST)
                            .targetId("post_8")
                            .reason("Quảng cáo dịch vụ cá độ")
                            .note("Lợi dụng diễn đàn chia sẻ link cá độ bóng đá.")
                            .contentPreview("Xem bóng đá trực tiếp full HD tại link...")
                            .severity(ReportSeverity.CRITICAL)
                            .status(ReportStatus.RESOLVED)
                            .actionTaken("HIDE_CONTENT")
                            .resolutionNote("Đã ẩn bài viết và cảnh cáo tài khoản vi phạm lần 1")
                            .reviewedBy(1L)
                            .createdAt(Instant.now().minus(Duration.ofDays(6)))
                            .reviewedAt(Instant.now().minus(Duration.ofDays(5)))
                            .build()
            );

            reportRepository.saveAll(initial);
            log.info("[ReportService] Seeded {} violation reports successfully.", initial.size());
        }
    }

    @Override
    public List<AdminReportResponseDTO> getReports(String search, String status, String severity, String contentType, int page, int size) {
        Query query = buildQuery(search, status, severity, contentType);
        int pageIndex = Math.max(0, page - 1);
        int pageSize = Math.max(1, size);

        query.with(Sort.by(Sort.Direction.DESC, "createdAt"));
        query.skip((long) pageIndex * pageSize);
        query.limit(pageSize);

        List<ViolationReport> reports = mongoTemplate.find(query, ViolationReport.class);
        return reports.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public long getTotalReportsCount(String search, String status, String severity, String contentType) {
        Query query = buildQuery(search, status, severity, contentType);
        return mongoTemplate.count(query, ViolationReport.class);
    }

    private Query buildQuery(String search, String status, String severity, String contentType) {
        Query query = new Query();
        List<Criteria> criteriaList = new ArrayList<>();

        if (status != null && !status.isBlank() && !"all".equalsIgnoreCase(status)) {
            try {
                ReportStatus st = ReportStatus.valueOf(status.toUpperCase());
                criteriaList.add(Criteria.where("status").is(st));
            } catch (Exception ignored) {
            }
        }

        if (severity != null && !severity.isBlank() && !"all".equalsIgnoreCase(severity)) {
            try {
                ReportSeverity sev = ReportSeverity.valueOf(severity.toUpperCase());
                criteriaList.add(Criteria.where("severity").is(sev));
            } catch (Exception ignored) {
            }
        }

        if (contentType != null && !contentType.isBlank() && !"all".equalsIgnoreCase(contentType)) {
            try {
                ReportContentType type = ReportContentType.valueOf(contentType.toUpperCase());
                criteriaList.add(Criteria.where("contentType").is(type));
            } catch (Exception ignored) {
            }
        }

        if (search != null && !search.isBlank()) {
            String s = search.trim();
            String pattern = "(?i)" + java.util.regex.Pattern.quote(s);
            criteriaList.add(new Criteria().orOperator(
                    Criteria.where("reportedUserName").regex(pattern),
                    Criteria.where("reportedUserHandle").regex(pattern),
                    Criteria.where("reporterName").regex(pattern),
                    Criteria.where("reason").regex(pattern),
                    Criteria.where("contentPreview").regex(pattern),
                    Criteria.where("note").regex(pattern)
            ));
        }

        if (!criteriaList.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(criteriaList.toArray(new Criteria[0])));
        }

        return query;
    }

    @Override
    @Cacheable(value = "report_stats", key = "'summary'")
    public AdminReportStatsDTO getReportStats() {
        log.info("[ReportService] Calculating report stats from database (Cache Miss)");
        long pending = reportRepository.countByStatus(ReportStatus.PENDING);
        long resolved = reportRepository.countByStatus(ReportStatus.RESOLVED);
        long dismissed = reportRepository.countByStatus(ReportStatus.DISMISSED);
        long total = reportRepository.count();

        double violationRate = 2.4;
        return AdminReportStatsDTO.builder()
                .pendingCount(pending)
                .resolvedCount(resolved + dismissed)
                .violationRate(violationRate)
                .totalReports(total)
                .build();
    }

    @Override
    @Cacheable(value = "reports", key = "#id")
    public AdminReportResponseDTO getReportById(String id) {
        log.info("[ReportService] Fetching report ID {} from database (Cache Miss)", id);
        ViolationReport report = reportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy báo cáo vi phạm với ID: " + id));
        return toDTO(report);
    }

    @Override
    @CacheEvict(value = {"report_stats", "reports"}, allEntries = true)
    public AdminReportResponseDTO createReport(CreateReportRequest req) {
        log.info("[ReportService] Nhận báo cáo vi phạm mới (Evicting Redis Cache): targetId={}, type={}, reason={}",
                req.getTargetId(), req.getContentType(), req.getReason());

        // Sử dụng ModelMapper ánh xạ CreateReportRequest -> ViolationReport entity
        ViolationReport report = modelMapper.map(req, ViolationReport.class);
        report.setId(null);
        report.setStatus(ReportStatus.PENDING);

        if (report.getCreatedAt() == null) {
            report.setCreatedAt(Instant.now());
        }
        if (report.getSeverity() == null) {
            report.setSeverity(ReportSeverity.NORMAL);
        }
        if (report.getContentType() == null) {
            report.setContentType(ReportContentType.POST);
        }
        if (report.getReportedUserName() == null || report.getReportedUserName().isBlank()) {
            report.setReportedUserName("Người dùng");
        }
        if (report.getReportedUserHandle() == null || report.getReportedUserHandle().isBlank()) {
            report.setReportedUserHandle("@user");
        }
        if (report.getReporterName() == null || report.getReporterName().isBlank()) {
            report.setReporterName("Học viên");
        }

        ViolationReport saved = reportRepository.save(report);
        return toDTO(saved);
    }

    @Override
    @CacheEvict(value = {"report_stats", "reports"}, allEntries = true)
    public AdminReportResponseDTO resolveReport(String id, ResolveReportRequest req) {
        log.info("[ReportService] Admin xử lý báo cáo ID: {}, action: {} (Evicting Redis Cache)", id, req.getAction());

        ViolationReport report = reportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy báo cáo vi phạm với ID: " + id));

        String action = req.getAction() != null ? req.getAction().toUpperCase() : "DISMISS";
        report.setActionTaken(action);
        report.setResolutionNote(req.getNote());
        report.setReviewedBy(req.getReviewedBy() != null ? req.getReviewedBy() : 1L);
        report.setReviewedAt(Instant.now());

        if ("DISMISS".equalsIgnoreCase(action)) {
            report.setStatus(ReportStatus.DISMISSED);
        } else {
            report.setStatus(ReportStatus.RESOLVED);

            // 1. Xử lý ẩn nội dung bài viết nếu action là HIDE_CONTENT
            if ("HIDE_CONTENT".equalsIgnoreCase(action)) {
                hideTargetContent(report);
            }
            // 2. Gửi cảnh cáo người dùng (WARN_USER): Bắn thông báo + gửi email cảnh cáo qua notification-service
            else if ("WARN_USER".equalsIgnoreCase(action)) {
                handleWarnUser(report, req.getNote());
            }
            // 3. Khóa tài khoản người dùng (BAN_USER): Ẩn nội dung + gọi auth-service set isActive=false + bắn thông báo/email
            else if ("BAN_USER".equalsIgnoreCase(action)) {
                if (isReportedUserAdmin(report)) {
                    log.warn("[ReportService] Chặn hành động BAN_USER: Tài khoản ID {} là Quản trị viên hệ thống!", report.getReportedUserId());
                    throw new IllegalArgumentException("Không thể khóa tài khoản đối với Quản trị viên hệ thống (Admin Protection)!");
                }
                handleBanUser(report, req.getNote());
            }
        }

        report = reportRepository.save(report);
        return toDTO(report);
    }

    @Override
    @CacheEvict(value = {"report_stats", "reports"}, allEntries = true)
    public Map<String, Object> bulkResolveReports(BulkResolveReportRequest req) {
        log.info("[ReportService] Thực hiện xử lý hàng loạt: {} báo cáo, action: {} (Evicting Redis Cache)",
                req.getReportIds() != null ? req.getReportIds().size() : 0, req.getAction());

        if (req.getReportIds() == null || req.getReportIds().isEmpty()) {
            return Map.of("status", "SUCCESS", "processedCount", 0);
        }

        int count = 0;
        for (String id : req.getReportIds()) {
            try {
                resolveReport(id, ResolveReportRequest.builder()
                        .action(req.getAction())
                        .note(req.getNote())
                        .reviewedBy(req.getReviewedBy())
                        .build());
                count++;
            } catch (Exception ex) {
                log.warn("Lỗi khi xử lý báo cáo ID {}: {}", id, ex.getMessage());
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("status", "SUCCESS");
        result.put("processedCount", count);
        result.put("action", req.getAction());
        return result;
    }

    private void handleWarnUser(ViolationReport report, String adminNote) {
        Long reportedUserId = report.getReportedUserId();
        if (reportedUserId == null) {
            log.warn("[ReportService] Không thể gửi cảnh cáo: reportedUserId là null (Report ID: {})", report.getId());
            return;
        }

        try {
            String userEmail = authServiceClient.getUserEmail(reportedUserId);
            String note = (adminNote != null && !adminNote.isBlank()) ? adminNote : report.getResolutionNote();
            notificationProducerClient.sendViolationWarning(
                    reportedUserId,
                    userEmail,
                    report.getReason(),
                    note,
                    report.getId()
            );
            log.info("[ReportService] Đã gửi thông báo/email cảnh cáo vi phạm tới người dùng ID: {} (Email: {})", reportedUserId, userEmail);
        } catch (Exception ex) {
            log.warn("[ReportService] Lỗi khi kích hoạt thông báo cảnh cáo cho user {}: {}", reportedUserId, ex.getMessage());
        }
    }

    private boolean isReportedUserAdmin(ViolationReport report) {
        if (report == null) return false;
        String handle = report.getReportedUserHandle();
        String name = report.getReportedUserName();
        if (handle != null && (handle.toLowerCase().contains("admin") || handle.toLowerCase().contains("quantrivien"))) {
            return true;
        }
        if (name != null && name.toLowerCase().contains("quản trị viên")) {
            return true;
        }
        if (report.getReportedUserId() != null) {
            return authServiceClient.isUserAdmin(report.getReportedUserId());
        }
        return false;
    }

    private void handleBanUser(ViolationReport report, String adminNote) {
        Long reportedUserId = report.getReportedUserId();
        if (reportedUserId == null) {
            log.warn("[ReportService] Không thể khóa tài khoản: reportedUserId là null (Report ID: {})", report.getId());
            return;
        }

        // Admin Protection: Không bao giờ khóa tài khoản Quản trị viên
        if (isReportedUserAdmin(report)) {
            log.warn("[ReportService] Bỏ qua khóa tài khoản: Người dùng ID {} là Quản trị viên hệ thống!", reportedUserId);
            return;
        }

        // 1. Tự động ẩn nội dung vi phạm
        hideTargetContent(report);

        // 2. Gọi auth-service để khóa tài khoản (set isActive = false trong PostgreSQL Neon)
        try {
            boolean lockSuccess = authServiceClient.lockUser(reportedUserId);
            log.info("[ReportService] Khóa tài khoản ID: {} tại auth-service: {}", reportedUserId, lockSuccess ? "THÀNH CÔNG" : "THẤT BẠI");
        } catch (Exception ex) {
            log.warn("[ReportService] Lỗi khi gọi auth-service khóa user {}: {}", reportedUserId, ex.getMessage());
        }

        // 3. Gửi thông báo/email thông báo việc khóa tài khoản
        try {
            String userEmail = authServiceClient.getUserEmail(reportedUserId);
            String note = (adminNote != null && !adminNote.isBlank()) ? adminNote : report.getResolutionNote();
            notificationProducerClient.sendAccountBanned(
                    reportedUserId,
                    userEmail,
                    report.getReason(),
                    note,
                    report.getId()
            );
            log.info("[ReportService] Đã gửi thông báo/email khóa tài khoản tới người dùng ID: {} (Email: {})", reportedUserId, userEmail);
        } catch (Exception ex) {
            log.warn("[ReportService] Lỗi khi gửi thông báo khóa tài khoản cho user {}: {}", reportedUserId, ex.getMessage());
        }
    }

    private void hideTargetContent(ViolationReport report) {
        try {
            if (report.getContentType() == ReportContentType.POST) {
                Optional<CommunityPost> postOpt = postRepository.findById(report.getTargetId());
                if (postOpt.isPresent()) {
                    CommunityPost post = postOpt.get();
                    post.setIsHidden(true);
                    postRepository.save(post);
                    log.info("Đã tự động ẩn bài viết ID {} do vi phạm", post.getId());
                }
            }
        } catch (Exception ex) {
            log.warn("Không thể tự động ẩn nội dung vi phạm: {}", ex.getMessage());
        }
    }

    private AdminReportResponseDTO toDTO(ViolationReport r) {
        String contentTypeLabel = switch (r.getContentType() != null ? r.getContentType() : ReportContentType.POST) {
            case POST -> "Bài viết";
            case COMMENT -> "Bình luận";
            case USER_PROFILE -> "Hồ sơ";
            case MESSAGE -> "Tin nhắn";
        };

        String severityLabel = switch (r.getSeverity() != null ? r.getSeverity() : ReportSeverity.NORMAL) {
            case CRITICAL -> "Nghiêm trọng";
            case WARNING -> "Trung bình";
            case NORMAL -> "Thấp";
        };

        String severityTone = switch (r.getSeverity() != null ? r.getSeverity() : ReportSeverity.NORMAL) {
            case CRITICAL -> "danger";
            case WARNING -> "warning";
            case NORMAL -> "neutral";
        };

        String statusStr = r.getStatus() != null ? r.getStatus().name().toLowerCase() : "pending";
        String statusLabel = switch (statusStr) {
            case "resolved" -> "Đã xử lý";
            case "dismissed" -> "Đã bỏ qua";
            default -> "Đang chờ xử lý";
        };

        Map<String, Object> reportedUser = new HashMap<>();
        reportedUser.put("id", r.getReportedUserId());
        reportedUser.put("name", r.getReportedUserName() != null ? r.getReportedUserName() : "Người dùng");
        reportedUser.put("handle", r.getReportedUserHandle() != null ? r.getReportedUserHandle() : "@user");
        reportedUser.put("avatar", r.getReportedUserAvatar());
        boolean isReportedAdmin = isReportedUserAdmin(r);
        reportedUser.put("isAdmin", isReportedAdmin);
        if (isReportedAdmin) {
            reportedUser.put("role", "admin");
        }

        Map<String, Object> reporter = new HashMap<>();
        reporter.put("id", r.getReporterId());
        reporter.put("name", r.getReporterName() != null ? r.getReporterName() : "Học viên");
        reporter.put("avatar", r.getReporterAvatar());

        // Sử dụng ModelMapper để ánh xạ các trường cơ bản từ entity
        AdminReportResponseDTO dto = modelMapper.map(r, AdminReportResponseDTO.class);

        // Bổ sung các trường tính toán và nhãn hiển thị cho giao diện
        dto.setReportedUser(reportedUser);
        dto.setReporter(reporter);
        dto.setContentType(contentTypeLabel);
        dto.setRawContentType(r.getContentType() != null ? r.getContentType().name() : "POST");
        dto.setSeverity(r.getSeverity() != null ? r.getSeverity().name() : "NORMAL");
        dto.setSeverityLabel(severityLabel);
        dto.setSeverityTone(severityTone);
        dto.setStatus(statusStr);
        dto.setStatusLabel(statusLabel);
        dto.setTimeAgo(formatTimeAgo(r.getCreatedAt()));

        dto.setActionTaken(r.getActionTaken());
        String actionTakenLabel = switch (r.getActionTaken() != null ? r.getActionTaken() : "") {
            case "HIDE_CONTENT" -> "Ẩn nội dung vi phạm";
            case "WARN_USER" -> "Gửi cảnh cáo";
            case "BAN_USER" -> "Khóa tài khoản";
            case "DISMISS" -> "Bỏ qua báo cáo";
            default -> null;
        };
        dto.setActionTakenLabel(actionTakenLabel);
        if (r.getResolutionNote() != null && !r.getResolutionNote().isBlank()) {
            dto.setNote(r.getResolutionNote());
        }

        return dto;
    }

    private String formatTimeAgo(Instant instant) {
        if (instant == null) return "Gần đây";
        Duration duration = Duration.between(instant, Instant.now());
        long seconds = duration.getSeconds();
        if (seconds < 60) return "Vừa xong";
        long minutes = seconds / 60;
        if (minutes < 60) return minutes + " phút trước";
        long hours = minutes / 60;
        if (hours < 24) return hours + " giờ trước";
        long days = hours / 24;
        if (days == 1) return "Hôm qua";
        return days + " ngày trước";
    }
}
