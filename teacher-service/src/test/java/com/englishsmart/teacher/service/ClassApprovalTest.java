package com.englishsmart.teacher.service;

import com.englishsmart.teacher.client.AuthServiceClient;
import com.englishsmart.teacher.client.NotificationProducerClient;
import com.englishsmart.teacher.dto.request.ClassCreateRequest;
import com.englishsmart.teacher.dto.request.ClassJoinRequest;
import com.englishsmart.teacher.dto.request.ClassUpdateRequest;
import com.englishsmart.teacher.dto.response.ClassResponse;
import com.englishsmart.teacher.dto.response.TeacherQuotaDTO;
import com.englishsmart.teacher.entity.ClassEntity;
import com.englishsmart.teacher.enums.ClassStatus;
import com.englishsmart.teacher.exception.InvalidDataException;
import com.englishsmart.teacher.repository.AssignmentRepository;
import com.englishsmart.teacher.repository.AssignmentSubmissionRepository;
import com.englishsmart.teacher.repository.ClassMemberRepository;
import com.englishsmart.teacher.repository.ClassRepository;
import com.englishsmart.teacher.service.client.TeacherQuotaClient;
import com.englishsmart.teacher.service.impl.ClassServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ClassApprovalTest {

    @Mock private ClassRepository classRepository;
    @Mock private ClassMemberRepository classMemberRepository;
    @Mock private AssignmentRepository assignmentRepository;
    @Mock private AssignmentSubmissionRepository assignmentSubmissionRepository;
    @Mock private TeacherQuotaClient teacherQuotaClient;
    @Mock private NotificationProducerClient notificationProducerClient;
    @Mock private AuthServiceClient authServiceClient;

    @Spy
    private ModelMapper modelMapper = strict();

    @InjectMocks
    private ClassServiceImpl classService;

    private static ModelMapper strict() {
        ModelMapper mapper = new ModelMapper();
        mapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT).setSkipNullEnabled(true);
        return mapper;
    }

    private ClassEntity activeClass() {
        ClassEntity c = ClassEntity.builder().id(5L).name("Lớp A").teacherId(201L).joinCode("ABC123")
                .status(ClassStatus.ACTIVE).maxStudents((short) 30).cefrTarget("B1").build();
        when(classRepository.findById(5L)).thenReturn(Optional.of(c));
        when(classRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        return c;
    }

    @Test
    @DisplayName("Giáo viên tạo lớp: lớp ở trạng thái chờ duyệt")
    void teacherCreateIsPending() {
        TeacherQuotaDTO quota = new TeacherQuotaDTO();
        quota.setStatus("ACTIVE");
        quota.setMaxClasses(5);
        quota.setMaxStudents(50);
        when(teacherQuotaClient.getTeacherQuota(201L)).thenReturn(quota);
        when(classRepository.save(any())).thenAnswer(inv -> {
            ClassEntity e = inv.getArgument(0);
            e.setId(9L);
            return e;
        });
        ClassCreateRequest req = new ClassCreateRequest();
        req.setName("Lớp mới");

        ClassResponse res = classService.createClass(201L, false, req);

        assertThat(res.getStatus()).isEqualTo(ClassStatus.PENDING_APPROVAL);
        assertThat(res.isPendingReview()).isTrue();
    }

    @Test
    @DisplayName("Học viên không vào được lớp đang chờ duyệt")
    void cannotJoinPendingClass() {
        ClassEntity c = ClassEntity.builder().id(9L).joinCode("NEW999").status(ClassStatus.PENDING_APPROVAL).build();
        when(classRepository.findByJoinCode("NEW999")).thenReturn(Optional.of(c));
        ClassJoinRequest req = new ClassJoinRequest();
        req.setJoinCode("NEW999");

        assertThatThrownBy(() -> classService.joinClassByCode(77L, req))
                .isInstanceOf(InvalidDataException.class)
                .hasMessageContaining("chờ quản trị viên duyệt");
    }

    @Test
    @DisplayName("Sửa lớp đã duyệt: giáo viên chủ lớp áp dụng ngay, không tạo yêu cầu chờ")
    void editActiveClassAppliesDirectly() {
        ClassEntity c = activeClass();
        ClassUpdateRequest req = ClassUpdateRequest.builder().name("Tên mới").cefrTarget("B2").build();

        ClassResponse r = classService.updateClass(5L, 201L, false, req);

        assertThat(r.isPendingReview()).isFalse();
        assertThat(c.getName()).isEqualTo("Tên mới");
        assertThat(c.getCefrTarget()).isEqualTo("B2");
        assertThat(c.getPendingAction()).isNull();
        assertThat(c.getStatus()).isEqualTo(ClassStatus.ACTIVE);
    }

    @Test
    @DisplayName("Xoá lớp đã duyệt: giáo viên chủ lớp xoá ngay")
    void deleteActiveClassAppliesDirectly() {
        ClassEntity c = activeClass();

        boolean deleted = classService.deleteClass(5L, 201L, false);

        assertThat(deleted).isTrue();
        verify(classRepository).delete(c);
    }

    @Test
    @DisplayName("Quản trị viên sửa / xoá lớp: áp dụng ngay")
    void adminChangesApplyImmediately() {
        ClassEntity c = activeClass();
        classService.updateClass(5L, 1L, true, ClassUpdateRequest.builder().name("Admin đổi tên").build());
        assertThat(c.getName()).isEqualTo("Admin đổi tên");
        assertThat(classService.deleteClass(5L, 1L, true)).isTrue();
        verify(classRepository).delete(c);
    }
}
