package com.englishsmart.learning.service.impl;

import com.englishsmart.learning.client.ContentServiceClient;
import com.englishsmart.learning.client.dto.ClientApiResponse;
import com.englishsmart.learning.client.dto.CourseTreeClientDTO;
import com.englishsmart.learning.client.dto.LessonClientDTO;
import com.englishsmart.learning.dto.request.SubmitAttemptRequestDTO;
import com.englishsmart.learning.dto.request.UserAnswerRequestDTO;
import com.englishsmart.learning.dto.response.*;
import com.englishsmart.learning.entity.LessonProgress;
import com.englishsmart.learning.entity.UserStat;
import com.englishsmart.learning.enums.LeagueLevel;
import com.englishsmart.learning.enums.LessonProgressStatus;
import com.englishsmart.learning.event.LessonCompletedEvent;
import com.englishsmart.learning.repository.LessonProgressRepository;
import com.englishsmart.learning.repository.UserStatRepository;
import com.englishsmart.learning.service.LearningPathService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class LearningPathServiceImpl implements LearningPathService {

    private final ContentServiceClient contentServiceClient;
    private final LessonProgressRepository lessonProgressRepository;
    private final UserStatRepository userStatRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public PlacementTestResultDTO submitPlacementTest(Long userId, SubmitAttemptRequestDTO request) {
        int totalQuestions = request.getAnswers() != null ? Math.max(request.getAnswers().size(), 20) : 20;
        int correctCount = 0;

        if (request.getAnswers() != null) {
            for (UserAnswerRequestDTO ans : request.getAnswers()) {
                if (ans.getUserAnswer() != null && !ans.getUserAnswer().isBlank()) {
                    correctCount++;
                }
            }
        }

        double scoreVal = (double) correctCount / totalQuestions * 100.0;
        BigDecimal scorePct = BigDecimal.valueOf(scoreVal).setScale(2, RoundingMode.HALF_UP);

        String cefrLevel;
        String goal;
        if (scoreVal >= 85.0) {
            cefrLevel = "B2";
            goal = "IELTS 6.5 / TOEIC 800";
        } else if (scoreVal >= 65.0) {
            cefrLevel = "B1";
            goal = "TOEIC 750 / B1 Preliminary";
        } else if (scoreVal >= 45.0) {
            cefrLevel = "A2";
            goal = "TOEIC 550 / A2 Key";
        } else {
            cefrLevel = "A1";
            goal = "Củng cố nền tảng tiếng Anh A1";
        }

        log.info("User ID {} completed placement test: score={}%, assessed CEFR={}", userId, scorePct, cefrLevel);

        return PlacementTestResultDTO.builder()
                .totalQuestions(totalQuestions)
                .correctCount(correctCount)
                .scorePct(scorePct)
                .assessedCefrLevel(cefrLevel)
                .recommendedGoal(goal)
                .strongSkills(List.of("Từ vựng chủ đề (Vocabulary)", "Đọc hiểu cơ bản (Reading)"))
                .weakSkills(List.of("Ngữ thì nâng cao (Grammar)", "Trọng âm & Ngữ điệu (Speaking Intonation)"))
                .feedbackVi("Bạn có nền tảng từ vựng khá tốt! Hãy tập trung thêm vào bài tập ngữ pháp và phát âm để đạt mục tiêu " + goal + ".")
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "learning_path", key = "#userId != null ? #userId : 1")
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
            log.error("Lỗi khi gọi OpenFeign getCourseCurriculumTree: {}. Sử dụng fallback tĩnh.", e.getMessage());
            courseTree = buildFallbackCurriculumTree();
        }

        // 3. Xây dựng cây leo tháp Duolingo và tính toán trạng thái cho từng node
        List<LearningPathMilestoneDTO> milestones = new ArrayList<>();
        boolean foundCurrentActiveNode = false;

        for (CourseTreeClientDTO course : courseTree) {
            // Chỉ hiển thị các khóa học của hệ thống trên lộ trình Duolingo, khóa học của giáo viên hiển thị ở lớp học
            if (course.getId() != null && course.getId() >= 5 && course.getId() <= 8) {
                continue;
            }
            if (course.getTitleVi() != null && (course.getTitleVi().contains("Cô ") || course.getTitleVi().contains("Thầy "))) {
                continue;
            }

            List<UnitDTO> units = new ArrayList<>();
            List<Map<String, Object>> modules = new ArrayList<>();

            List<LessonClientDTO> lessons = course.getLessons() != null ? course.getLessons() : List.of();

            for (LessonClientDTO lesson : lessons) {
                boolean isDone = completedLessonIds.contains(lesson.getId());
                String unitStatus;

                if (isDone) {
                    unitStatus = "completed";
                } else if (!foundCurrentActiveNode) {
                    // Bài học đầu tiên chưa hoàn thành sẽ là vị trí hiện tại của người học (Callout "Bắt đầu ở đây!")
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
                    .totalXpReward(course.getTotalLessons() != null ? course.getTotalLessons() * 35 : 150)
                    .units(units)
                    .modules(modules)
                    .build());
        }

        return milestones;
    }

    @Override
    @Transactional(readOnly = true)
    public SkillsAnalysisDTO getSkillsAnalysis(Long userId) {
        log.info("Lấy báo cáo phân tích kỹ năng cho userId: {}", userId);

        return SkillsAnalysisDTO.builder()
                .readingScorePct(BigDecimal.valueOf(82.50))
                .listeningScorePct(BigDecimal.valueOf(74.00))
                .grammarScorePct(BigDecimal.valueOf(65.00))
                .vocabularyScorePct(BigDecimal.valueOf(88.00))
                .speakingScorePct(BigDecimal.valueOf(70.00))
                .strongSkills(List.of("Từ vựng (Vocabulary)", "Đọc hiểu (Reading)"))
                .weakSkills(List.of("Ngữ pháp (Grammar)", "Phát âm trọng âm (Speaking Stress)"))
                .adaptiveRecommendations(List.of(
                        "Thực hiện bài quiz kiểm tra 'Câu điều kiện loại 2 & 3' trong phần Quiz Ngữ pháp.",
                        "Tăng cường 2 bài luyện nghe chủ đề giao tiếp kinh doanh mỗi tuần.",
                        "Luyện tập phát âm từ vựng bài đọc để cải thiện tiêu chí Stress Score."
                ))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public LessonDetailResponseDTO getLessonDetail(Long userId, String lessonId) {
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
    @CacheEvict(value = "learning_path", key = "#userId != null ? #userId : 1")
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

        // 5. Phát sự kiện Kafka lesson-completed-topic
        try {
            LessonCompletedEvent event = LessonCompletedEvent.builder()
                    .userId(userId)
                    .lessonId(numericId)
                    .lessonTitle("Bài học " + lessonId)
                    .xpEarned(xpEarned)
                    .coinsEarned(coinsEarned)
                    .completedAt(OffsetDateTime.now())
                    .build();
            kafkaTemplate.send("lesson-completed-topic", String.valueOf(userId), event);
            log.info("Đã phát sự kiện hoàn thành bài học vào Kafka topic lesson-completed-topic");
        } catch (Exception e) {
            log.warn("Không thể gửi sự kiện Kafka: {}", e.getMessage());
        }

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

    private List<CourseTreeClientDTO> buildFallbackCurriculumTree() {
        return List.of(
                CourseTreeClientDTO.builder()
                        .id(1L)
                        .chapterNumber(1)
                        .titleVi("Chương 1: Giao Tiếp Cơ Bản & Đời Sống")
                        .titleEn("Chapter 1: Daily Conversation & Life")
                        .descriptionVi("Lộ trình nền tảng giúp bạn tự tin chào hỏi, giới thiệu bản thân và giao tiếp trong các tình huống thường ngày.")
                        .isPremium(false)
                        .totalLessons(8)
                        .lessons(List.of(
                                LessonClientDTO.builder().id(1L).position((short) 1).titleVi("Unit 1: Chào Hỏi & Giới Thiệu Bản Thân").titleEn("Greetings & Self-Introduction").xpReward(30).isFreePreview(true).build(),
                                LessonClientDTO.builder().id(2L).position((short) 2).titleVi("Unit 2: Gia Đình & Bạn Bè").titleEn("Family & Friends").xpReward(30).isFreePreview(true).build(),
                                LessonClientDTO.builder().id(3L).position((short) 3).titleVi("Unit 3: Mua Sắm & Giá Cả").titleEn("Shopping & Bargaining").xpReward(30).isFreePreview(true).build(),
                                LessonClientDTO.builder().id(4L).position((short) 4).titleVi("Unit 4: Đi Lại & Hỏi Đường").titleEn("Directions & Getting Around").xpReward(35).isFreePreview(true).build(),
                                LessonClientDTO.builder().id(14L).position((short) 5).titleVi("Unit 5: Phỏng Vấn Xin Việc Thành Công").titleEn("Job Interview Success").xpReward(40).isFreePreview(false).build(),
                                LessonClientDTO.builder().id(15L).position((short) 6).titleVi("Unit 6: Mở Rộng Từ Vựng & Kỹ Năng Tổng Hợp").titleEn("Vocabulary Expansion & Mixed Skills").xpReward(50).isFreePreview(true).build(),
                                LessonClientDTO.builder().id(20L).position((short) 7).titleVi("Unit 7: Video & Luyện Phản Xạ Nâng Cao").titleEn("Video & Advanced Fluency").xpReward(100).isFreePreview(true).build(),
                                LessonClientDTO.builder().id(21L).position((short) 8).titleVi("Unit 8: Video & Đánh Giá Tổng Hợp").titleEn("Video & Comprehensive Review").xpReward(30).isFreePreview(false).build()
                        ))
                        .build(),
                CourseTreeClientDTO.builder()
                        .id(2L)
                        .chapterNumber(2)
                        .titleVi("Chương 2: Tiếng Anh Công Việc & Văn Phòng")
                        .titleEn("Chapter 2: Workplace & Business English")
                        .descriptionVi("Nâng cao kỹ năng làm việc trong môi trường quốc tế, phỏng vấn, viết email và đàm phán.")
                        .isPremium(false)
                        .totalLessons(5)
                        .lessons(List.of(
                                LessonClientDTO.builder().id(5L).position((short) 1).titleVi("Unit 5: Phỏng Vấn & CV").titleEn("Job Interview & Resume").xpReward(40).isFreePreview(true).build(),
                                LessonClientDTO.builder().id(6L).position((short) 2).titleVi("Unit 6: Họp & Thuyết Trình").titleEn("Meetings & Presentations").xpReward(40).isFreePreview(true).build(),
                                LessonClientDTO.builder().id(7L).position((short) 3).titleVi("Unit 7: Soạn Thảo Email Chuyên Nghiệp").titleEn("Professional Email Writing").xpReward(45).isFreePreview(false).build(),
                                LessonClientDTO.builder().id(8L).position((short) 4).titleVi("Unit 8: Đàm Phán & Hợp Đồng").titleEn("Negotiation & Contracts").xpReward(50).isFreePreview(false).build(),
                                LessonClientDTO.builder().id(14L).position((short) 5).titleVi("Unit 5: Từ Vựng Về Môi Trường").titleEn("Environmental Vocabulary").xpReward(40).isFreePreview(true).build()
                        ))
                        .build(),
                CourseTreeClientDTO.builder()
                        .id(3L)
                        .chapterNumber(3)
                        .titleVi("Chương 3: Du Lịch & Khám Phá Thế Giới")
                        .titleEn("Chapter 3: Travel & Global Exploration")
                        .descriptionVi("Tự tin xách ba lô đi khắp thế giới với vốn từ vựng sân bay, khách sạn, nhà hàng và giải quyết sự cố.")
                        .isPremium(false)
                        .totalLessons(3)
                        .lessons(List.of(
                                LessonClientDTO.builder().id(9L).position((short) 1).titleVi("Unit 9: Sân Bay & Thủ Tục Nhập Cảnh").titleEn("Airport & Immigration").xpReward(40).isFreePreview(true).build(),
                                LessonClientDTO.builder().id(10L).position((short) 2).titleVi("Unit 10: Khách Sạn & Đặt Phòng").titleEn("Hotel & Booking").xpReward(40).isFreePreview(true).build(),
                                LessonClientDTO.builder().id(11L).position((short) 3).titleVi("Unit 11: Nhà Hàng & Ẩm Thực").titleEn("Restaurant & Dining").xpReward(40).isFreePreview(true).build()
                        ))
                        .build(),
                CourseTreeClientDTO.builder()
                        .id(4L)
                        .chapterNumber(4)
                        .titleVi("Chương 4: Chinh Phục Kỳ Thi & Học Thuật")
                        .titleEn("Chapter 4: Academic & Exam Mastery")
                        .descriptionVi("Luyện tư duy phản biện, tranh luận chuyên sâu và cấu trúc câu phức tạp cho mục tiêu IELTS 7.0+.")
                        .isPremium(true)
                        .totalLessons(2)
                        .lessons(List.of(
                                LessonClientDTO.builder().id(12L).position((short) 1).titleVi("Unit 12: Kỹ Năng Tư Duy Phản Biện").titleEn("Critical Thinking in English").xpReward(50).isFreePreview(false).build(),
                                LessonClientDTO.builder().id(13L).position((short) 2).titleVi("Unit 13: Thảo Luận & Tranh Luận Chuyên Sâu").titleEn("Academic Debates & Arguments").xpReward(50).isFreePreview(false).build()
                        ))
                        .build(),
                CourseTreeClientDTO.builder()
                        .id(5L)
                        .chapterNumber(5)
                        .titleVi("Chương 5: Cuộc sống lành mạnh")
                        .titleEn("Chapter 5: Healthy Lifestyle")
                        .descriptionVi("Khám phá các khía cạnh của cuộc sống lành mạnh, từ chế độ ăn uống đến tập luyện và tinh thần.")
                        .isPremium(true)
                        .totalLessons(4)
                        .lessons(List.of(
                                LessonClientDTO.builder().id(16L).position((short) 1).titleVi("Unit 1: Khởi động & Từ vựng căn bản về Sức khỏe").titleEn("Warm-up & Health Basics").xpReward(30).isFreePreview(true).build(),
                                LessonClientDTO.builder().id(17L).position((short) 2).titleVi("Unit 2: Luyện Nghe & Đàm Thoại về Thói quen Lành mạnh").titleEn("Listening & Daily Healthy Habits").xpReward(30).isFreePreview(true).build(),
                                LessonClientDTO.builder().id(18L).position((short) 3).titleVi("Unit 3: Đọc hiểu & Ứng dụng Thực Tế về Lợi ích Sức khỏe").titleEn("Reading & Practical Health Benefits").xpReward(30).isFreePreview(false).build(),
                                LessonClientDTO.builder().id(19L).position((short) 4).titleVi("Unit 4: Luyện Nói AI & Đánh Giá Tổng Hợp về Lối sống").titleEn("AI Speaking Practice & Lifestyle Review").xpReward(30).isFreePreview(false).build()
                        ))
                        .build()
        );
    }
}
