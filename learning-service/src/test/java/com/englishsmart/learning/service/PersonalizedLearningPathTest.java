package com.englishsmart.learning.service;

import com.englishsmart.learning.client.ContentServiceClient;
import com.englishsmart.learning.client.dto.ClientApiResponse;
import com.englishsmart.learning.client.dto.CourseTreeClientDTO;
import com.englishsmart.learning.client.dto.LessonClientDTO;
import com.englishsmart.learning.dto.response.LearningPathMilestoneDTO;
import com.englishsmart.learning.dto.response.PlacementStatusDTO;
import com.englishsmart.learning.dto.response.UnitDTO;
import com.englishsmart.learning.entity.ExamAttempt;
import com.englishsmart.learning.entity.LessonProgress;
import com.englishsmart.learning.enums.ExamAttemptStatus;
import com.englishsmart.learning.enums.LessonProgressStatus;
import com.englishsmart.learning.publisher.LearningEventPublisher;
import com.englishsmart.learning.repository.ExamAttemptRepository;
import com.englishsmart.learning.repository.LessonProgressRepository;
import com.englishsmart.learning.repository.UserStatRepository;
import com.englishsmart.learning.service.impl.LearningPathServiceImpl;
import com.englishsmart.learning.service.impl.PlacementTestServiceImpl;
import com.englishsmart.learning.util.CefrLevels;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/** Lộ trình học bắt đầu theo kết quả bài kiểm tra đầu vào. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PersonalizedLearningPathTest {

    @Mock private ContentServiceClient contentServiceClient;
    @Mock private LessonProgressRepository lessonProgressRepository;
    @Mock private UserStatRepository userStatRepository;
    @Mock private ExamAttemptRepository examAttemptRepository;
    @Mock private LearningEventPublisher learningEventPublisher;
    @Mock private PlacementTestService placementTestService;

    private LearningPathServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new LearningPathServiceImpl(contentServiceClient, lessonProgressRepository, userStatRepository,
                examAttemptRepository, learningEventPublisher, new ObjectMapper(), placementTestService);
        List<CourseTreeClientDTO> courses = List.of(
                course(1L, "A1", 11L, 12L),
                course(2L, "A2", 21L, 22L),
                course(3L, "B1", 31L, 32L),
                course(4L, "B2", 41L));
        when(contentServiceClient.getCourseCurriculumTree())
                .thenReturn(ClientApiResponse.<List<CourseTreeClientDTO>>builder().data(courses).build());
        when(lessonProgressRepository.findByUserIdAndStatus(any(), eq(LessonProgressStatus.COMPLETED))).thenReturn(List.of());
    }

    private static CourseTreeClientDTO course(Long id, String level, Long... lessonIds) {
        List<LessonClientDTO> lessons = new java.util.ArrayList<>();
        short pos = 1;
        for (Long lid : lessonIds) {
            lessons.add(LessonClientDTO.builder().id(lid).titleVi("Bài " + lid).position(pos++).isFreePreview(true).build());
        }
        return CourseTreeClientDTO.builder().id(id).titleVi("Khóa " + level).cefrLevelMin(level)
                .source("SYSTEM").ownership("SYSTEM").createdBy(1L).lessons(lessons).build();
    }

    private void placement(String level) {
        ExamAttempt attempt = ExamAttempt.builder().id(99L).userId(7L).status(ExamAttemptStatus.SUBMITTED)
                .cefrLevel(level).submittedAt(OffsetDateTime.now()).build();
        when(examAttemptRepository.findFirstByUserIdAndStatusAndCefrLevelIsNotNullOrderBySubmittedAtDesc(7L, ExamAttemptStatus.SUBMITTED))
                .thenReturn(Optional.ofNullable(level == null ? null : attempt));
    }

    private static UnitDTO unit(List<LearningPathMilestoneDTO> path, Long lessonId) {
        return path.stream().flatMap(m -> m.getUnits().stream())
                .filter(u -> u.getId().equals(String.valueOf(lessonId))).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("Trình độ B1: bắt đầu ở bài đầu của khóa B1, các khóa A1–A2 thành tùy chọn")
    void startsAtPlacementLevel() {
        placement("B1");
        List<LearningPathMilestoneDTO> path = service.getLearningPath(7L);

        assertThat(unit(path, 31L).getStatus()).isEqualTo("current");
        assertThat(unit(path, 11L).getStatus()).isEqualTo("unlocked");
        assertThat(unit(path, 21L).getStatus()).isEqualTo("unlocked");
        assertThat(path.get(2).getPlacementStart()).isTrue();
        assertThat(path.get(0).getBelowPlacementLevel()).isTrue();
        assertThat(path.get(1).getBelowPlacementLevel()).isTrue();
        assertThat(path.get(3).getBelowPlacementLevel()).isFalse();
        assertThat(path).allMatch(m -> "B1".equals(m.getPlacementCefrLevel()));
        assertThat(path.stream().flatMap(m -> m.getUnits().stream()).filter(u -> "current".equals(u.getStatus())).count()).isEqualTo(1);
    }

    @Test
    @DisplayName("Chưa làm bài đầu vào: giữ lộ trình mặc định từ bài đầu tiên")
    void defaultPathWithoutPlacement() {
        placement(null);
        List<LearningPathMilestoneDTO> path = service.getLearningPath(7L);

        assertThat(unit(path, 11L).getStatus()).isEqualTo("current");
        assertThat(path).noneMatch(m -> Boolean.TRUE.equals(m.getPlacementStart()));
        assertThat(path).noneMatch(m -> Boolean.TRUE.equals(m.getBelowPlacementLevel()));
    }

    @Test
    @DisplayName("Trình độ A1: không bỏ qua khóa nào")
    void a1KeepsFullPath() {
        placement("A1");
        List<LearningPathMilestoneDTO> path = service.getLearningPath(7L);

        assertThat(unit(path, 11L).getStatus()).isEqualTo("current");
        assertThat(path.get(0).getPlacementStart()).isTrue();
        assertThat(path).noneMatch(m -> Boolean.TRUE.equals(m.getBelowPlacementLevel()));
    }

    @Test
    @DisplayName("Học xong phần đúng trình độ: quay về bài chưa học ở khóa thấp hơn")
    void fallsBackToEasierLessonsWhenLevelDone() {
        placement("B2");
        LessonProgress done = LessonProgress.builder().userId(7L).lessonId(41L).status(LessonProgressStatus.COMPLETED).build();
        when(lessonProgressRepository.findByUserIdAndStatus(7L, LessonProgressStatus.COMPLETED)).thenReturn(List.of(done));

        List<LearningPathMilestoneDTO> path = service.getLearningPath(7L);

        assertThat(unit(path, 41L).getStatus()).isEqualTo("completed");
        assertThat(unit(path, 11L).getStatus()).isEqualTo("current");
    }

    @Test
    @DisplayName("Trình độ cao hơn mọi khóa (C1): bắt đầu ở khóa cao nhất (B2)")
    void levelAboveAllCourses() {
        placement("C1");
        List<LearningPathMilestoneDTO> path = service.getLearningPath(7L);

        assertThat(unit(path, 41L).getStatus()).isEqualTo("current");
        assertThat(path.get(3).getPlacementStart()).isTrue();
        assertThat(path.get(3).getBelowPlacementLevel()).isFalse();
        assertThat(path.get(0).getBelowPlacementLevel()).isTrue();
    }

    @Test
    @DisplayName("Chương không xếp theo cấp độ (A1, B1, A2, B2 như dữ liệu thật): A2 bắt đầu ở chương A2, không phải B1")
    void unorderedChaptersPickClosestLevel() {
        when(contentServiceClient.getCourseCurriculumTree()).thenReturn(ClientApiResponse.<List<CourseTreeClientDTO>>builder()
                .data(List.of(course(1L, "A1", 11L), course(2L, "B1", 21L), course(3L, "A2", 31L), course(4L, "B2", 41L)))
                .build());
        placement("A2");
        List<LearningPathMilestoneDTO> path = service.getLearningPath(7L);

        assertThat(path.get(2).getPlacementStart()).isTrue();
        assertThat(unit(path, 31L).getStatus()).isEqualTo("current");
        assertThat(unit(path, 21L).getStatus()).isEqualTo("unlocked");
        assertThat(path.get(0).getBelowPlacementLevel()).isTrue();
        assertThat(path.get(1).getBelowPlacementLevel()).isFalse();
        assertThat(path.stream().flatMap(m -> m.getUnits().stream()).filter(u -> "current".equals(u.getStatus())).count()).isEqualTo(1);
    }

    @Test
    @DisplayName("Chọn khóa bắt đầu: gần trình độ nhất, không có thì khóa cao nhất")
    void selectStartCourse() {
        List<CourseTreeClientDTO> cs = List.of(course(1L, "A1"), course(2L, "B1"), course(3L, "A2"), course(4L, "B2"));
        assertThat(LearningPathServiceImpl.selectStartCourseId(cs, 0)).isEqualTo(1L);
        assertThat(LearningPathServiceImpl.selectStartCourseId(cs, 1)).isEqualTo(3L);
        assertThat(LearningPathServiceImpl.selectStartCourseId(cs, 2)).isEqualTo(2L);
        assertThat(LearningPathServiceImpl.selectStartCourseId(cs, 3)).isEqualTo(4L);
        assertThat(LearningPathServiceImpl.selectStartCourseId(cs, 4)).isEqualTo(4L);
        assertThat(LearningPathServiceImpl.selectStartCourseId(List.of(), 2)).isNull();
    }

    @Test
    @DisplayName("Trạng thái bài đầu vào: khách và người chưa làm đều là chưa hoàn thành")
    void placementStatus() {
        PlacementTestServiceImpl impl = new PlacementTestServiceImpl(examAttemptRepository, userStatRepository, contentServiceClient, null);
        placement("B1");
        PlacementStatusDTO done = impl.getPlacementStatus(7L);
        assertThat(done.isCompleted()).isTrue();
        assertThat(done.getCefrLevel()).isEqualTo("B1");
        assertThat(done.getAttemptId()).isEqualTo(99L);
        assertThat(done.getRecommendedGoal()).isNotBlank();

        assertThat(impl.getPlacementStatus(0L).isCompleted()).isFalse();
        assertThat(impl.getPlacementStatus(null).isCompleted()).isFalse();
        when(examAttemptRepository.findFirstByUserIdAndStatusAndCefrLevelIsNotNullOrderBySubmittedAtDesc(8L, ExamAttemptStatus.SUBMITTED))
                .thenReturn(Optional.empty());
        assertThat(impl.getPlacementStatus(8L).isCompleted()).isFalse();
    }

    @Test
    @DisplayName("Thứ bậc CEFR")
    void cefrRank() {
        assertThat(CefrLevels.rank("A1")).isZero();
        assertThat(CefrLevels.rank("b1")).isEqualTo(2);
        assertThat(CefrLevels.rank("C2")).isEqualTo(5);
        assertThat(CefrLevels.rank("B1+")).isEqualTo(2);
        assertThat(CefrLevels.rank(null)).isEqualTo(-1);
        assertThat(CefrLevels.rank("XYZ")).isEqualTo(-1);
    }
}
