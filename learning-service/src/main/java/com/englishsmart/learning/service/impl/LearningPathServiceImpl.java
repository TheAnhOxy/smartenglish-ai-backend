package com.englishsmart.learning.service.impl;

import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.englishsmart.learning.util.LessonAccessPolicy;
import com.englishsmart.learning.client.ContentServiceClient;
import com.englishsmart.learning.client.dto.ClientApiResponse;
import com.englishsmart.learning.client.dto.CourseTreeClientDTO;
import com.englishsmart.learning.client.dto.LessonClientDTO;
import com.englishsmart.learning.dto.request.SubmitAttemptRequestDTO;
import com.englishsmart.learning.dto.request.UserAnswerRequestDTO;
import com.englishsmart.learning.dto.response.*;
import com.englishsmart.learning.entity.ExamAttempt;
import com.englishsmart.learning.entity.LessonProgress;
import com.englishsmart.learning.entity.UserStat;
import com.englishsmart.learning.enums.ExamAttemptStatus;
import com.englishsmart.learning.enums.LeagueLevel;
import com.englishsmart.learning.enums.LessonProgressStatus;
import com.englishsmart.learning.event.LessonCompletedEvent;
import com.englishsmart.learning.repository.ExamAttemptRepository;
import com.englishsmart.learning.repository.LessonProgressRepository;
import com.englishsmart.learning.repository.UserStatRepository;
import com.englishsmart.learning.service.LearningPathService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.*;
import com.englishsmart.learning.publisher.LearningEventPublisher;
import com.englishsmart.learning.event.LessonCompletedPayload;
import com.englishsmart.learning.dto.request.PlacementSubmitRequestDTO;
import com.englishsmart.learning.service.PlacementTestService;
import com.englishsmart.learning.util.CefrLevels;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LearningPathServiceImpl implements LearningPathService {

    private final ContentServiceClient contentServiceClient;
    private final LessonProgressRepository lessonProgressRepository;
    private final UserStatRepository userStatRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final LearningEventPublisher learningEventPublisher;
    private final ObjectMapper objectMapper;
    private final PlacementTestService placementTestService;

    @Override
    @Transactional
    public PlacementTestResultDTO submitPlacementTest(Long userId, SubmitAttemptRequestDTO request) {
        log.info("[LearningPath] Chuyển tiếp yêu cầu nộp Placement Test cho userId={}", userId);
        Map<String, String> answers = new LinkedHashMap<>();
        if (request.getAnswers() != null) {
            for (UserAnswerRequestDTO ans : request.getAnswers()) {
                if (ans.getQuestionId() != null) {
                    answers.put(String.valueOf(ans.getQuestionId()), ans.getUserAnswer());
                }
            }
        }
        PlacementSubmitRequestDTO placementReq = PlacementSubmitRequestDTO.builder()
                .attemptId(request.getAttemptId())
                .answers(answers)
                .timeSpentSeconds(request.getTimeSpentSec())
                .build();
        return placementTestService.submitPlacementTest(userId, placementReq);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "learning_path", key = "#userId")
    public List<LearningPathMilestoneDTO> getLearningPath(Long userId) {
        log.info("Truy vấn cây lộ trình leo tháp Duolingo qua OpenFeign ContentServiceClient cho userId: {}", userId);

        // 1. Lấy danh sách ID các bài học mà người dùng đã hoàn thành trong CSDL PostgreSQL
        Set<Long> completedLessonIds = new HashSet<>();
        if (userId != null) {
            try {
                List<LessonProgress> progresses = lessonProgressRepository.findByUserIdAndStatus(userId, LessonProgressStatus.COMPLETED);
                for (LessonProgress p : progresses) {
                    completedLessonIds.add(p.getLessonId());
                }
            } catch (Exception e) {
                log.warn("Lỗi khi đọc bảng learning.lesson_progress: {}", e.getMessage());
            }
        }

        // 2. Gọi content-service qua OpenFeign để lấy toàn bộ danh mục cây Chương & Bài học từ CSDL
        List<CourseTreeClientDTO> courseTree = new ArrayList<>();
        try {
            ClientApiResponse<List<CourseTreeClientDTO>> response = contentServiceClient.getCourseCurriculumTree();
            if (response != null && response.getData() != null && !response.getData().isEmpty()) {
                courseTree = response.getData();
            }
        } catch (Exception e) {
            log.error("Lỗi khi gọi OpenFeign getCourseCurriculumTree: {}", e.getMessage());
            throw new IllegalStateException("Không thể tải lộ trình học từ content-service: " + e.getMessage(), e);
        }

        // 3. Xây dựng cây leo tháp Duolingo và tính toán trạng thái cho từng node
        List<LearningPathMilestoneDTO> milestones = new ArrayList<>();
        boolean foundCurrentActiveNode = false;

        // Chỉ hiển thị các khóa học của hệ thống trên lộ trình, khóa học của giáo viên hiển thị ở lớp học
        List<CourseTreeClientDTO> systemCourses = courseTree.stream()
                .filter(c -> !"TEACHER".equalsIgnoreCase(c.getSource()) && !"TEACHER".equalsIgnoreCase(c.getOwnership()))
                .filter(c -> c.getCreatedBy() == null || c.getCreatedBy() <= 1L)
                .toList();

        // 3.1 Cá nhân hóa theo bài kiểm tra đầu vào: bắt đầu từ khóa học gần nhất với trình độ đã kiểm tra
        // (thứ tự chương không nhất thiết tăng dần theo CEFR nên phải chọn theo cấp độ, không theo vị trí)
        String placementLevel = resolvePlacementLevel(userId);
        int placementRank = CefrLevels.rank(placementLevel);
        Long startCourseId = placementRank >= 0 ? selectStartCourseId(systemCourses, placementRank) : null;
        String startMilestoneId = startCourseId != null ? "course-" + startCourseId : null;

        for (CourseTreeClientDTO course : systemCourses) {
            int courseRank = CefrLevels.rank(course.getCefrLevelMin());
            boolean isStartCourse = startCourseId != null && startCourseId.equals(course.getId());
            boolean belowLevel = startCourseId != null && !isStartCourse && courseRank >= 0 && courseRank < placementRank;

            List<UnitDTO> units = new ArrayList<>();
            List<Map<String, Object>> modules = new ArrayList<>();

            List<LessonClientDTO> lessons = course.getLessons() != null ? course.getLessons() : List.of();

            for (LessonClientDTO lesson : lessons) {
                boolean isDone = completedLessonIds.contains(lesson.getId());
                String unitStatus;

                if (isDone) {
                    unitStatus = "completed";
                } else if (startCourseId == null && !foundCurrentActiveNode) {
                    // Chưa có kết quả đầu vào: bài chưa học đầu tiên là vị trí hiện tại (Callout "Bắt đầu ở đây!")
                    unitStatus = "current";
                    foundCurrentActiveNode = true;
                } else {
                    unitStatus = "unlocked";
                }

                boolean isPremium = Boolean.TRUE.equals(course.getIsPremium()) || !Boolean.TRUE.equals(lesson.getIsFreePreview());

                String iconType = "book";
                if (isDone) {
                    iconType = "check";
                } else if ("current".equals(unitStatus)) {
                    iconType = "star";
                } else if (isPremium) {
                    iconType = "crown";
                }

                units.add(UnitDTO.builder()
                        .id(String.valueOf(lesson.getId()))
                        .unitNumber(lesson.getPosition() != null ? lesson.getPosition().intValue() : 1)
                        .titleVi(lesson.getTitleVi())
                        .titleEn(lesson.getTitleEn())
                        .descriptionVi(lesson.getTitleEn() != null ? lesson.getTitleEn() : "Bài học luyện tập phản xạ")
                        .isPremium(isPremium)
                        .status(unitStatus)
                        .iconType(iconType)
                        .totalLessons(1)
                        .completedLessons(isDone ? 1 : 0)
                        .xpReward(lesson.getXpReward() != null ? lesson.getXpReward() : 30)
                        .lessonIds(List.of(String.valueOf(lesson.getId())))
                        .build());

                modules.add(Map.of(
                        "id", lesson.getId(),
                        "nameEn", lesson.getTitleEn() != null ? lesson.getTitleEn() : "",
                        "nameVi", lesson.getTitleVi() != null ? lesson.getTitleVi() : "",
                        "isCompleted", isDone
                ));
            }

            milestones.add(LearningPathMilestoneDTO.builder()
                    .id("course-" + course.getId())
                    .chapterNumber(course.getChapterNumber() != null ? course.getChapterNumber() : 1)
                    .weekNumber(course.getChapterNumber() != null ? course.getChapterNumber() : 1)
                    .titleVi(course.getTitleVi())
                    .titleEn(course.getTitleEn())
                    .descriptionVi(course.getDescriptionVi())
                    .targetCefrLevel(course.getCefrLevelMin() != null ? course.getCefrLevelMin() : "A1")
                    .status("UNLOCKED")
                    .isPremium(Boolean.TRUE.equals(course.getIsPremium()))
                    .source(course.getSource() != null ? course.getSource() : "SYSTEM")
                    .ownership(course.getOwnership() != null ? course.getOwnership() : "SYSTEM")
                    .createdBy(course.getCreatedBy())
                    .totalXpReward(course.getTotalLessons() != null ? course.getTotalLessons() * 35 : 150)
                    .units(units)
                    .modules(modules)
                    .placementStart(isStartCourse)
                    .belowPlacementLevel(belowLevel)
                    .placementCefrLevel(placementLevel)
                    .build());
        }

        // Có kết quả đầu vào: vị trí hiện tại ưu tiên khóa bắt đầu → các khóa không thấp hơn trình độ → khóa thấp hơn
        if (!foundCurrentActiveNode) {
            List<LearningPathMilestoneDTO> priority = new ArrayList<>();
            milestones.stream().filter(m -> m.getId().equals(startMilestoneId)).forEach(priority::add);
            milestones.stream().filter(m -> !m.getId().equals(startMilestoneId) && !Boolean.TRUE.equals(m.getBelowPlacementLevel())).forEach(priority::add);
            milestones.stream().filter(m -> Boolean.TRUE.equals(m.getBelowPlacementLevel())).forEach(priority::add);
            outer:
            for (LearningPathMilestoneDTO m : priority) {
                for (UnitDTO u : m.getUnits()) {
                    if ("unlocked".equals(u.getStatus())) {
                        u.setStatus("current");
                        u.setIconType("star");
                        break outer;
                    }
                }
            }
        }

        return milestones;
    }

    /**
     * Khóa bắt đầu theo trình độ: khóa có cấp độ thấp nhất mà vẫn >= trình độ người học (gần trình độ nhất);
     * nếu không có (vd. C1 nhưng khóa cao nhất là B2) thì lấy khóa có cấp độ cao nhất. Hòa nhau thì lấy khóa đứng trước.
     */
    public static Long selectStartCourseId(List<CourseTreeClientDTO> courses, int placementRank) {
        CourseTreeClientDTO atOrAbove = null;
        CourseTreeClientDTO highest = null;
        for (CourseTreeClientDTO c : courses) {
            int r = CefrLevels.rank(c.getCefrLevelMin());
            if (r < 0) continue;
            if (r >= placementRank && (atOrAbove == null || r < CefrLevels.rank(atOrAbove.getCefrLevelMin()))) {
                atOrAbove = c;
            }
            if (highest == null || r > CefrLevels.rank(highest.getCefrLevelMin())) {
                highest = c;
            }
        }
        CourseTreeClientDTO chosen = atOrAbove != null ? atOrAbove : highest;
        return chosen != null ? chosen.getId() : null;
    }

    /** Trình độ CEFR từ bài kiểm tra đầu vào gần nhất; null nếu chưa làm hoặc là khách. */
    private String resolvePlacementLevel(Long userId) {
        if (userId == null || userId <= 0) return null;
        try {
            return examAttemptRepository
                    .findFirstByUserIdAndStatusAndCefrLevelIsNotNullOrderBySubmittedAtDesc(userId, ExamAttemptStatus.SUBMITTED)
                    .map(ExamAttempt::getCefrLevel)
                    .orElse(null);
        } catch (Exception e) {
            log.warn("Không đọc được kết quả kiểm tra đầu vào của user {}: {}", userId, e.getMessage());
            return null;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public SkillsAnalysisDTO getSkillsAnalysis(Long userId) {
        log.info("Lấy báo cáo phân tích kỹ năng cho userId: {}", userId);

        if (userId == null) {
            return SkillsAnalysisDTO.builder()
                    .hasSufficientData(false)
                    .statusMessage("Người dùng chưa đăng nhập.")
                    .strongSkills(List.of())
                    .weakSkills(List.of())
                    .adaptiveRecommendations(List.of())
                    .build();
        }

        List<ExamAttempt> attempts = examAttemptRepository.findByUserIdAndStatusOrderBySubmittedAtDesc(userId, ExamAttemptStatus.SUBMITTED);
        if (attempts == null || attempts.isEmpty()) {
            return SkillsAnalysisDTO.builder()
                    .hasSufficientData(false)
                    .statusMessage("Chưa có đủ dữ liệu bài làm để phân tích kỹ năng. Hãy hoàn thành ít nhất 1 bài kiểm tra để hệ thống phân tích năng lực của bạn.")
                    .strongSkills(List.of())
                    .weakSkills(List.of())
                    .adaptiveRecommendations(List.of())
                    .build();
        }

        double totalReading = 0;
        int countReading = 0;
        double totalListening = 0;
        int countListening = 0;

        for (ExamAttempt a : attempts) {
            if (a.getReadingScore() != null) {
                totalReading += a.getReadingScore();
                countReading++;
            }
            if (a.getListeningScore() != null) {
                totalListening += a.getListeningScore();
                countListening++;
            }
        }

        BigDecimal readingPct = countReading > 0 ? BigDecimal.valueOf(Math.min(100.0, totalReading / countReading)).setScale(2, RoundingMode.HALF_UP) : null;
        BigDecimal listeningPct = countListening > 0 ? BigDecimal.valueOf(Math.min(100.0, totalListening / countListening)).setScale(2, RoundingMode.HALF_UP) : null;

        ExamAttempt latest = attempts.get(0);
        Map<String, Object> breakdown = latest.getSkillBreakdown();
        BigDecimal grammarPct = null;
        BigDecimal vocabPct = null;
        BigDecimal speakingPct = null;

        if (breakdown != null) {
            if (breakdown.get("grammar") instanceof Number n) grammarPct = BigDecimal.valueOf(n.doubleValue()).setScale(2, RoundingMode.HALF_UP);
            if (breakdown.get("vocabulary") instanceof Number n) vocabPct = BigDecimal.valueOf(n.doubleValue()).setScale(2, RoundingMode.HALF_UP);
            if (breakdown.get("speaking") instanceof Number n) speakingPct = BigDecimal.valueOf(n.doubleValue()).setScale(2, RoundingMode.HALF_UP);
        }

        List<String> strongSkills = new ArrayList<>();
        List<String> weakSkills = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();

        if (readingPct != null) {
            if (readingPct.doubleValue() >= 75.0) strongSkills.add("Đọc hiểu (Reading)");
            else weakSkills.add("Đọc hiểu (Reading)");
        }
        if (listeningPct != null) {
            if (listeningPct.doubleValue() >= 75.0) strongSkills.add("Luyện nghe (Listening)");
            else weakSkills.add("Luyện nghe (Listening)");
        }
        if (grammarPct != null) {
            if (grammarPct.doubleValue() >= 75.0) strongSkills.add("Ngữ pháp (Grammar)");
            else weakSkills.add("Ngữ pháp (Grammar)");
        }
        if (vocabPct != null) {
            if (vocabPct.doubleValue() >= 75.0) strongSkills.add("Từ vựng (Vocabulary)");
            else weakSkills.add("Từ vựng (Vocabulary)");
        }
        if (speakingPct != null) {
            if (speakingPct.doubleValue() >= 75.0) strongSkills.add("Phát âm & Nói (Speaking)");
            else weakSkills.add("Phát âm & Nói (Speaking)");
        }

        if (!weakSkills.isEmpty()) {
            for (String weak : weakSkills) {
                recommendations.add("Luyện tập thêm kỹ năng " + weak + " để củng cố kiến thức.");
            }
        }

        return SkillsAnalysisDTO.builder()
                .hasSufficientData(true)
                .statusMessage("Phân tích kỹ năng dựa trên " + attempts.size() + " bài kiểm tra đã hoàn thành.")
                .readingScorePct(readingPct)
                .listeningScorePct(listeningPct)
                .grammarScorePct(grammarPct)
                .vocabularyScorePct(vocabPct)
                .speakingScorePct(speakingPct)
                .strongSkills(strongSkills)
                .weakSkills(weakSkills)
                .adaptiveRecommendations(recommendations)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public LessonDetailResponseDTO getLessonDetail(Long userId, String lessonId, boolean canAccessPremium) {
        long numericId = parseLessonNumber(lessonId);
        log.info("Lấy chi tiết bài học userId={}, lessonId={} qua OpenFeign", userId, numericId);

        boolean isCompleted = false;
        if (userId != null) {
            try {
                Optional<LessonProgress> progress = lessonProgressRepository.findByUserIdAndLessonId(userId, numericId);
                isCompleted = progress.isPresent() && progress.get().getStatus() == LessonProgressStatus.COMPLETED;
            } catch (Exception ignored) {}
        }

        LessonClientDTO lessonData = null;
        try {
            ClientApiResponse<LessonClientDTO> response = contentServiceClient.getLessonById(numericId);
            if (response != null && response.getData() != null) {
                lessonData = response.getData();
            }
        } catch (Exception e) {
            log.warn("Lỗi gọi OpenFeign getLessonById({}): {}", numericId, e.getMessage());
        }

        if (lessonData != null
                && LessonAccessPolicy.isLocked(lessonData.getCoursePremium(), lessonData.getIsFreePreview())
                && !canAccessPremium) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, LessonAccessPolicy.LOCKED_MESSAGE);
        }

        if (lessonData != null) {
            // Parse contentBlocks from JSON
            List<Map<String, Object>> grammarNotes = new ArrayList<>();
            List<Map<String, Object>> vocabularyList = new ArrayList<>();
            List<Map<String, Object>> dialogues = new ArrayList<>();
            List<Map<String, Object>> practiceQuestions = new ArrayList<>();
            List<Map<String, Object>> videos = new ArrayList<>();
            String theorySummary = "";

            if (lessonData.getContentBlocks() != null) {
                try {
                    List<Map<String, Object>> blocks = new ArrayList<>();
                    Object rawBlocks = lessonData.getContentBlocks();
                    if (rawBlocks instanceof List) {
                        blocks = (List<Map<String, Object>>) rawBlocks;
                    } else if (rawBlocks instanceof String) {
                        String strBlocks = (String) rawBlocks;
                        if (!strBlocks.isBlank()) {
                            blocks = objectMapper.readValue(strBlocks, new TypeReference<List<Map<String, Object>>>() {});
                        }
                    } else {
                        String jsonStr = objectMapper.writeValueAsString(rawBlocks);
                        blocks = objectMapper.readValue(jsonStr, new TypeReference<List<Map<String, Object>>>() {});
                    }

                    for (Map<String, Object> block : blocks) {
                        String type = (String) block.get("type");
                        if ("theory".equals(type) || "grammar".equals(type)) {
                            theorySummary = (String) block.get("content");
                            Map<String, Object> note = new HashMap<>(block);
                            if (note.get("explanation") == null && note.get("content") != null) {
                                note.put("explanation", note.get("content"));
                            }
                            grammarNotes.add(note);
                        } else if ("vocabulary".equals(type)) {
                            Object items = block.get("items");
                            if (items instanceof List) {
                                vocabularyList.addAll((List<Map<String, Object>>) items);
                            }
                        } else if ("dialogue".equals(type)) {
                            Object lines = block.get("lines");
                            if (lines instanceof List) {
                                for (Object lineObj : (List<?>) lines) {
                                    if (lineObj instanceof Map) {
                                        Map<String, Object> lineMap = (Map<String, Object>) lineObj;
                                        Map<String, Object> turn = new HashMap<>();
                                        turn.put("speaker", lineMap.getOrDefault("speaker", "A"));
                                        turn.put("textEn", lineMap.getOrDefault("text", lineMap.get("textEn")));
                                        turn.put("textVi", lineMap.getOrDefault("translation", lineMap.get("textVi")));
                                        dialogues.add(turn);
                                    }
                                }
                            } else {
                                dialogues.add(block);
                            }
                        } else if ("quiz".equals(type)) {
                            Object qs = block.get("questions");
                            if (qs instanceof List) {
                                for (Object qObj : (List<?>) qs) {
                                    if (qObj instanceof Map) {
                                        Map<String, Object> qMap = (Map<String, Object>) qObj;
                                        Map<String, Object> question = new HashMap<>(qMap);
                                        question.put("questionText", qMap.getOrDefault("question", qMap.get("questionText")));
                                        question.put("explanationVi", qMap.getOrDefault("explanation", qMap.get("explanationVi")));
                                        practiceQuestions.add(question);
                                    }
                                }
                            }
                        } else if ("video".equals(type)) {
                            videos.add(block);
                        }
                    }
                } catch (Exception e) {
                    log.warn("Lỗi parse contentBlocks: {}", e.getMessage());
                }
            }

            return LessonDetailResponseDTO.builder()
                    .id(String.valueOf(lessonData.getId()))
                    .unitId(String.valueOf(lessonData.getId()))
                    .chapterId(lessonData.getCourseId() != null ? "course-" + lessonData.getCourseId() : "course-1")
                    .titleVi(lessonData.getTitleVi())
                    .titleEn(lessonData.getTitleEn())
                    .chapterTitleVi(lessonData.getCourseTitleVi() != null ? lessonData.getCourseTitleVi() : "Lộ trình học phản xạ")
                    .cefrLevel("A2")
                    .xpReward(lessonData.getXpReward() != null ? lessonData.getXpReward() : 30)
                    .estimatedMin(lessonData.getEstimatedMin() != null ? lessonData.getEstimatedMin().intValue() : 10)
                    .isCompleted(isCompleted)
                    .summaryVi(theorySummary != null && !theorySummary.isEmpty() ? theorySummary : "Bài học luyện tập cấu trúc ngữ pháp và từ vựng thông dụng.")
                    .grammarNotes(grammarNotes)
                    .vocabularyList(vocabularyList)
                    .dialogues(dialogues)
                    .practiceQuestions(practiceQuestions)
                    .videos(videos)
                    .build();
        }

        // Fallback if not found
        return LessonDetailResponseDTO.builder()
                .id(lessonId)
                .unitId(lessonId)
                .chapterId("course-1")
                .titleVi("Bài học " + lessonId)
                .titleEn("Lesson " + lessonId)
                .chapterTitleVi("Chương trình học phản xạ")
                .cefrLevel("A2")
                .xpReward(30)
                .estimatedMin(10)
                .isCompleted(isCompleted)
                .summaryVi("Luyện tập các mẫu câu phản xạ tự nhiên trong giao tiếp hàng ngày.")
                .grammarNotes(List.of())
                .vocabularyList(List.of())
                .dialogues(List.of())
                .practiceQuestions(List.of())
                .videos(List.of())
                .build();
    }

    @Override
    @Transactional
    @CacheEvict(value = "learning_path", key = "#userId")
    public LessonCompletionResponseDTO completeLesson(Long userId, String lessonId) {
        long numericId = parseLessonNumber(lessonId);
        log.info("Ghi nhận hoàn thành bài học vào CSDL PostgreSQL cho userId={}, lessonId={} (numeric={})", userId, lessonId, numericId);

        // 1. Kiểm tra xem người dùng đã từng hoàn thành bài này chưa trong CSDL PostgreSQL
        Optional<LessonProgress> existingProgressOpt = lessonProgressRepository.findByUserIdAndLessonId(userId, numericId);
        boolean isAlreadyCompleted = existingProgressOpt.isPresent() &&
                existingProgressOpt.get().getStatus() == LessonProgressStatus.COMPLETED;

        // 2. Lấy UserStat hiện tại
        UserStat stat = userStatRepository.findById(userId)
                .orElse(UserStat.builder()
                        .userId(userId)
                        .xpTotal(0L)
                        .xpThisWeek(0)
                        .level(1)
                        .coins(0)
                        .streakCurrent(1)
                        .streakLongest(1)
                        .streakFreezeCount((short) 1)
                        .league(LeagueLevel.BRONZE)
                        .hearts((short) 5)
                        .gems(50)
                        .totalStudyDays(1)
                        .longestSessionMin(15)
                        .build());

        // Nếu đã hoàn thành trước đó rồi: KHÔNG cộng thêm XP và Coin, chỉ cập nhật thời gian hoàn thành
        if (isAlreadyCompleted) {
            log.info("User {} đã hoàn thành bài học {} trước đó. Giữ nguyên XP và Coin, không cộng thêm.", userId, numericId);
            LessonProgress progress = existingProgressOpt.get();
            progress.setProgressPct(BigDecimal.valueOf(100.0));
            progress.setCompletedAt(OffsetDateTime.now());
            lessonProgressRepository.save(progress);

            long totalXp = stat.getXpTotal() != null ? stat.getXpTotal() : 0L;
            int level = stat.getLevel() != null ? stat.getLevel() : 1;

            return LessonCompletionResponseDTO.builder()
                    .lessonId(lessonId)
                    .isCompleted(true)
                    .xpEarned(0)
                    .newTotalXp(totalXp)
                    .newLevel(level)
                    .coinsEarned(0)
                    .streakCurrent(stat.getStreakCurrent() != null ? stat.getStreakCurrent() : 1)
                    .congratulationMessage("Bạn đã hoàn thành bài học này trước đó rồi! Hãy tiếp tục ôn tập và mở khóa các bài học tiếp theo.")
                    .build();
        }

        // 3. Lần đầu hoàn thành bài học:
        // Lấy đúng số XP cấu hình của bài học từ content-service
        int xpEarned = 30;
        try {
            ClientApiResponse<LessonClientDTO> lessonRes = contentServiceClient.getLessonById(numericId);
            if (lessonRes != null && lessonRes.getData() != null && lessonRes.getData().getXpReward() != null) {
                xpEarned = lessonRes.getData().getXpReward();
            }
        } catch (Exception e) {
            log.warn("Không thể lấy XP từ contentServiceClient cho lesson {}: {}", numericId, e.getMessage());
        }
        int coinsEarned = Math.max(10, xpEarned / 3);

        // Lưu tiến độ hoàn thành vào learning.lesson_progress
        LessonProgress progress = existingProgressOpt.orElse(LessonProgress.builder()
                .userId(userId)
                .lessonId(numericId)
                .startedAt(OffsetDateTime.now().minusMinutes(10))
                .build());

        progress.setStatus(LessonProgressStatus.COMPLETED);
        progress.setProgressPct(BigDecimal.valueOf(100.0));
        progress.setScore(BigDecimal.valueOf(95.0));
        progress.setCompletedAt(OffsetDateTime.now());
        progress.setXpEarned(xpEarned);
        lessonProgressRepository.save(progress);

        // 4. Cộng dồn XP và Coin vào learning.user_stats
        long newTotalXp = (stat.getXpTotal() != null ? stat.getXpTotal() : 0L) + xpEarned;
        int newWeekXp = (stat.getXpThisWeek() != null ? stat.getXpThisWeek() : 0) + xpEarned;
        int newCoins = (stat.getCoins() != null ? stat.getCoins() : 0) + coinsEarned;
        int newLevel = (int) (newTotalXp / 500) + 1;

        stat.setXpTotal(newTotalXp);
        stat.setXpThisWeek(newWeekXp);
        stat.setCoins(newCoins);
        stat.setLevel(newLevel);
        userStatRepository.save(stat);

        // 5. Phát sự kiện hoàn thành bài học sau khi transaction commit thành công
        LessonCompletedPayload payload = LessonCompletedPayload.builder()
                .lessonId(numericId)
                .lessonTitle("Bài học " + lessonId)
                .xpEarned(xpEarned)
                .coinsEarned(coinsEarned)
                .newTotalXp(newTotalXp)
                .newLevel(newLevel)
                .build();
        learningEventPublisher.publishLessonCompletedEvent(userId, payload, null);

        return LessonCompletionResponseDTO.builder()
                .lessonId(lessonId)
                .isCompleted(true)
                .xpEarned(xpEarned)
                .newTotalXp(newTotalXp)
                .newLevel(newLevel)
                .coinsEarned(coinsEarned)
                .streakCurrent(stat.getStreakCurrent() != null ? stat.getStreakCurrent() : 1)
                .congratulationMessage("Chúc mừng bạn đã hoàn thành xuất sắc bài học! Bạn nhận được +" + xpEarned + " XP và +" + coinsEarned + " Coins!")
                .build();
    }

    private long parseLessonNumber(String lessonId) {
        if (lessonId == null || lessonId.isBlank()) return 1L;
        String clean = lessonId.replaceAll("[^0-9]", "");
        if (clean.isEmpty()) return 1L;
        try {
            return Long.parseLong(clean);
        } catch (Exception e) {
            return 1L;
        }
    }
}
