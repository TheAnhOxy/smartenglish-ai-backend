package com.englishsmart.teacher.service.impl;

import com.englishsmart.teacher.client.AuthServiceClient;
import com.englishsmart.teacher.client.NotificationProducerClient;
import com.englishsmart.teacher.dto.request.AssignmentCreateRequest;
import com.englishsmart.teacher.dto.request.AssignmentGradeRequest;
import com.englishsmart.teacher.dto.request.AssignmentSubmitRequest;
import com.englishsmart.teacher.dto.request.ClassCreateRequest;
import com.englishsmart.teacher.dto.request.ClassJoinRequest;
import com.englishsmart.teacher.dto.request.ClassMemberAddRequest;
import com.englishsmart.teacher.dto.request.ClassUpdateRequest;
import com.englishsmart.teacher.dto.response.AssignmentResponse;
import com.englishsmart.teacher.dto.response.AssignmentSubmissionResponse;
import com.englishsmart.teacher.dto.response.ClassMemberResponse;
import com.englishsmart.teacher.dto.response.ClassResponse;
import com.englishsmart.teacher.dto.response.TeacherQuotaDTO;
import com.englishsmart.teacher.dto.response.TeacherQuotaStatusResponse;
import com.englishsmart.teacher.entity.Assignment;
import com.englishsmart.teacher.entity.AssignmentSubmission;
import com.englishsmart.teacher.entity.ClassEntity;
import com.englishsmart.teacher.entity.ClassMember;
import com.englishsmart.teacher.enums.ClassMemberRole;
import com.englishsmart.teacher.enums.ClassMemberStatus;
import com.englishsmart.teacher.enums.ClassStatus;
import com.englishsmart.teacher.enums.SubmissionStatus;
import com.englishsmart.teacher.exception.ForBiddenException;
import com.englishsmart.teacher.exception.InvalidDataException;
import com.englishsmart.teacher.exception.PremiumLimitExceededException;
import com.englishsmart.teacher.exception.ResourceNotFoundException;
import com.englishsmart.teacher.repository.AssignmentRepository;
import com.englishsmart.teacher.repository.AssignmentSubmissionRepository;
import com.englishsmart.teacher.repository.ClassMemberRepository;
import com.englishsmart.teacher.repository.ClassRepository;
import com.englishsmart.teacher.security.AuthenticatedUser;
import com.englishsmart.teacher.service.ClassService;
import com.englishsmart.teacher.service.client.TeacherQuotaClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClassServiceImpl implements ClassService {

    private final ClassRepository classRepository;
    private final ClassMemberRepository classMemberRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository assignmentSubmissionRepository;
    private final ModelMapper modelMapper;
    private final TeacherQuotaClient teacherQuotaClient;
    private final NotificationProducerClient notificationProducerClient;
    private final AuthServiceClient authServiceClient;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @jakarta.annotation.PostConstruct
    public void migrateAssignmentSchema() {
        if (jdbcTemplate == null) return;
        try {
            jdbcTemplate.execute("ALTER TABLE teacher.assignments DROP CONSTRAINT IF EXISTS assignments_assignment_type_check");
            jdbcTemplate.execute("ALTER TABLE teacher.assignments ALTER COLUMN assignment_type TYPE VARCHAR(30)");
            jdbcTemplate.execute("ALTER TABLE teacher.assignments ADD COLUMN IF NOT EXISTS reference_title VARCHAR(255)");
            jdbcTemplate.execute("ALTER TABLE teacher.assignments ADD COLUMN IF NOT EXISTS attachment_url TEXT");
            jdbcTemplate.execute("ALTER TABLE teacher.assignments ADD COLUMN IF NOT EXISTS attachment_name VARCHAR(255)");
            log.info("Đã đồng bộ schema bảng teacher.assignments thành công");
        } catch (Exception e) {
            log.warn("Không thể chạy migrateAssignmentSchema: {}", e.getMessage());
        }
    }

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    // Lock maps to ensure atomic quota enforcement during concurrent requests
    private final ConcurrentHashMap<Long, Object> teacherLocks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Object> classCapacityLocks = new ConcurrentHashMap<>();

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "classes_list", key = "{#teacherId, #search, #status}")
    public List<ClassResponse> getTeacherClasses(Long teacherId, String search, ClassStatus status) {
        String cleanSearch = (search != null && !search.trim().isEmpty()) ? search.trim().toLowerCase(Locale.ROOT) : null;
        List<ClassEntity> entities;
        if (cleanSearch != null) {
            String pattern = "%" + cleanSearch + "%";
            entities = classRepository.searchClassesWithPattern(teacherId, status, pattern);
        } else {
            entities = classRepository.filterClasses(teacherId, status);
        }
        return entities.stream().map(this::mapToClassResponse).collect(Collectors.toList());
    }

    // Không cache: kiểm tra quyền nằm trong method, cache hit sẽ bỏ qua bước kiểm tra quyền
    @Override
    @Transactional(readOnly = true)
    public ClassResponse getClassById(Long classId, AuthenticatedUser user) {
        ClassEntity entity = classRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học với ID: " + classId));

        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.role());
        boolean isTeacherOwner = entity.getTeacherId() != null && entity.getTeacherId().equals(user.id());
        boolean isEnrolled = classMemberRepository.existsByClassIdAndUserId(classId, user.id());

        if (!isAdmin && !isTeacherOwner && !isEnrolled) {
            throw new ForBiddenException("Bạn không có quyền truy cập lớp học này!");
        }

        return mapToClassResponse(entity);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true)
    })
    public ClassResponse createClass(Long teacherId, ClassCreateRequest request) {
        return createClass(teacherId, false, request);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true)
    })
    public ClassResponse createClass(Long teacherId, boolean isAdmin, ClassCreateRequest request) {
        if (teacherId == null) {
            throw new InvalidDataException("Không xác định được danh tính giáo viên từ phiên đăng nhập!");
        }

        Long effectiveTeacherId = teacherId;
        if (isAdmin && request.getTeacherId() != null) {
            effectiveTeacherId = request.getTeacherId();
        }

        // Đồng bộ hóa nguyên tử (Atomicity) theo từng giáo viên để chống Race Condition khi gửi yêu cầu đồng thời
        Object lock = teacherLocks.computeIfAbsent(effectiveTeacherId, k -> new Object());
        synchronized (lock) {
            if (!isAdmin) {
                // 1. Kiểm tra hạn mức gói dịch vụ từ payment-service qua internal authentication
                TeacherQuotaDTO quota = teacherQuotaClient.getTeacherQuota(effectiveTeacherId);

                if (quota == null || "UNAVAILABLE".equalsIgnoreCase(quota.getStatus()) || quota.getMaxClasses() == null) {
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                            "Không thể xác thực hạn mức gói dịch vụ do dịch vụ thanh toán tạm thời không khả dụng. Vui lòng thử lại sau!");
                }

                long activeCount = classRepository.countByTeacherIdAndStatus(effectiveTeacherId, ClassStatus.ACTIVE)
                        + classRepository.countByTeacherIdAndStatus(effectiveTeacherId, ClassStatus.PENDING_APPROVAL);
                if (activeCount >= quota.getMaxClasses()) {
                    throw new PremiumLimitExceededException(
                            String.format("Bạn đã đạt giới hạn tối đa %d lớp học đang hoạt động của gói %s. Vui lòng nâng cấp gói Giáo Viên (Pro / Advanced / Enterprise) để tạo thêm lớp!",
                                    quota.getMaxClasses(), quota.getPlanName() != null ? quota.getPlanName() : "Starter")
                    );
                }

                // Kiểm tra sĩ số tối đa yêu cầu có vượt hạn mức gói hay không
                Short requestedMaxStudents = request.getMaxStudents() != null ? request.getMaxStudents() : (short) 30;
                if (quota.getMaxStudents() != null && requestedMaxStudents > quota.getMaxStudents()) {
                    throw new PremiumLimitExceededException(
                            String.format("Gói %s của bạn chỉ hỗ trợ tối đa %d học viên mỗi lớp (bạn đang thiết lập %d học viên). Vui lòng nâng cấp gói Giáo viên để mở rộng sĩ số!",
                                    quota.getPlanName() != null ? quota.getPlanName() : "Starter",
                                    quota.getMaxStudents(),
                                    requestedMaxStudents)
                    );
                }
            }

            String joinCode = request.getJoinCode();
            if (joinCode == null || joinCode.trim().isEmpty()) {
                joinCode = generateUniqueJoinCode();
            } else {
                joinCode = joinCode.trim().toUpperCase(Locale.ROOT);
                if (classRepository.existsByJoinCode(joinCode)) {
                    throw new InvalidDataException("Mã tham gia lớp học '" + joinCode + "' đã tồn tại!");
                }
            }

            ClassEntity entity = modelMapper.map(request, ClassEntity.class);
            entity.setTeacherId(effectiveTeacherId);
            entity.setJoinCode(joinCode);
            if (!isAdmin) {
                // Lớp của giáo viên phải được quản trị viên duyệt trước khi học viên tham gia
                entity.setStatus(ClassStatus.PENDING_APPROVAL);
                entity.setPendingSince(OffsetDateTime.now());
            } else if (entity.getStatus() == null) {
                entity.setStatus(ClassStatus.ACTIVE);
            }
            if (entity.getMaxStudents() == null) {
                entity.setMaxStudents((short) 30);
            }
            if (entity.getCefrTarget() == null || entity.getCefrTarget().trim().isEmpty()) {
                entity.setCefrTarget("B1");
            } else {
                entity.setCefrTarget(entity.getCefrTarget().trim().toUpperCase(Locale.ROOT));
            }

            if (request.getCourseId() != null) {
                entity.setCourseId(request.getCourseId());
                entity.setCourseTitle(request.getCourseTitle() != null && !request.getCourseTitle().trim().isEmpty()
                        ? request.getCourseTitle().trim()
                        : getCourseTitle(request.getCourseId()));
            }
            List<Long> courseIds = normalizeCourseIds(request.getCourseIds(), request.getCourseId());
            entity.setLinkedCourseIds(new ArrayList<>(courseIds));
            if (!courseIds.isEmpty() && !courseIds.get(0).equals(entity.getCourseId())) {
                entity.setCourseId(courseIds.get(0));
                entity.setCourseTitle(getCourseTitle(courseIds.get(0)));
            }

            ClassEntity saved = classRepository.save(entity);
            log.info("Đã tạo mới lớp học: ID={}, Name={}, TeacherId={}, JoinCode={}, ByAdmin={}",
                    saved.getId(), saved.getName(), effectiveTeacherId, saved.getJoinCode(), isAdmin);
            ClassResponse response = mapToClassResponse(saved);
            response.setPendingReview(saved.getStatus() == ClassStatus.PENDING_APPROVAL);
            return response;
        }
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true),
            @CacheEvict(value = "classes_detail", key = "#classId")
    })
    public ClassResponse updateClass(Long classId, Long teacherId, boolean isAdmin, ClassUpdateRequest request) {
        ClassEntity entity = getAndVerifyClassOwner(classId, teacherId, isAdmin);

        // Lớp đã duyệt: giáo viên chủ lớp sửa trực tiếp, không cần duyệt lại
        if (isApproved(entity)) clearPending(entity);
        if (!isAdmin && entity.getStatus() == ClassStatus.REJECTED) {
            // Sửa lớp bị từ chối = gửi duyệt lại
            entity.setStatus(ClassStatus.PENDING_APPROVAL);
            entity.setPendingSince(OffsetDateTime.now());
        }
        applyUpdate(entity, request);
        ClassEntity updated = classRepository.save(entity);
        log.info("Đã cập nhật lớp học ID: {} bởi teacherId={}", updated.getId(), teacherId);
        ClassResponse response = mapToClassResponse(updated);
        response.setPendingReview(updated.getStatus() == ClassStatus.PENDING_APPROVAL);
        return response;
    }

    private void applyUpdate(ClassEntity entity, ClassUpdateRequest request) {
        ClassStatus keepStatus = entity.getStatus();
        modelMapper.map(request, entity);
        if (keepStatus == ClassStatus.PENDING_APPROVAL || keepStatus == ClassStatus.REJECTED) {
            // Giáo viên không tự đổi trạng thái khi lớp chưa được duyệt
            entity.setStatus(keepStatus);
        }

        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            entity.setName(request.getName().trim());
        }
        if (request.getCefrTarget() != null && !request.getCefrTarget().trim().isEmpty()) {
            entity.setCefrTarget(request.getCefrTarget().trim().toUpperCase(Locale.ROOT));
        }

        if (request.getCourseId() != null) {
            entity.setCourseId(request.getCourseId());
            if (request.getCourseTitle() != null && !request.getCourseTitle().trim().isEmpty()) {
                entity.setCourseTitle(request.getCourseTitle().trim());
            } else if (entity.getCourseTitle() == null) {
                entity.setCourseTitle(getCourseTitle(request.getCourseId()));
            }
        }
        if (request.getCourseIds() != null) {
            List<Long> courseIds = normalizeCourseIds(request.getCourseIds(), null);
            entity.getLinkedCourseIds().clear();
            entity.getLinkedCourseIds().addAll(courseIds);
            if (courseIds.isEmpty()) {
                entity.setCourseId(null);
                entity.setCourseTitle(null);
            } else if (!courseIds.get(0).equals(entity.getCourseId())) {
                entity.setCourseId(courseIds.get(0));
                entity.setCourseTitle(request.getCourseTitle() != null && !request.getCourseTitle().isBlank()
                        ? request.getCourseTitle().trim()
                        : getCourseTitle(courseIds.get(0)));
            }
        } else if (entity.getCourseId() != null && !entity.getLinkedCourseIds().contains(entity.getCourseId())) {
            // Client cũ chỉ gửi courseId: đưa khóa chính lên đầu danh sách
            entity.getLinkedCourseIds().add(0, entity.getCourseId());
        }

    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true),
            @CacheEvict(value = "classes_detail", key = "#classId"),
            @CacheEvict(value = "class_members", key = "#classId"),
            @CacheEvict(value = "class_assignments", key = "#classId")
    })
    public boolean deleteClass(Long classId, Long teacherId, boolean isAdmin) {
        ClassEntity entity = getAndVerifyClassOwner(classId, teacherId, isAdmin);
        moveToTrash(entity);
        log.info("Đã chuyển lớp học ID: {} vào thùng rác bởi teacherId={}", classId, teacherId);
        return true;
    }

    /** Chuyển lớp vào thùng rác: giữ nguyên học viên, bài tập để khôi phục được. */
    private void moveToTrash(ClassEntity entity) {
        clearPending(entity);
        entity.setDeletedAt(OffsetDateTime.now());
        classRepository.save(entity);
    }

    private ClassEntity getAndVerifyTrashedClassOwner(Long classId, Long teacherId, boolean isAdmin) {
        ClassEntity clazz = classRepository.findInTrashById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học ID " + classId + " trong thùng rác"));
        if (!isAdmin && (clazz.getTeacherId() == null || !clazz.getTeacherId().equals(teacherId))) {
            throw new ForBiddenException("Bạn không phải giáo viên phụ trách lớp học này!");
        }
        return clazz;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassResponse> getTrashedClasses(Long teacherId, boolean isAdmin) {
        List<ClassEntity> trashed = isAdmin
                ? classRepository.findAllInTrash()
                : classRepository.findInTrashByTeacherId(teacherId);
        return trashed.stream().map(this::mapToClassResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true),
            @CacheEvict(value = "classes_detail", key = "#classId"),
            @CacheEvict(value = "class_members", key = "#classId"),
            @CacheEvict(value = "class_assignments", key = "#classId")
    })
    public ClassResponse restoreClass(Long classId, Long teacherId, boolean isAdmin) {
        getAndVerifyTrashedClassOwner(classId, teacherId, isAdmin);
        classRepository.restoreFromTrash(classId);
        ClassEntity restored = classRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học ID: " + classId));
        log.info("Đã khôi phục lớp học ID: {} bởi teacherId={}", classId, teacherId);
        return mapToClassResponse(restored);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true),
            @CacheEvict(value = "classes_detail", key = "#classId"),
            @CacheEvict(value = "class_members", key = "#classId"),
            @CacheEvict(value = "class_assignments", key = "#classId")
    })
    public void deleteClassPermanently(Long classId, Long teacherId, boolean isAdmin) {
        getAndVerifyTrashedClassOwner(classId, teacherId, isAdmin);
        // Bỏ dấu thùng rác để JPA nạp được lớp, rồi xoá hẳn kèm học viên, bài tập như trước đây
        classRepository.restoreFromTrash(classId);
        ClassEntity entity = classRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học ID: " + classId));
        classRepository.delete(entity);
        log.info("Đã xoá vĩnh viễn lớp học ID: {} bởi teacherId={}", classId, teacherId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassResponse> getPendingClassReviews() {
        return classRepository.findPendingReviews().stream().map(this::mapToClassResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public long countPendingClassReviews() {
        return classRepository.countPendingReviews();
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true),
            @CacheEvict(value = "classes_detail", key = "#classId"),
            @CacheEvict(value = "class_members", key = "#classId"),
            @CacheEvict(value = "class_assignments", key = "#classId")
    })
    public ClassResponse approveClassReview(Long classId) {
        ClassEntity entity = classRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học ID: " + classId));
        if (entity.getStatus() == ClassStatus.PENDING_APPROVAL) {
            entity.setStatus(ClassStatus.ACTIVE);
        } else if ("UPDATE".equals(entity.getPendingAction())) {
            applyUpdate(entity, readJson(entity.getPendingChange()));
        } else if ("DELETE".equals(entity.getPendingAction())) {
            ClassResponse response = mapToClassResponse(entity);
            moveToTrash(entity);
            log.info("Quản trị viên duyệt xoá lớp ID {} (chuyển vào thùng rác)", classId);
            return response;
        } else {
            throw new InvalidDataException("Lớp học này không có gì đang chờ duyệt.");
        }
        clearPending(entity);
        entity.setReviewNote(null);
        log.info("Quản trị viên duyệt lớp ID {}", classId);
        return mapToClassResponse(classRepository.save(entity));
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true),
            @CacheEvict(value = "classes_detail", key = "#classId")
    })
    public ClassResponse rejectClassReview(Long classId, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new InvalidDataException("Hãy nhập lý do từ chối để giáo viên biết cần sửa gì.");
        }
        ClassEntity entity = classRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học ID: " + classId));
        if (entity.getStatus() == ClassStatus.PENDING_APPROVAL) {
            entity.setStatus(ClassStatus.REJECTED);
        } else if (entity.getPendingAction() == null) {
            throw new InvalidDataException("Lớp học này không có gì đang chờ duyệt.");
        }
        clearPending(entity);
        entity.setReviewNote(reason.trim());
        return mapToClassResponse(classRepository.save(entity));
    }

    private static boolean isApproved(ClassEntity entity) {
        return entity.getStatus() != ClassStatus.PENDING_APPROVAL && entity.getStatus() != ClassStatus.REJECTED;
    }

    private static void clearPending(ClassEntity entity) {
        entity.setPendingAction(null);
        entity.setPendingChange(null);
        entity.setPendingSince(null);
    }

    private static final ObjectMapper JSON = new ObjectMapper()
            .findAndRegisterModules()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private static String writeJson(ClassUpdateRequest request) {
        try {
            return JSON.writeValueAsString(request);
        } catch (Exception e) {
            throw new InvalidDataException("Không lưu được nội dung sửa lớp học.");
        }
    }

    private static ClassUpdateRequest readJson(String json) {
        try {
            return JSON.readValue(json, ClassUpdateRequest.class);
        } catch (Exception e) {
            throw new InvalidDataException("Nội dung sửa lớp học đang chờ duyệt bị hỏng, hãy từ chối và nhờ giáo viên gửi lại.");
        }
    }

    // Không cache: có kiểm tra quyền + điểm TB/tiến độ thay đổi theo mỗi lần nộp/chấm bài
    @Override
    @Transactional(readOnly = true)
    public List<ClassMemberResponse> getClassMembers(Long classId, AuthenticatedUser user) {
        ClassEntity clazz = classRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học với ID: " + classId));

        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.role());
        boolean isTeacherOwner = clazz.getTeacherId() != null && clazz.getTeacherId().equals(user.id());
        boolean isEnrolled = classMemberRepository.existsByClassIdAndUserId(classId, user.id());

        if (!isAdmin && !isTeacherOwner && !isEnrolled) {
            throw new ForBiddenException("Bạn không có quyền xem thành viên của lớp học này!");
        }

        List<ClassMember> members = classMemberRepository.findByClassIdOrderByJoinedAtDesc(classId);
        long totalAssignments = assignmentRepository.countByClassId(classId);
        Map<Long, List<AssignmentSubmission>> submissionsByStudent = assignmentSubmissionRepository.findByClassId(classId)
                .stream()
                .collect(Collectors.groupingBy(AssignmentSubmission::getStudentId));

        return members.stream().map(member -> {
            ClassMemberResponse response = mapToMemberResponse(member);
            applyLearningStats(response, submissionsByStudent.getOrDefault(member.getUserId(), List.of()), totalAssignments);
            return response;
        }).collect(Collectors.toList());
    }

    private void applyLearningStats(ClassMemberResponse response, List<AssignmentSubmission> submissions, long totalAssignments) {
        List<BigDecimal> gradedScores = submissions.stream()
                .filter(s -> s.getStatus() == SubmissionStatus.GRADED && s.getScore() != null)
                .map(AssignmentSubmission::getScore)
                .toList();
        response.setAvgScore(gradedScores.isEmpty()
                ? null
                : gradedScores.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(gradedScores.size()), 1, RoundingMode.HALF_UP));

        long submittedCount = submissions.stream()
                .filter(s -> s.getStatus() == SubmissionStatus.SUBMITTED || s.getStatus() == SubmissionStatus.GRADED)
                .count();
        response.setProgress(totalAssignments == 0 ? 0 : (int) Math.round(submittedCount * 100.0 / totalAssignments));

        response.setLastSeen(submissions.stream()
                .map(AssignmentSubmission::getSubmittedAt)
                .filter(java.util.Objects::nonNull)
                .max(OffsetDateTime::compareTo)
                .map(OffsetDateTime::toString)
                .orElse(null));
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true),
            @CacheEvict(value = "classes_detail", key = "#classId"),
            @CacheEvict(value = "class_members", key = "#classId")
    })
    public ClassMemberResponse addMemberToClass(Long classId, Long teacherId, boolean isAdmin, ClassMemberAddRequest request) {
        ClassEntity clazz = getAndVerifyClassOwner(classId, teacherId, isAdmin);

        Object lock = classCapacityLocks.computeIfAbsent(classId, k -> new Object());
        synchronized (lock) {
            if (classMemberRepository.existsByClassIdAndUserId(classId, request.getUserId())) {
                throw new InvalidDataException("Học viên với ID " + request.getUserId() + " đã có trong lớp này!");
            }

            long currentCount = classMemberRepository.countByClassId(classId);
            if (clazz.getMaxStudents() != null && currentCount >= clazz.getMaxStudents()) {
                throw new InvalidDataException("Lớp học đã đạt sĩ số tối đa (" + clazz.getMaxStudents() + " học viên)!");
            }

            // Kiểm tra trần sĩ số theo gói dịch vụ của giáo viên chủ nhiệm
            if (clazz.getTeacherId() != null) {
                TeacherQuotaDTO quota = teacherQuotaClient.getTeacherQuota(clazz.getTeacherId());
                if (quota != null && quota.getMaxStudents() != null && currentCount >= quota.getMaxStudents()) {
                    throw new PremiumLimitExceededException(
                            String.format("Lớp học đã đạt giới hạn tối đa %d học viên cho phép theo gói %s của giáo viên. Vui lòng nâng cấp gói để tiếp tục nhận học viên!",
                                    quota.getMaxStudents(), quota.getPlanName() != null ? quota.getPlanName() : "Starter")
                    );
                }
            }

            ClassMember member = modelMapper.map(request, ClassMember.class);
            member.setClassId(classId);
            member.setClazz(clazz);
            if (member.getRole() == null) {
                member.setRole(ClassMemberRole.STUDENT);
            }
            if (member.getStatus() == null) {
                member.setStatus(ClassMemberStatus.ACTIVE);
            }
            member.setJoinedAt(OffsetDateTime.now());

            ClassMember saved = classMemberRepository.save(member);
            log.info("Đã thêm thành viên ID={} vào lớp ID={}", request.getUserId(), classId);
            return mapToMemberResponse(saved);
        }
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true),
            @CacheEvict(value = "classes_detail", key = "#classId"),
            @CacheEvict(value = "class_members", key = "#classId")
    })
    public void removeMemberFromClass(Long classId, Long userId, Long teacherId, boolean isAdmin) {
        getAndVerifyClassOwner(classId, teacherId, isAdmin);

        if (!classMemberRepository.existsByClassIdAndUserId(classId, userId)) {
            throw new ResourceNotFoundException("Không tìm thấy thành viên trong lớp học này!");
        }
        classMemberRepository.deleteByClassIdAndUserId(classId, userId);
        log.info("Đã xóa thành viên ID={} khỏi lớp ID={}", userId, classId);
    }

    // Không cache: số bài nộp/đã chấm và bài nộp của học viên thay đổi liên tục, kèm kiểm tra quyền
    @Override
    @Transactional(readOnly = true)
    public List<AssignmentResponse> getClassAssignments(Long classId, AuthenticatedUser user) {
        ClassEntity clazz = classRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học với ID: " + classId));

        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.role());
        boolean isTeacherOwner = clazz.getTeacherId() != null && clazz.getTeacherId().equals(user.id());
        boolean isEnrolled = classMemberRepository.existsByClassIdAndUserId(classId, user.id());

        if (!isAdmin && !isTeacherOwner && !isEnrolled) {
            throw new ForBiddenException("Bạn không có quyền xem bài tập của lớp học này!");
        }

        List<Assignment> assignments = assignmentRepository.findByClassIdOrderByIdDesc(classId);
        List<AssignmentResponse> responses = assignments.stream().map(this::mapToAssignmentResponse).collect(Collectors.toList());

        if (!isAdmin && !isTeacherOwner) {
            Map<Long, AssignmentSubmission> mine = assignmentSubmissionRepository
                    .findByClassIdAndStudentId(classId, user.id())
                    .stream()
                    .collect(Collectors.toMap(s -> s.getAssignment().getId(), s -> s, (a, b) -> a));
            responses.forEach(r -> {
                AssignmentSubmission s = mine.get(r.getId());
                if (s != null) {
                    r.setMySubmission(toSubmissionResponse(s, false));
                }
            });
        }
        return responses;
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true),
            @CacheEvict(value = "classes_detail", key = "#classId"),
            @CacheEvict(value = "class_assignments", key = "#classId")
    })
    public AssignmentResponse createAssignment(Long classId, Long teacherId, boolean isAdmin, AssignmentCreateRequest request) {
        // Chỉ giáo viên phụ trách lớp được giao bài; quản trị viên không giao bài thay giáo viên
        ClassEntity clazz = getAndVerifyClassOwner(classId, teacherId, false);

        if (request.getDueDate() != null && request.getDueDate().isBefore(OffsetDateTime.now())) {
            throw new InvalidDataException("Hạn nộp bài phải ở thời điểm trong tương lai!");
        }

        Assignment assignment = modelMapper.map(request, Assignment.class);
        assignment.setClazz(clazz);
        assignment.setTeacherId(clazz.getTeacherId() != null ? clazz.getTeacherId() : teacherId);
        assignment.setReferenceId(request.getReferenceId());
        assignment.setReferenceTitle(request.getReferenceTitle());
        assignment.setAttachmentUrl(request.getAttachmentUrl());
        assignment.setAttachmentName(request.getAttachmentName());
        if (assignment.getPassingScore() == null) {
            assignment.setPassingScore(BigDecimal.valueOf(5.0));
        }
        if (assignment.getIsGraded() == null) {
            assignment.setIsGraded(true);
        }
        assignment.setAllowRetake(Boolean.TRUE.equals(request.getAllowRetake()));

        Assignment saved = assignmentRepository.save(assignment);
        log.info("Đã giao bài tập mới ID={} cho lớp ID={} bởi teacherId={}", saved.getId(), classId, teacherId);

        // Phát sự kiện Bài tập mới tới tất cả học viên trong lớp qua notification-service (Async)
        try {
            String teacherName = getTeacherName(saved.getTeacherId());
            List<ClassMember> members = classMemberRepository.findByClassIdOrderByJoinedAtDesc(classId);
            for (ClassMember m : members) {
                if (m.getRole() == ClassMemberRole.STUDENT && m.getUserId() != null) {
                    notificationProducerClient.sendHomeworkAssigned(
                            m.getUserId(),
                            saved.getTitle(),
                            clazz.getName(),
                            teacherName,
                            saved.getDueDate()
                    );
                }
            }
        } catch (Exception e) {
            log.warn("Không thể phát notification bài tập mới: {}", e.getMessage());
        }

        return mapToAssignmentResponse(saved);
    }

    @Override
    @Transactional
    public AssignmentSubmissionResponse submitAssignment(Long assignmentId, Long studentId, AssignmentSubmitRequest request) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài tập với ID: " + assignmentId));

        Long classId = assignment.getClazz().getId();
        boolean isMember = classMemberRepository.existsByClassIdAndUserId(classId, studentId);
        if (!isMember) {
            throw new ForBiddenException("Bạn không phải thành viên của lớp học này!");
        }

        // Kiểm tra giới hạn thời gian nộp bài (due_date) - Tự động khóa nếu quá hạn
        OffsetDateTime now = OffsetDateTime.now();
        if (assignment.getDueDate() != null && now.isAfter(assignment.getDueDate())) {
            throw new InvalidDataException("Bài tập này đã hết hạn nộp bài vào lúc " + assignment.getDueDate() + ". Hệ thống đã tự động khóa nộp bài!");
        }

        AssignmentSubmission submission = assignmentSubmissionRepository
                .findByAssignmentIdAndStudentId(assignmentId, studentId)
                .orElseGet(() -> AssignmentSubmission.builder()
                        .assignment(assignment)
                        .studentId(studentId)
                        .build());

        boolean alreadySubmitted = submission.getId() != null
                && submission.getStatus() != null
                && submission.getStatus() != SubmissionStatus.NOT_SUBMITTED;
        if (alreadySubmitted && !Boolean.TRUE.equals(assignment.getAllowRetake())) {
            throw new InvalidDataException("Bài tập này không cho phép làm lại, bạn đã nộp bài rồi!");
        }
        if (alreadySubmitted) {
            // Làm lại: bỏ kết quả chấm của lần trước, lần nộp mới được chấm lại
            submission.setFeedbackText(null);
            submission.setGradedBy(null);
            submission.setGradedAt(null);
        }

        boolean hasText = request.getSubmissionText() != null && !request.getSubmissionText().isBlank();
        boolean hasFile = request.getAttachmentUrl() != null && !request.getAttachmentUrl().isBlank();
        if (!hasText && !hasFile && request.getReferenceResultId() == null && request.getScore() == null) {
            throw new InvalidDataException("Bài nộp đang trống, vui lòng nhập nội dung hoặc đính kèm file bài làm!");
        }
        if (hasFile && !request.getAttachmentUrl().trim().toLowerCase(Locale.ROOT).startsWith("http")) {
            throw new InvalidDataException("Đường dẫn file bài làm không hợp lệ!");
        }

        submission.setReferenceResultId(request.getReferenceResultId());
        submission.setSubmittedAt(now);
        submission.setIsLate(false);
        submission.setSubmissionText(hasText ? request.getSubmissionText().trim() : null);
        submission.setAttachmentUrl(hasFile ? request.getAttachmentUrl().trim() : null);
        submission.setAttachmentName(hasFile ? request.getAttachmentName() : null);
        // Bài giao từ kho học liệu hệ thống (đề thi, bài đọc, bài nghe…) đã được hệ thống chấm khi học viên làm:
        // lưu luôn điểm và chuyển "Đã chấm", giáo viên không phải chấm tay. Bài tự luận / tải file vẫn chờ giáo viên chấm.
        boolean systemGraded = assignment.getReferenceId() != null && request.getScore() != null;
        if (systemGraded) {
            BigDecimal score = request.getScore().max(BigDecimal.ZERO).min(BigDecimal.TEN);
            submission.setScore(score);
            submission.setStatus(SubmissionStatus.GRADED);
            submission.setGradedBy(null);
            submission.setGradedAt(now);
        } else {
            submission.setScore(request.getScore());
            submission.setStatus(SubmissionStatus.SUBMITTED);
        }

        AssignmentSubmission saved = assignmentSubmissionRepository.save(submission);
        log.info("Học viên ID={} nộp bài tập ID={} thành công (score={})", studentId, assignmentId, saved.getScore());
        return mapToSubmissionResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AssignmentSubmissionResponse> getAssignmentSubmissions(Long assignmentId, Long teacherId, boolean isAdmin) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài tập với ID: " + assignmentId));

        getAndVerifyClassOwner(assignment.getClazz().getId(), teacherId, isAdmin);

        List<AssignmentSubmission> submissions = assignmentSubmissionRepository.findByAssignmentId(assignmentId);
        return submissions.stream().map(this::mapToSubmissionResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public AssignmentSubmissionResponse getStudentSubmission(Long assignmentId, Long studentId) {
        return assignmentSubmissionRepository.findByAssignmentIdAndStudentId(assignmentId, studentId)
                .map(this::mapToSubmissionResponse)
                .orElse(null);
    }

    @Override
    @Transactional
    public AssignmentSubmissionResponse gradeSubmission(Long submissionId, Long teacherId, boolean isAdmin, AssignmentGradeRequest request) {
        AssignmentSubmission submission = assignmentSubmissionRepository.findById(submissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài nộp với ID: " + submissionId));

        getAndVerifyClassOwner(submission.getAssignment().getClazz().getId(), teacherId, isAdmin);

        submission.setScore(request.getScore());
        if (request.getFeedbackText() != null) {
            submission.setFeedbackText(request.getFeedbackText());
        }
        submission.setGradedBy(teacherId);
        submission.setGradedAt(OffsetDateTime.now());
        submission.setStatus(SubmissionStatus.GRADED);

        AssignmentSubmission saved = assignmentSubmissionRepository.save(submission);
        log.info("Đã chấm điểm bài nộp ID={}: score={} bởi teacherId={}", saved.getId(), saved.getScore(), teacherId);

        // Phát sự kiện Nhận xét/Chấm điểm bài nộp tới học viên qua notification-service (Async)
        if (saved.getStudentId() != null) {
            notificationProducerClient.sendTeacherFeedback(
                    saved.getStudentId(),
                    submission.getAssignment() != null ? submission.getAssignment().getTitle() : "Bài tập",
                    getTeacherName(teacherId),
                    saved.getScore(),
                    saved.getFeedbackText()
            );
        }

        return mapToSubmissionResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public TeacherQuotaStatusResponse getTeacherQuotaStatus(Long teacherId) {
        TeacherQuotaDTO quota = teacherQuotaClient.getTeacherQuota(teacherId);
        long activeClasses = (teacherId != null)
                ? classRepository.countByTeacherIdAndStatus(teacherId, ClassStatus.ACTIVE)
                : 0;

        if (quota == null || "UNAVAILABLE".equalsIgnoreCase(quota.getStatus())) {
            return TeacherQuotaStatusResponse.builder()
                    .teacherId(teacherId)
                    .planId(null)
                    .planCode("UNKNOWN")
                    .planName("Không xác định (Dịch vụ thanh toán tạm thời không khả dụng)")
                    .isPremium(false)
                    .status("UNAVAILABLE")
                    .activeClasses(activeClasses)
                    .maxClasses(null)
                    .canCreateMoreClasses(false)
                    .maxStudentsPerClass(null)
                    .maxStudents(null)
                    .aiQuotaMonthly(null)
                    .build();
        }

        int maxClasses = (quota.getMaxClasses() != null) ? quota.getMaxClasses() : 3;
        boolean canCreateMore = activeClasses < maxClasses;

        return TeacherQuotaStatusResponse.builder()
                .teacherId(teacherId)
                .planId(quota.getPlanId() != null ? quota.getPlanId() : 1)
                .planCode(quota.getPlanCode() != null ? quota.getPlanCode() : "STARTER")
                .planName(quota.getPlanName() != null ? quota.getPlanName() : "Gói Khởi Đầu (Starter)")
                .isPremium(Boolean.TRUE.equals(quota.getIsPremium()))
                .status(quota.getStatus() != null ? quota.getStatus() : "ACTIVE")
                .currentPeriodStart(quota.getCurrentPeriodStart())
                .currentPeriodEnd(quota.getCurrentPeriodEnd())
                .cancelAtPeriodEnd(Boolean.TRUE.equals(quota.getCancelAtPeriodEnd()))
                .autoRenew(Boolean.TRUE.equals(quota.getAutoRenew()))
                .activeClasses(activeClasses)
                .maxClasses(maxClasses)
                .canCreateMoreClasses(canCreateMore)
                .maxStudentsPerClass(quota.getMaxStudents() != null ? quota.getMaxStudents() : 30)
                .maxStudents(quota.getMaxStudents() != null ? quota.getMaxStudents() : 30)
                .aiQuotaMonthly(quota.getAiQuotaMonthly() != null ? quota.getAiQuotaMonthly() : 50)
                .build();
    }

    @Override
    @Transactional
    // Học viên vào lớp bằng mã: sĩ số đổi nên phải xoá cache danh sách/chi tiết/thành viên (không biết trước classId)
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true),
            @CacheEvict(value = "classes_detail", allEntries = true),
            @CacheEvict(value = "class_members", allEntries = true)
    })
    public ClassResponse joinClassByCode(Long studentId, ClassJoinRequest request) {
        String code = request.getJoinCode() != null ? request.getJoinCode().trim() : "";
        ClassEntity clazz = classRepository.findByJoinCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học với mã: " + code));
        if (clazz.getStatus() == ClassStatus.PENDING_APPROVAL || clazz.getStatus() == ClassStatus.REJECTED) {
            throw new InvalidDataException("Lớp học này đang chờ quản trị viên duyệt, chưa thể tham gia.");
        }

        Object lock = classCapacityLocks.computeIfAbsent(clazz.getId(), k -> new Object());
        synchronized (lock) {
            // 1. Kiểm tra nếu học viên đã có trong lớp
            if (classMemberRepository.existsByClassIdAndUserId(clazz.getId(), studentId)) {
                throw new InvalidDataException("Bạn đã tham gia lớp học này rồi!");
            }

            // 2. Kiểm tra sĩ số tối đa của lớp học
            long currentCount = classMemberRepository.countByClassId(clazz.getId());
            int maxCapacity = clazz.getMaxStudents() != null ? clazz.getMaxStudents() : 40;
            if (currentCount >= maxCapacity) {
                throw new InvalidDataException("Lớp học đã đạt sĩ số tối đa (" + maxCapacity + " học viên)!");
            }

            // 3. Kiểm tra giới hạn gói học viên (Free vs Premium)
            // Lấy trạng thái gói thật từ auth-service (cờ isPremium do ứng dụng gửi lên có thể sai hoặc bị sửa)
            boolean isStudentPremium = authServiceClient.hasActivePremium(studentId);
            if (!isStudentPremium) {
                long joinedClassesCount = classMemberRepository.countActiveClassesByUserId(studentId);
                if (joinedClassesCount >= 3) {
                    throw new PremiumLimitExceededException(
                            "Bạn đã tham gia tối đa 3 lớp học của gói Học viên Miễn phí (Free). " +
                            "Vui lòng nâng cấp gói Học viên Premium để tham gia không giới hạn lớp học!"
                    );
                }
            }

            // 4. Thêm học viên vào lớp
            ClassMember member = ClassMember.builder()
                    .classId(clazz.getId())
                    .userId(studentId)
                    .role(ClassMemberRole.STUDENT)
                    .status(ClassMemberStatus.ACTIVE)
                    .joinedAt(OffsetDateTime.now())
                    .build();
            classMemberRepository.save(member);

            log.info("Học viên userId={} đã tham gia lớp học ID={} ('{}') qua mã={}",
                    studentId, clazz.getId(), clazz.getName(), code);

            return mapToClassResponse(clazz);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassResponse> getStudentJoinedClasses(Long studentId) {
        if (studentId == null) {
            return java.util.Collections.emptyList();
        }
        List<ClassMember> memberships = classMemberRepository.findByUserIdOrderByJoinedAtDesc(studentId);
        List<Long> classIds = memberships.stream().map(ClassMember::getClassId).toList();
        if (classIds.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        List<ClassEntity> classes = classRepository.findAllById(classIds);
        return classes.stream().map(this::mapToClassResponse).collect(Collectors.toList());
    }

    private ClassEntity getAndVerifyClassOwner(Long classId, Long teacherId, boolean isAdmin) {
        ClassEntity clazz = classRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học với ID: " + classId));

        if (!isAdmin && (clazz.getTeacherId() == null || !clazz.getTeacherId().equals(teacherId))) {
            throw new ForBiddenException("Bạn không phải giáo viên phụ trách lớp học này!");
        }
        return clazz;
    }

    private ClassResponse mapToClassResponse(ClassEntity entity) {
        ClassResponse response = modelMapper.map(entity, ClassResponse.class);
        response.setStudentCount(classMemberRepository.countByClassId(entity.getId()));
        response.setAssignmentCount(assignmentRepository.countByClassId(entity.getId()));
        response.setTeacherName(getTeacherName(entity.getTeacherId()));
        if (response.getCourseTitle() == null && response.getCourseId() != null) {
            response.setCourseTitle(getCourseTitle(response.getCourseId()));
        }
        List<Long> courseIds = new ArrayList<>(entity.getLinkedCourseIds() == null ? List.of() : entity.getLinkedCourseIds());
        if (courseIds.isEmpty() && entity.getCourseId() != null) {
            courseIds.add(entity.getCourseId());
        }
        response.setCourseIds(courseIds);
        response.setRequestedChanges(null);
        if (entity.getPendingChange() != null) {
            try {
                response.setRequestedChanges(JSON.readValue(entity.getPendingChange(), new TypeReference<java.util.Map<String, Object>>() {}));
            } catch (Exception ignored) {
                // nội dung hỏng: quản trị viên vẫn thấy yêu cầu và có thể từ chối
            }
        }
        return response;
    }

    private ClassMemberResponse mapToMemberResponse(ClassMember member) {
        ClassMemberResponse response = modelMapper.map(member, ClassMemberResponse.class);
        enrichMemberInfo(response, member.getUserId());
        return response;
    }

    private AssignmentResponse mapToAssignmentResponse(Assignment assignment) {
        AssignmentResponse response = modelMapper.map(assignment, AssignmentResponse.class);
        if (assignment.getClazz() != null) {
            response.setClassId(assignment.getClazz().getId());
        }
        response.setReferenceId(assignment.getReferenceId());
        response.setReferenceTitle(assignment.getReferenceTitle());
        response.setAttachmentUrl(assignment.getAttachmentUrl());
        response.setAttachmentName(assignment.getAttachmentName());
        response.setSubmissionCount(assignmentSubmissionRepository.countByAssignmentId(assignment.getId()));
        response.setGradedCount(assignmentSubmissionRepository.countByAssignmentIdAndStatus(assignment.getId(), SubmissionStatus.GRADED));
        return response;
    }

    private String getTeacherName(Long teacherId) {
        if (teacherId == null) {
            return "Chưa phân công";
        }
        AuthServiceClient.UserInfoDTO info = authServiceClient.getUserInfo(teacherId);
        if (info != null && info.fullName() != null && !info.fullName().isBlank()) {
            return info.fullName();
        }
        return "Giáo viên #" + teacherId;
    }

    /** Bỏ id rỗng/trùng, giữ thứ tự chọn; danh sách trống thì dùng courseId đơn lẻ (client cũ). */
    private static List<Long> normalizeCourseIds(List<Long> courseIds, Long fallbackCourseId) {
        java.util.LinkedHashSet<Long> ids = new java.util.LinkedHashSet<>();
        if (courseIds != null) {
            courseIds.stream().filter(id -> id != null && id > 0).forEach(ids::add);
        }
        if (ids.isEmpty() && fallbackCourseId != null && fallbackCourseId > 0) {
            ids.add(fallbackCourseId);
        }
        return new ArrayList<>(ids);
    }

    private String getCourseTitle(Long courseId) {
        // Tên khoá học thật được client gửi kèm khi gán; không đoán tên theo id
        return courseId == null ? null : "Khóa học #" + courseId;
    }

    private void enrichMemberInfo(ClassMemberResponse response, Long userId) {
        AuthServiceClient.UserInfoDTO info = authServiceClient.getUserInfo(userId);
        if (info != null) {
            response.setUserName(info.fullName() != null && !info.fullName().isBlank() ? info.fullName() : "Học viên #" + userId);
            response.setUserEmail(info.email() != null && !info.email().isBlank() ? info.email() : null);
            response.setUserAvatar(info.avatarUrl());
        } else {
            // Không tìm thấy tài khoản (đã bị xoá hoặc auth-service không phản hồi): ghi rõ, không bịa thông tin
            response.setUserName("Tài khoản #" + userId + " (không tìm thấy)");
            response.setUserEmail(null);
            response.setUserAvatar(null);
        }
    }

    private String generateUniqueJoinCode() {
        String code;
        int attempts = 0;
        do {
            StringBuilder sb = new StringBuilder(6);
            for (int i = 0; i < 6; i++) {
                sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            }
            code = sb.toString();
            attempts++;
            if (attempts > 50) {
                code = "CLS" + System.currentTimeMillis() % 100000;
                break;
            }
        } while (classRepository.existsByJoinCode(code));
        return code;
    }

    private AssignmentSubmissionResponse mapToSubmissionResponse(AssignmentSubmission s) {
        return toSubmissionResponse(s, true);
    }

    private AssignmentSubmissionResponse toSubmissionResponse(AssignmentSubmission s, boolean withStudentInfo) {
        AssignmentSubmissionResponse res = modelMapper.map(s, AssignmentSubmissionResponse.class);
        if (s.getAssignment() != null) {
            res.setAssignmentId(s.getAssignment().getId());
            res.setAssignmentTitle(s.getAssignment().getTitle());
        }

        Long sid = s.getStudentId();
        if (withStudentInfo && sid != null) {
            AuthServiceClient.UserInfoDTO info = authServiceClient.getUserInfo(sid);
            if (info != null) {
                res.setStudentName(info.fullName() != null && !info.fullName().isBlank() ? info.fullName() : "Học viên #" + sid);
                res.setStudentEmail(info.email() != null && !info.email().isBlank() ? info.email() : null);
            } else {
                res.setStudentName("Tài khoản #" + sid + " (không tìm thấy)");
            }
        }
        return res;
    }
}
