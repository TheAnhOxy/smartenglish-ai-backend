package com.englishsmart.teacher.service;

import com.englishsmart.teacher.client.AuthServiceClient;
import com.englishsmart.teacher.client.NotificationProducerClient;
import com.englishsmart.teacher.dto.request.AssignmentGradeRequest;
import com.englishsmart.teacher.dto.request.ClassCreateRequest;
import com.englishsmart.teacher.dto.response.ClassResponse;
import com.englishsmart.teacher.dto.response.TeacherQuotaDTO;
import com.englishsmart.teacher.entity.Assignment;
import com.englishsmart.teacher.entity.AssignmentSubmission;
import com.englishsmart.teacher.entity.ClassEntity;
import com.englishsmart.teacher.enums.ClassStatus;
import com.englishsmart.teacher.exception.ForBiddenException;
import com.englishsmart.teacher.exception.PremiumLimitExceededException;
import com.englishsmart.teacher.repository.AssignmentRepository;
import com.englishsmart.teacher.repository.AssignmentSubmissionRepository;
import com.englishsmart.teacher.repository.ClassMemberRepository;
import com.englishsmart.teacher.repository.ClassRepository;
import com.englishsmart.teacher.service.client.TeacherQuotaClient;
import com.englishsmart.teacher.service.impl.ClassServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClassServiceOwnershipAndConcurrencyTest {

    @Mock
    private ClassRepository classRepository;

    @Mock
    private ClassMemberRepository classMemberRepository;

    @Mock
    private AssignmentRepository assignmentRepository;

    @Mock
    private AssignmentSubmissionRepository assignmentSubmissionRepository;

    @Mock
    private TeacherQuotaClient teacherQuotaClient;

    @Mock
    private NotificationProducerClient notificationProducerClient;

    @Mock
    private AuthServiceClient authServiceClient;

    @Spy
    private ModelMapper modelMapper = createStrictModelMapper();

    private static ModelMapper createStrictModelMapper() {
        ModelMapper mapper = new ModelMapper();
        mapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT).setSkipNullEnabled(true);
        return mapper;
    }

    @InjectMocks
    private ClassServiceImpl classService;

    @Test
    @DisplayName("1. Teacher A xóa lớp của Teacher B -> ném ForBiddenException")
    void deleteClass_OtherTeacherClass_ThrowsForbidden() {
        ClassEntity classB = ClassEntity.builder()
                .id(100L)
                .name("Lớp của Teacher B")
                .teacherId(202L)
                .build();
        when(classRepository.findById(100L)).thenReturn(Optional.of(classB));

        // Teacher A (id 201) tries to delete class of Teacher B (id 202)
        assertThrows(ForBiddenException.class, () ->
                classService.deleteClass(100L, 201L, false)
        );
        verify(classRepository, never()).delete(any());
    }

    @Test
    @DisplayName("2. Teacher A chấm điểm bài nộp thuộc lớp của Teacher B -> ném ForBiddenException")
    void gradeSubmission_OtherTeacherClass_ThrowsForbidden() {
        ClassEntity classB = ClassEntity.builder()
                .id(100L)
                .teacherId(202L)
                .build();
        Assignment assignmentB = Assignment.builder()
                .id(10L)
                .clazz(classB)
                .build();
        AssignmentSubmission submission = AssignmentSubmission.builder()
                .id(50L)
                .assignment(assignmentB)
                .studentId(301L)
                .build();

        when(assignmentSubmissionRepository.findById(50L)).thenReturn(Optional.of(submission));
        when(classRepository.findById(100L)).thenReturn(Optional.of(classB));

        AssignmentGradeRequest gradeReq = AssignmentGradeRequest.builder()
                .score(BigDecimal.valueOf(9.0))
                .build();

        // Teacher A (id 201) tries to grade submission belonging to class of Teacher B (id 202)
        assertThrows(ForBiddenException.class, () ->
                classService.gradeSubmission(50L, 201L, false, gradeReq)
        );
        verify(assignmentSubmissionRepository, never()).save(any());
    }

    @Test
    @DisplayName("3. Dịch vụ thanh toán (payment-service) lỗi -> ném Service Unavailable, không trả fake Starter")
    void createClass_PaymentServiceDown_ThrowsServiceUnavailable() {
        TeacherQuotaDTO unavailableQuota = TeacherQuotaDTO.builder()
                .userId(201L)
                .status("UNAVAILABLE")
                .planCode("UNKNOWN")
                .planName("Không xác định (Dịch vụ thanh toán không khả dụng)")
                .maxClasses(null)
                .build();

        when(teacherQuotaClient.getTeacherQuota(201L)).thenReturn(unavailableQuota);

        ClassCreateRequest req = ClassCreateRequest.builder()
                .name("Lớp học thử")
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
                classService.createClass(201L, req)
        );
        assertEquals(503, ex.getStatusCode().value());
        verify(classRepository, never()).save(any());
    }

    @Test
    @DisplayName("4. Concurrency / Race Condition test: 2 request tạo lớp đồng thời khi còn 1 slot quota -> Đúng 1 thành công, 1 ném PremiumLimitExceededException")
    void createClass_ConcurrentRequestsAtQuotaLimit_AtomicallyEnforced() throws InterruptedException, ExecutionException {
        Long teacherId = 205L;

        TeacherQuotaDTO quota = TeacherQuotaDTO.builder()
                .userId(teacherId)
                .planCode("STARTER")
                .planName("Starter")
                .maxClasses(3) // Giới hạn tối đa 3 lớp
                .maxStudents(30)
                .status("ACTIVE")
                .build();

        when(teacherQuotaClient.getTeacherQuota(teacherId)).thenReturn(quota);

        // Giả lập trạng thái DB: hiện đang có 2 lớp hoạt động (chỉ còn 1 slot trống)
        AtomicInteger activeClassCount = new AtomicInteger(2);

        when(classRepository.countByTeacherIdAndStatus(teacherId, ClassStatus.ACTIVE))
                .thenAnswer(invocation -> (long) activeClassCount.get());

        when(classRepository.existsByJoinCode(anyString())).thenReturn(false);

        when(classRepository.save(any(ClassEntity.class))).thenAnswer(invocation -> {
            ClassEntity saved = invocation.getArgument(0);
            saved.setId(System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(1000));
            // Tăng biến đếm lớp đang hoạt động trong DB
            activeClassCount.incrementAndGet();
            // Tạm dừng 50ms để mô phỏng I/O và tạo điều kiện xung đột nếu không có khóa nguyên tử
            Thread.sleep(50);
            return saved;
        });

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CyclicBarrier barrier = new CyclicBarrier(2);

        Callable<ClassResponse> task = () -> {
            barrier.await(); // Hai luồng bắt đầu chính xác cùng một thời điểm
            ClassCreateRequest req = ClassCreateRequest.builder()
                    .name("Lớp đồng thời " + Thread.currentThread().getName())
                    .build();
            return classService.createClass(teacherId, req);
        };

        Future<ClassResponse> future1 = executor.submit(task);
        Future<ClassResponse> future2 = executor.submit(task);

        int successCount = 0;
        int failureCount = 0;

        try {
            future1.get();
            successCount++;
        } catch (ExecutionException e) {
            if (e.getCause() instanceof PremiumLimitExceededException) {
                failureCount++;
            } else {
                throw e;
            }
        }

        try {
            future2.get();
            successCount++;
        } catch (ExecutionException e) {
            if (e.getCause() instanceof PremiumLimitExceededException) {
                failureCount++;
            } else {
                throw e;
            }
        }

        executor.shutdown();

        // Khóa nguyên tử phải đảm bảo: Chính xác 1 request thành công và 1 request thất bại do vượt hạn mức!
        assertEquals(1, successCount, "Chỉ duy nhất 1 lớp được phép tạo thành công");
        assertEquals(1, failureCount, "Request thứ hai phải bị chặn bởi PremiumLimitExceededException");
    }
}
