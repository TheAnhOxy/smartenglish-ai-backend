package com.englishsmart.teacher.service.impl;

import com.englishsmart.teacher.dto.request.AssignmentCreateRequest;
import com.englishsmart.teacher.dto.request.AssignmentGradeRequest;
import com.englishsmart.teacher.dto.request.AssignmentSubmitRequest;
import com.englishsmart.teacher.dto.request.ClassCreateRequest;
import com.englishsmart.teacher.dto.request.ClassMemberAddRequest;
import com.englishsmart.teacher.dto.request.ClassUpdateRequest;
import com.englishsmart.teacher.dto.response.AssignmentResponse;
import com.englishsmart.teacher.dto.response.AssignmentSubmissionResponse;
import com.englishsmart.teacher.dto.response.ClassMemberResponse;
import com.englishsmart.teacher.dto.response.ClassResponse;
import com.englishsmart.teacher.entity.Assignment;
import com.englishsmart.teacher.entity.AssignmentSubmission;
import com.englishsmart.teacher.entity.ClassEntity;
import com.englishsmart.teacher.entity.ClassMember;
import com.englishsmart.teacher.enums.ClassMemberRole;
import com.englishsmart.teacher.enums.ClassMemberStatus;
import com.englishsmart.teacher.dto.response.TeacherQuotaDTO;
import com.englishsmart.teacher.dto.response.TeacherQuotaStatusResponse;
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
import com.englishsmart.teacher.service.ClassService;
import com.englishsmart.teacher.service.client.TeacherQuotaClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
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
    private final com.englishsmart.teacher.client.NotificationProducerClient notificationProducerClient;

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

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

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "classes_detail", key = "#classId")
    public ClassResponse getClassById(Long classId) {
        ClassEntity entity = classRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học với ID: " + classId));
        return mapToClassResponse(entity);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true)
    })
    public ClassResponse createClass(ClassCreateRequest request) {
        // 1. Kiểm tra hạn mức gói dịch vụ Premium của giáo viên
        if (request.getTeacherId() != null) {
            TeacherQuotaDTO quota = teacherQuotaClient.getTeacherQuota(request.getTeacherId());
            if (quota != null && quota.getMaxClasses() != null) {
                long activeCount = classRepository.countByTeacherIdAndStatus(request.getTeacherId(), ClassStatus.ACTIVE);
                if (activeCount >= quota.getMaxClasses()) {
                    throw new PremiumLimitExceededException(
                            String.format("Bạn đã đạt giới hạn tối đa %d lớp học đang hoạt động của gói %s. Vui lòng nâng cấp gói Giáo Viên (Pro / Advanced / Enterprise) để tạo thêm lớp!",
                                    quota.getMaxClasses(), quota.getPlanName() != null ? quota.getPlanName() : "Starter")
                    );
                }
            }

            // Kiểm tra sĩ số tối đa yêu cầu có vượt hạn mức gói hay không
            Short requestedMaxStudents = request.getMaxStudents() != null ? request.getMaxStudents() : (short) 30;
            if (quota != null && quota.getMaxStudents() != null && requestedMaxStudents > quota.getMaxStudents()) {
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
        entity.setJoinCode(joinCode);
        if (entity.getStatus() == null) {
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

        ClassEntity saved = classRepository.save(entity);
        log.info("Đã tạo mới lớp học: ID={}, Name={}, JoinCode={}", saved.getId(), saved.getName(), saved.getJoinCode());
        return mapToClassResponse(saved);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true),
            @CacheEvict(value = "classes_detail", key = "#classId")
    })
    public ClassResponse updateClass(Long classId, ClassUpdateRequest request) {
        ClassEntity entity = classRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học với ID: " + classId));

        modelMapper.map(request, entity);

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

        ClassEntity updated = classRepository.save(entity);
        log.info("Đã cập nhật lớp học ID: {}", updated.getId());
        return mapToClassResponse(updated);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true),
            @CacheEvict(value = "classes_detail", key = "#classId"),
            @CacheEvict(value = "class_members", key = "#classId"),
            @CacheEvict(value = "class_assignments", key = "#classId")
    })
    public void deleteClass(Long classId) {
        ClassEntity entity = classRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học với ID: " + classId));
        classRepository.delete(entity);
        log.info("Đã xóa thành công lớp học ID: {}", classId);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "class_members", key = "#classId")
    public List<ClassMemberResponse> getClassMembers(Long classId) {
        if (!classRepository.existsById(classId)) {
            throw new ResourceNotFoundException("Không tìm thấy lớp học với ID: " + classId);
        }
        List<ClassMember> members = classMemberRepository.findByClassIdOrderByJoinedAtDesc(classId);
        return members.stream().map(this::mapToMemberResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true),
            @CacheEvict(value = "classes_detail", key = "#classId"),
            @CacheEvict(value = "class_members", key = "#classId")
    })
    public ClassMemberResponse addMemberToClass(Long classId, ClassMemberAddRequest request) {
        ClassEntity clazz = classRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học với ID: " + classId));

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

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true),
            @CacheEvict(value = "classes_detail", key = "#classId"),
            @CacheEvict(value = "class_members", key = "#classId")
    })
    public void removeMemberFromClass(Long classId, Long userId) {
        if (!classMemberRepository.existsByClassIdAndUserId(classId, userId)) {
            throw new ResourceNotFoundException("Không tìm thấy thành viên trong lớp học này!");
        }
        classMemberRepository.deleteByClassIdAndUserId(classId, userId);
        log.info("Đã xóa thành viên ID={} khỏi lớp ID={}", userId, classId);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "class_assignments", key = "#classId")
    public List<AssignmentResponse> getClassAssignments(Long classId) {
        if (!classRepository.existsById(classId)) {
            throw new ResourceNotFoundException("Không tìm thấy lớp học với ID: " + classId);
        }
        List<Assignment> assignments = assignmentRepository.findByClassIdOrderByIdDesc(classId);
        return assignments.stream().map(this::mapToAssignmentResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "classes_list", allEntries = true),
            @CacheEvict(value = "classes_detail", key = "#classId"),
            @CacheEvict(value = "class_assignments", key = "#classId")
    })
    public AssignmentResponse createAssignment(Long classId, Long teacherId, AssignmentCreateRequest request) {
        ClassEntity clazz = classRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học với ID: " + classId));

        // Phân quyền chặt chẽ: Chỉ giáo viên phụ trách lớp học mới được quyền giao bài tập vào lớp
        if (teacherId != null && clazz.getTeacherId() != null && !clazz.getTeacherId().equals(teacherId)) {
            throw new ForBiddenException("Bạn không phải giáo viên phụ trách lớp học này! Không có quyền giao bài tập.");
        }

        Assignment assignment = modelMapper.map(request, Assignment.class);
        assignment.setClazz(clazz);
        assignment.setTeacherId(teacherId);
        if (assignment.getPassingScore() == null) {
            assignment.setPassingScore(BigDecimal.valueOf(5.0));
        }
        if (assignment.getIsGraded() == null) {
            assignment.setIsGraded(true);
        }

        Assignment saved = assignmentRepository.save(assignment);
        log.info("Đã giao bài tập mới ID={} cho lớp ID={}", saved.getId(), classId);

        // Phát sự kiện Bài tập mới tới tất cả học viên trong lớp qua notification-service (Async)
        try {
            List<ClassMember> members = classMemberRepository.findByClassIdOrderByJoinedAtDesc(classId);
            for (ClassMember m : members) {
                if (m.getRole() == ClassMemberRole.STUDENT && m.getUserId() != null) {
                    notificationProducerClient.sendHomeworkAssigned(
                            m.getUserId(),
                            saved.getTitle(),
                            clazz.getName(),
                            "Giáo viên",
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
    public AssignmentSubmissionResponse submitAssignment(Long assignmentId, AssignmentSubmitRequest request) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài tập với ID: " + assignmentId));

        // 1. Kiểm tra học viên có thuộc lớp học được giao bài hay không
        Long classId = assignment.getClazz().getId();
        boolean isMember = classMemberRepository.existsByClassIdAndUserId(classId, request.getStudentId());
        if (!isMember) {
            throw new ForBiddenException("Học viên ID=" + request.getStudentId() + " không phải thành viên của lớp học này!");
        }

        // 2. Kiểm tra giới hạn thời gian nộp bài (due_date) - Tự động khóa nếu quá hạn
        OffsetDateTime now = OffsetDateTime.now();
        if (assignment.getDueDate() != null && now.isAfter(assignment.getDueDate())) {
            throw new InvalidDataException("Bài tập này đã hết hạn nộp bài vào lúc " + assignment.getDueDate() + ". Hệ thống đã tự động khóa nộp bài!");
        }

        // 3. Tìm hoặc khởi tạo bản ghi nộp bài
        AssignmentSubmission submission = assignmentSubmissionRepository
                .findByAssignmentIdAndStudentId(assignmentId, request.getStudentId())
                .orElseGet(() -> AssignmentSubmission.builder()
                        .assignment(assignment)
                        .studentId(request.getStudentId())
                        .build());

        if (submission.getStatus() == SubmissionStatus.GRADED) {
            throw new InvalidDataException("Bài làm đã được chấm điểm, không thể nộp lại!");
        }

        submission.setReferenceResultId(request.getReferenceResultId());
        submission.setSubmittedAt(now);
        submission.setIsLate(false);
        if (request.getSubmissionText() != null && !request.getSubmissionText().isBlank()) {
            submission.setFeedbackText(request.getSubmissionText());
        }

        // Nếu có điểm số gửi kèm (tự động chấm điểm)
        if (request.getScore() != null) {
            submission.setScore(request.getScore());
            submission.setStatus(SubmissionStatus.GRADED);
            submission.setGradedAt(now);
        } else {
            submission.setStatus(SubmissionStatus.SUBMITTED);
        }

        AssignmentSubmission saved = assignmentSubmissionRepository.save(submission);
        log.info("Học viên ID={} nộp bài tập ID={} thành công (score={})", request.getStudentId(), assignmentId, saved.getScore());
        return mapToSubmissionResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AssignmentSubmissionResponse> getAssignmentSubmissions(Long assignmentId, Long teacherId) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài tập với ID: " + assignmentId));

        // Phân quyền giáo viên phụ trách lớp
        if (teacherId != null && assignment.getClazz().getTeacherId() != null && !assignment.getClazz().getTeacherId().equals(teacherId)) {
            throw new ForBiddenException("Bạn không phải giáo viên phụ trách lớp học này!");
        }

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
    public AssignmentSubmissionResponse gradeSubmission(Long submissionId, Long teacherId, AssignmentGradeRequest request) {
        AssignmentSubmission submission = assignmentSubmissionRepository.findById(submissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài nộp với ID: " + submissionId));

        // Phân quyền giáo viên phụ trách
        if (teacherId != null && submission.getAssignment().getClazz().getTeacherId() != null
                && !submission.getAssignment().getClazz().getTeacherId().equals(teacherId)) {
            throw new ForBiddenException("Bạn không có quyền chấm bài nộp của lớp học này!");
        }

        submission.setScore(request.getScore());
        if (request.getFeedbackText() != null) {
            submission.setFeedbackText(request.getFeedbackText());
        }
        submission.setGradedBy(teacherId != null ? teacherId : request.getGradedBy());
        submission.setGradedAt(OffsetDateTime.now());
        submission.setStatus(SubmissionStatus.GRADED);

        AssignmentSubmission saved = assignmentSubmissionRepository.save(submission);
        log.info("Đã chấm điểm bài nộp ID={}: score={}", saved.getId(), saved.getScore());

        // Phát sự kiện Nhận xét/Chấm điểm bài nộp tới học viên qua notification-service (Async)
        if (saved.getStudentId() != null) {
            notificationProducerClient.sendTeacherFeedback(
                    saved.getStudentId(),
                    submission.getAssignment() != null ? submission.getAssignment().getTitle() : "Bài tập",
                    "Giáo viên",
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
        int maxClasses = (quota != null && quota.getMaxClasses() != null) ? quota.getMaxClasses() : 3;
        boolean canCreateMore = activeClasses < maxClasses;

        return TeacherQuotaStatusResponse.builder()
                .teacherId(teacherId)
                .planId(quota != null && quota.getPlanId() != null ? quota.getPlanId() : 1)
                .planCode(quota != null ? quota.getPlanCode() : "STARTER")
                .planName(quota != null ? quota.getPlanName() : "Gói Khởi Đầu (Starter)")
                .isPremium(quota != null && Boolean.TRUE.equals(quota.getIsPremium()))
                .status(quota != null ? quota.getStatus() : "ACTIVE")
                .currentPeriodStart(quota != null ? quota.getCurrentPeriodStart() : null)
                .currentPeriodEnd(quota != null ? quota.getCurrentPeriodEnd() : null)
                .cancelAtPeriodEnd(quota != null && Boolean.TRUE.equals(quota.getCancelAtPeriodEnd()))
                .autoRenew(quota != null && Boolean.TRUE.equals(quota.getAutoRenew()))
                .activeClasses(activeClasses)
                .maxClasses(maxClasses)
                .canCreateMoreClasses(canCreateMore)
                .maxStudentsPerClass(quota != null ? quota.getMaxStudents() : 30)
                .maxStudents(quota != null ? quota.getMaxStudents() : 30)
                .aiQuotaMonthly(quota != null ? quota.getAiQuotaMonthly() : 50)
                .build();
    }

    @Override
    @Transactional
    public ClassResponse joinClassByCode(com.englishsmart.teacher.dto.request.ClassJoinRequest request) {
        String code = request.getJoinCode() != null ? request.getJoinCode().trim() : "";
        ClassEntity clazz = classRepository.findByJoinCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học với mã: " + code));

        Long studentId = request.getStudentId();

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
        // Gói Free (S-PLAN-FREE): tối đa 3 lớp học cùng lúc
        boolean isStudentPremium = Boolean.TRUE.equals(request.getIsPremium());
        if (!isStudentPremium) {
            long joinedClassesCount = classMemberRepository.countByUserId(studentId);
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

    private ClassResponse mapToClassResponse(ClassEntity entity) {
        ClassResponse response = modelMapper.map(entity, ClassResponse.class);
        response.setStudentCount(classMemberRepository.countByClassId(entity.getId()));
        response.setAssignmentCount(assignmentRepository.countByClassId(entity.getId()));
        response.setTeacherName(getTeacherName(entity.getTeacherId()));
        if (response.getCourseTitle() == null && response.getCourseId() != null) {
            response.setCourseTitle(getCourseTitle(response.getCourseId()));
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
        response.setSubmissionCount(assignmentSubmissionRepository.countByAssignmentId(assignment.getId()));
        response.setGradedCount(assignmentSubmissionRepository.countByAssignmentIdAndStatus(assignment.getId(), SubmissionStatus.GRADED));
        return response;
    }

    private String getTeacherName(Long teacherId) {
        if (teacherId == null) return "Thầy John Smith";
        if (teacherId == 1) return "Quản trị viên Hệ thống";
        if (teacherId == 2) return "Thầy John Smith";
        return "Giáo viên #" + teacherId;
    }

    private String getCourseTitle(Long courseId) {
        if (courseId == null) return null;
        if (courseId == 1) return "Tiếng Anh Du Lịch Siêu Cấp";
        if (courseId == 2) return "Tiếng Anh Thương Mại & Đàm Phán";
        return "Khóa học #" + courseId;
    }

    private void enrichMemberInfo(ClassMemberResponse response, Long userId) {
        response.setUserName("Học viên #" + userId);
        response.setUserEmail("student" + userId + "@gmail.com");
        response.setUserAvatar(null);
        response.setAvgScore(BigDecimal.valueOf(7.8));
        response.setProgress(65);
        response.setLastSeen("Hôm nay, 09:30 AM");

        if (userId == 3) {
            response.setUserName("Nguyễn Thế Anh");
            response.setUserEmail("student.theanh@gmail.com");
            response.setAvgScore(BigDecimal.valueOf(8.5));
            response.setProgress(80);
            response.setLastSeen("Vừa xong");
        } else if (userId == 4) {
            response.setUserName("Trần Thị Lan");
            response.setUserEmail("lan.tt@gmail.com");
            response.setAvgScore(BigDecimal.valueOf(9.0));
            response.setProgress(92);
            response.setLastSeen("Hôm qua, 18:00");
        } else if (userId == 5) {
            response.setUserName("Lê Hoàng Nam");
            response.setUserEmail("nam.lh@gmail.com");
            response.setAvgScore(BigDecimal.valueOf(6.5));
            response.setProgress(45);
            response.setLastSeen("3 ngày trước");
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
        AssignmentSubmissionResponse res = modelMapper.map(s, AssignmentSubmissionResponse.class);
        if (s.getAssignment() != null) {
            res.setAssignmentId(s.getAssignment().getId());
            res.setAssignmentTitle(s.getAssignment().getTitle());
        }

        Long sid = s.getStudentId();
        if (sid != null) {
            if (sid == 3) {
                res.setStudentName("Nguyễn Thế Anh");
                res.setStudentEmail("student.theanh@gmail.com");
            } else if (sid == 4) {
                res.setStudentName("Trần Thị Lan");
                res.setStudentEmail("lan.tt@gmail.com");
            } else if (sid == 5) {
                res.setStudentName("Lê Hoàng Nam");
                res.setStudentEmail("nam.lh@gmail.com");
            } else {
                res.setStudentName("Học viên #" + sid);
                res.setStudentEmail("student" + sid + "@gmail.com");
            }
        }
        return res;
    }
}
