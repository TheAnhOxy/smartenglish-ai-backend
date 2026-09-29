package com.englishsmart.teacher.service.impl;

import com.englishsmart.teacher.dto.request.AssignmentCreateRequest;
import com.englishsmart.teacher.dto.request.ClassCreateRequest;
import com.englishsmart.teacher.dto.request.ClassMemberAddRequest;
import com.englishsmart.teacher.dto.request.ClassUpdateRequest;
import com.englishsmart.teacher.dto.response.AssignmentResponse;
import com.englishsmart.teacher.dto.response.ClassMemberResponse;
import com.englishsmart.teacher.dto.response.ClassResponse;
import com.englishsmart.teacher.entity.Assignment;
import com.englishsmart.teacher.entity.ClassEntity;
import com.englishsmart.teacher.entity.ClassMember;
import com.englishsmart.teacher.enums.ClassMemberRole;
import com.englishsmart.teacher.enums.ClassMemberStatus;
import com.englishsmart.teacher.enums.ClassStatus;
import com.englishsmart.teacher.enums.SubmissionStatus;
import com.englishsmart.teacher.exception.InvalidDataException;
import com.englishsmart.teacher.exception.ResourceNotFoundException;
import com.englishsmart.teacher.repository.AssignmentRepository;
import com.englishsmart.teacher.repository.AssignmentSubmissionRepository;
import com.englishsmart.teacher.repository.ClassMemberRepository;
import com.englishsmart.teacher.repository.ClassRepository;
import com.englishsmart.teacher.service.ClassService;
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
        return mapToAssignmentResponse(saved);
    }

    private ClassResponse mapToClassResponse(ClassEntity entity) {
        ClassResponse response = modelMapper.map(entity, ClassResponse.class);
        response.setStudentCount(classMemberRepository.countByClassId(entity.getId()));
        response.setAssignmentCount(assignmentRepository.countByClassId(entity.getId()));
        response.setTeacherName(getTeacherName(entity.getTeacherId()));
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
}
