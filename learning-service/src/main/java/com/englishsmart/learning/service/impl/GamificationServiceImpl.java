package com.englishsmart.learning.service.impl;

import com.englishsmart.learning.client.AuthServiceClient;
import com.englishsmart.learning.client.SocialServiceClient;
import com.englishsmart.learning.client.dto.ClientApiResponse;
import com.englishsmart.learning.dto.request.ShopBuyRequestDTO;
import com.englishsmart.learning.dto.response.*;
import com.englishsmart.learning.entity.BadgeDefinition;
import com.englishsmart.learning.entity.UserBadge;
import com.englishsmart.learning.entity.UserStat;
import com.englishsmart.learning.enums.LeagueLevel;
import com.englishsmart.learning.repository.BadgeDefinitionRepository;
import com.englishsmart.learning.repository.UserBadgeRepository;
import com.englishsmart.learning.repository.UserStatRepository;
import com.englishsmart.learning.service.GamificationService;
import com.englishsmart.learning.util.BadgeRules;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class GamificationServiceImpl implements GamificationService {

    private final UserStatRepository userStatRepository;
    private final BadgeDefinitionRepository badgeDefinitionRepository;
    private final UserBadgeRepository userBadgeRepository;
    private final com.englishsmart.learning.client.NotificationProducerClient notificationProducerClient;
    private final AuthServiceClient authServiceClient;
    private final SocialServiceClient socialServiceClient;
    private final DailyTaskPlanner dailyTaskPlanner;

    @Override
    @Transactional
    public GamificationDashboardDTO getDashboard(Long userId) {
        UserStat stat = userStatRepository.findById(userId)
                .orElseGet(() -> createDefaultUserStat(userId));

        // Kiểm tra xem hôm nay hoặc hôm qua có hoạt động không, nếu bỏ lỡ quá 1 ngày thì reset streakCurrent về 0
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        if (stat.getLastStudyDate() != null) {
            long daysSinceLastStudy = ChronoUnit.DAYS.between(stat.getLastStudyDate(), today);
            if (daysSinceLastStudy > 1) {
                // Đã bị ngắt quãng chuỗi
                if (stat.getStreakFreezeCount() != null && stat.getStreakFreezeCount() > 0 && daysSinceLastStudy == 2) {
                    stat.setStreakFreezeCount((short) (stat.getStreakFreezeCount() - 1));
                    log.info("User {} được bảo vệ chuỗi streak nhờ Freeze item", userId);
                } else {
                    stat.setStreakCurrent(0);
                }
                userStatRepository.save(stat);
            }
        }

        int level = (int) Math.floor(Math.sqrt((stat.getXpTotal() != null ? stat.getXpTotal() : 0) / 100.0)) + 1;

        return GamificationDashboardDTO.builder()
                .userId(userId)
                .level(stat.getLevel() != null && stat.getLevel() > 0 ? stat.getLevel() : level)
                .xpTotal(stat.getXpTotal() != null ? stat.getXpTotal() : 0L)
                .xpThisWeek(stat.getXpThisWeek() != null ? stat.getXpThisWeek() : 0)
                .streakCurrent(stat.getStreakCurrent() != null ? stat.getStreakCurrent() : 0)
                .streakLongest(stat.getStreakLongest() != null ? stat.getStreakLongest() : 0)
                .streakFreezeCount(stat.getStreakFreezeCount() != null ? stat.getStreakFreezeCount() : (short) 0)
                .coins(stat.getCoins() != null ? stat.getCoins() : 0)
                .gems(stat.getGems() != null ? stat.getGems() : 0)
                .hearts(stat.getHearts() != null ? stat.getHearts() : (short) 5)
                .leagueLevel(stat.getLeague() != null ? stat.getLeague().name() : LeagueLevel.BRONZE.name())
                .totalWordsLearned(0)
                .totalStudyDays(stat.getTotalStudyDays() != null ? stat.getTotalStudyDays() : 0)
                .longestSessionMin(stat.getLongestSessionMin() != null ? stat.getLongestSessionMin() : 0)
                .build();
    }

    @Override
    @Transactional
    public void recordDailyStreak(Long userId) {
        UserStat stat = userStatRepository.findById(userId)
                .orElseGet(() -> createDefaultUserStat(userId));

        LocalDate today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        if (stat.getLastStudyDate() == null) {
            stat.setStreakCurrent(1);
            stat.setStreakLongest(Math.max(stat.getStreakLongest() != null ? stat.getStreakLongest() : 0, 1));
            stat.setTotalStudyDays((stat.getTotalStudyDays() != null ? stat.getTotalStudyDays() : 0) + 1);
            stat.setLastStudyDate(today);
        } else {
            long daysDiff = ChronoUnit.DAYS.between(stat.getLastStudyDate(), today);
            if (daysDiff == 1) {
                // Học liên tiếp ngày tiếp theo -> Tăng chuỗi streak!
                int newStreak = (stat.getStreakCurrent() != null ? stat.getStreakCurrent() : 0) + 1;
                stat.setStreakCurrent(newStreak);
                stat.setStreakLongest(Math.max(stat.getStreakLongest() != null ? stat.getStreakLongest() : 0, newStreak));
                stat.setTotalStudyDays((stat.getTotalStudyDays() != null ? stat.getTotalStudyDays() : 0) + 1);
                stat.setLastStudyDate(today);
            } else if (daysDiff > 1) {
                // Đứt chuỗi -> Reset về ngày đầu tiên
                stat.setStreakCurrent(1);
                stat.setTotalStudyDays((stat.getTotalStudyDays() != null ? stat.getTotalStudyDays() : 0) + 1);
                stat.setLastStudyDate(today);
            }
            // Nếu daysDiff == 0 (học nhiều lần trong cùng 1 ngày): Giữ nguyên chuỗi streak
        }
        userStatRepository.save(stat);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BadgeResponseDTO> getBadges(Long userId) {
        List<BadgeDefinition> allBadges = badgeDefinitionRepository.findAll();
        List<UserBadge> userBadges = userBadgeRepository.findByUserId(userId);
        Set<Long> earnedBadgeIds = userBadges.stream()
                .map(ub -> ub.getBadge().getId())
                .collect(Collectors.toSet());

        if (allBadges.isEmpty()) {
            return List.of();
        }

        List<BadgeResponseDTO> result = new ArrayList<>();
        for (BadgeDefinition badge : allBadges) {
            boolean isEarned = earnedBadgeIds.contains(badge.getId());
            OffsetDateTime earnedAt = userBadges.stream()
                    .filter(ub -> ub.getBadge().getId().equals(badge.getId()))
                    .map(UserBadge::getEarnedAt)
                    .findFirst()
                    .orElse(null);

            result.add(BadgeResponseDTO.builder()
                    .id(badge.getId())
                    .slug(badge.getSlug())
                    .nameVi(badge.getNameVi())
                    .descriptionVi(badge.getDescriptionVi())
                    .category(badge.getCategory() != null ? badge.getCategory().name() : "GENERAL")
                    .rarity(badge.getRarity() != null ? badge.getRarity().name() : "COMMON")
                    .xpReward(badge.getXpReward())
                    .isEarned(isEarned)
                    .earnedAt(earnedAt)
                    .build());
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public LeaderboardResponseDTO getLeaderboard(Long userId) {
        return getLeaderboard(userId, "global");
    }

    @Override
    @Transactional(readOnly = true)
    @org.springframework.cache.annotation.Cacheable(value = "leaderboard", key = "{#userId, #type}")
    public LeaderboardResponseDTO getLeaderboard(Long userId, String type) {
        boolean isFriendsMode = "friends".equalsIgnoreCase(type);
        List<UserStat> stats;
        Map<Long, String[]> friendInfoFallback = new HashMap<>();

        if (isFriendsMode) {
            // Lấy danh sách bạn bè qua social-service
            List<Long> targetUserIds = new ArrayList<>();
            targetUserIds.add(userId);
            try {
                Map<String, Object> friendRes = socialServiceClient.getFriends(userId);
                if (friendRes == null || !friendRes.containsKey("data")) {
                    friendRes = socialServiceClient.getFriendsByUserId(userId);
                }
                if (friendRes != null && friendRes.containsKey("data")) {
                    List<?> friendList = (List<?>) friendRes.get("data");
                    if (friendList != null) {
                        for (Object f : friendList) {
                            if (f instanceof Map<?, ?> fMap) {
                                Object reqIdObj = fMap.get("requesterId");
                                Object addIdObj = fMap.get("addresseeId");
                                Long reqId = null;
                                Long addId = null;
                                try {
                                    if (reqIdObj != null) reqId = Long.valueOf(reqIdObj.toString());
                                } catch (Exception ignored) {}
                                try {
                                    if (addIdObj != null) addId = Long.valueOf(addIdObj.toString());
                                } catch (Exception ignored) {}

                                Long friendUserId = null;
                                String friendName = null;
                                String friendAvatar = null;

                                if (reqId != null && addId != null) {
                                    if (reqId.equals(userId)) {
                                        friendUserId = addId;
                                        if (fMap.get("addresseeName") != null) friendName = fMap.get("addresseeName").toString();
                                        if (fMap.get("addresseeAvatar") != null) friendAvatar = fMap.get("addresseeAvatar").toString();
                                    } else {
                                        friendUserId = reqId;
                                        if (fMap.get("requesterName") != null) friendName = fMap.get("requesterName").toString();
                                        if (fMap.get("requesterAvatar") != null) friendAvatar = fMap.get("requesterAvatar").toString();
                                    }
                                }

                                Object fId = fMap.get("friendId");
                                Object uId = fMap.get("userId");
                                if (friendUserId == null && fId != null) {
                                    try { friendUserId = Long.valueOf(fId.toString()); } catch (Exception ignored) {}
                                }
                                if (friendUserId == null && uId != null && !userId.toString().equals(uId.toString())) {
                                    try { friendUserId = Long.valueOf(uId.toString()); } catch (Exception ignored) {}
                                }

                                if (friendUserId != null && !targetUserIds.contains(friendUserId)) {
                                    targetUserIds.add(friendUserId);
                                    if (friendName != null || friendAvatar != null) {
                                        friendInfoFallback.put(friendUserId, new String[]{friendName, friendAvatar});
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("Không thể lấy danh sách bạn bè từ social-service: {}", e.getMessage());
            }

            // Lấy stats hiện có từ database
            stats = new ArrayList<>(userStatRepository.findByUserIdInOrderByXpThisWeekDesc(targetUserIds));
            Set<Long> foundUserIds = stats.stream().map(UserStat::getUserId).collect(Collectors.toSet());

            // Đảm bảo mọi bạn bè trong targetUserIds đều có bản ghi hiển thị trên bảng xếp hạng
            for (Long tId : targetUserIds) {
                if (!foundUserIds.contains(tId)) {
                    UserStat defaultStat = UserStat.builder()
                            .userId(tId)
                            .xpTotal(0L)
                            .xpThisWeek(0)
                            .level(1)
                            .streakCurrent(0)
                            .build();
                    stats.add(defaultStat);
                    try {
                        userStatRepository.save(defaultStat);
                    } catch (Exception e) {
                        log.debug("Không thể persist default UserStat cho userId {}: {}", tId, e.getMessage());
                    }
                }
            }

            // Sắp xếp lại theo điểm XP tuần giảm dần
            stats.sort((a, b) -> {
                int xpA = a.getXpThisWeek() != null ? a.getXpThisWeek() : 0;
                int xpB = b.getXpThisWeek() != null ? b.getXpThisWeek() : 0;
                return Integer.compare(xpB, xpA);
            });
        } else {
            // Toàn hệ thống: Top 10 học viên có điểm tuần cao nhất
            stats = userStatRepository.findTop10ByOrderByXpThisWeekDesc();
        }

        // Lấy thông tin user hiện tại
        UserStat myStat = userStatRepository.findById(userId).orElse(null);
        int myWeeklyXp = (myStat != null && myStat.getXpThisWeek() != null) ? myStat.getXpThisWeek() : 0;
        int myRank = 1;
        if (!isFriendsMode) {
            myRank = (int) userStatRepository.countByXpThisWeekGreaterThan(myWeeklyXp) + 1;
        }

        List<Map<String, Object>> rankList = new ArrayList<>();
        int currentRank = 1;
        boolean meIncludedInList = false;

        for (UserStat us : stats) {
            Map<String, Object> item = new HashMap<>();
            item.put("rank", currentRank);
            item.put("userId", us.getUserId());
            item.put("weeklyXp", us.getXpThisWeek() != null ? us.getXpThisWeek() : 0);
            item.put("totalXp", us.getXpTotal() != null ? us.getXpTotal() : 0L);
            item.put("level", us.getLevel() != null ? us.getLevel() : 1);
            item.put("streak", us.getStreakCurrent() != null ? us.getStreakCurrent() : 0);
            item.put("isMe", us.getUserId().equals(userId));

            // Lấy thông tin hiển thị (tên, avatar) qua authServiceClient hoặc fallback từ friendInfo
            String displayName = "Học viên #" + us.getUserId();
            String username = "learner_" + us.getUserId();
            String avatarUrl = null;

            if (friendInfoFallback.containsKey(us.getUserId())) {
                String[] info = friendInfoFallback.get(us.getUserId());
                if (info[0] != null && !info[0].isBlank()) displayName = info[0];
                if (info[1] != null && !info[1].isBlank()) avatarUrl = info[1];
            }

            try {
                ClientApiResponse<Map<String, Object>> profileRes = authServiceClient.getUserProfile(us.getUserId());
                if (profileRes != null && profileRes.getData() != null) {
                    Map<String, Object> profile = profileRes.getData();
                    if (profile.get("displayName") != null) displayName = profile.get("displayName").toString();
                    if (profile.get("username") != null) username = profile.get("username").toString();
                    if (profile.get("avatarUrl") != null) avatarUrl = profile.get("avatarUrl").toString();
                }
            } catch (Exception e) {
                log.debug("Fallback profile cho user {}: {}", us.getUserId(), e.getMessage());
            }

            item.put("displayName", displayName);
            item.put("username", username);
            item.put("avatarUrl", avatarUrl);
            item.put("trend", currentRank <= 3 ? "up" : "same");
            item.put("delta", currentRank <= 3 ? "+" + (4 - currentRank) : "0");

            if (us.getUserId().equals(userId)) {
                meIncludedInList = true;
                myRank = currentRank;
            }

            rankList.add(item);
            currentRank++;
        }

        // Nếu user chưa có trong rankList (nằm ngoài top 10), gán rank thực tế
        if (!meIncludedInList && myStat != null) {
            // myRank đã được tính chính xác bằng countByXpThisWeekGreaterThan
        }

        String leagueTitle = (myStat != null && myStat.getLeague() != null)
                ? myStat.getLeague().name() + " League"
                : "Bronze League";

        return LeaderboardResponseDTO.builder()
                .leagueName(isFriendsMode ? "Bảng Xếp Hạng Bạn Bè" : "Bảng Xếp Hạng Toàn Hệ Thống (" + leagueTitle + ")")
                .weekNumber(LocalDate.now().get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR))
                .userRank(myRank)
                .userWeeklyXp(myWeeklyXp)
                .rankList(rankList)
                .build();
    }

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static boolean claimedToday(UserStat stat) {
        return stat != null && LocalDate.now(VN_ZONE).equals(stat.getDailyQuestClaimedDate());
    }

    @Override
    @Transactional(readOnly = true)
    public DailyQuestResponseDTO getDailyQuest(Long userId) {
        UserStat stat = userStatRepository.findById(userId).orElse(null);
        DailyTaskPlanner.DailyPlan plan = dailyTaskPlanner.planFor(userId);
        return DailyQuestResponseDTO.builder()
                .id(1L)
                .challengeDate(LocalDate.now(VN_ZONE))
                .theme(plan.level().level() != null ? "Nhiệm vụ trình độ " + plan.level().level() : "Nhiệm vụ hằng ngày")
                .difficulty(plan.level().level() != null ? plan.level().level() : "MEDIUM")
                .cefrLevel(plan.level().level())
                .estimatedMinutes(plan.level().minutes())
                .totalXpReward(plan.level().xpReward())
                .gemReward(plan.level().gemReward())
                .isClaimed(claimedToday(stat))
                .tasks(plan.tasks())
                .build();
    }

    @Override
    @Transactional
    public GamificationDashboardDTO claimDailyQuestReward(Long userId, Long questId) {
        UserStat stat = userStatRepository.findById(userId)
                .orElseGet(() -> createDefaultUserStat(userId));

        if (claimedToday(stat)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Bạn đã nhận thưởng nhiệm vụ hôm nay");
        }
        DailyTaskPlanner.DailyPlan plan = dailyTaskPlanner.planFor(userId);
        if (!plan.allCompleted()) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Hoàn thành tất cả nhiệm vụ hôm nay để nhận thưởng");
        }

        long currentXp = stat.getXpTotal() != null ? stat.getXpTotal() : 0L;
        int currentGems = stat.getGems() != null ? stat.getGems() : 0;

        int questsCompleted = (stat.getDailyQuestsCompleted() != null ? stat.getDailyQuestsCompleted() : 0) + 1;
        stat.setDailyQuestsCompleted(questsCompleted);

        // Huy hiệu đạt được sau lần hoàn thành này (nhiệm vụ, chuỗi ngày học)
        Set<Long> owned = userBadgeRepository.findByUserId(userId).stream()
                .map(UserBadge::getBadgeId)
                .collect(Collectors.toSet());
        List<BadgeDefinition> earned = BadgeRules.newlyEarned(
                badgeDefinitionRepository.findAll(),
                owned,
                Map.of(BadgeRules.DAILY_QUESTS_COMPLETED, questsCompleted,
                        BadgeRules.STREAK_DAYS, stat.getStreakCurrent() != null ? stat.getStreakCurrent() : 0));
        OffsetDateTime now = OffsetDateTime.now(VN_ZONE);
        for (BadgeDefinition badge : earned) {
            userBadgeRepository.save(UserBadge.builder()
                    .userId(userId)
                    .badgeId(badge.getId())
                    .earnedAt(now)
                    .isFeatured(false)
                    .build());
        }

        int xpReward = plan.level().xpReward() + BadgeRules.xpOf(earned);
        long newXp = currentXp + xpReward;
        stat.setXpTotal(newXp);
        stat.setXpThisWeek((stat.getXpThisWeek() != null ? stat.getXpThisWeek() : 0) + xpReward);
        stat.setGems(currentGems + plan.level().gemReward());
        stat.setDailyQuestClaimedDate(LocalDate.now(VN_ZONE));
        userStatRepository.save(stat);

        log.info("User {} claimed daily quest reward! New XP: {}, New Gems: {}", userId, stat.getXpTotal(), stat.getGems());

        // Phát sự kiện Hoàn thành mục tiêu học tập & Thăng cấp sang notification-service (Async)
        try {
            int oldLevel = (int) Math.floor(Math.sqrt(currentXp / 100.0)) + 1;
            int newLevel = (int) Math.floor(Math.sqrt(newXp / 100.0)) + 1;
            if (newLevel > oldLevel) {
                notificationProducerClient.sendLevelUp(userId, newLevel, newXp);
            }
            notificationProducerClient.sendDailyGoalAchieved(userId, xpReward);
        } catch (Exception e) {
            log.warn("Lỗi phát notification quest reward: {}", e.getMessage());
        }

        GamificationDashboardDTO dashboard = getDashboard(userId);
        dashboard.setNewBadges(earned.stream()
                .map(b -> BadgeResponseDTO.builder()
                        .id(b.getId())
                        .slug(b.getSlug())
                        .nameVi(b.getNameVi())
                        .descriptionVi(b.getDescriptionVi())
                        .category(b.getCategory() != null ? b.getCategory().name() : "GENERAL")
                        .rarity(b.getRarity() != null ? b.getRarity().name() : "COMMON")
                        .xpReward(b.getXpReward())
                        .isEarned(true)
                        .earnedAt(now)
                        .build())
                .toList());
        return dashboard;
    }

    /** Vật phẩm thật sự có tác dụng trong hệ thống; giá tính bằng Coin (người học kiếm Coin khi hoàn thành bài học). */
    private static final String STREAK_FREEZE = "STREAK_FREEZE";
    private static final int STREAK_FREEZE_PRICE_COINS = 200;
    private static final int STREAK_FREEZE_MAX_OWNED = 3;

    @Override
    @Transactional(readOnly = true)
    public List<ShopItemResponseDTO> getShopItems() {
        return List.of(
                ShopItemResponseDTO.builder()
                        .itemId(STREAK_FREEZE)
                        .nameVi("Bảo vệ chuỗi ngày học")
                        .descriptionVi("Giữ nguyên chuỗi ngày học khi bạn bỏ lỡ 1 ngày. Sở hữu tối đa "
                                + STREAK_FREEZE_MAX_OWNED + " vật phẩm.")
                        .priceGems(0)
                        .priceCoins(STREAK_FREEZE_PRICE_COINS)
                        .itemType(STREAK_FREEZE)
                        .build()
        );
    }

    @Override
    @Transactional
    public GamificationDashboardDTO buyShopItem(Long userId, ShopBuyRequestDTO request) {
        if (request.getItemId() == null || !STREAK_FREEZE.equalsIgnoreCase(request.getItemId().trim())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Vật phẩm không tồn tại trong cửa hàng");
        }
        int quantity = request.getQuantity() == null ? 1 : request.getQuantity();
        if (quantity < 1 || quantity > STREAK_FREEZE_MAX_OWNED) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Số lượng mua không hợp lệ");
        }

        UserStat stat = userStatRepository.findById(userId)
                .orElseGet(() -> createDefaultUserStat(userId));

        short owned = stat.getStreakFreezeCount() != null ? stat.getStreakFreezeCount() : 0;
        if (owned + quantity > STREAK_FREEZE_MAX_OWNED) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Bạn chỉ có thể sở hữu tối đa " + STREAK_FREEZE_MAX_OWNED + " vật phẩm bảo vệ chuỗi");
        }

        int price = STREAK_FREEZE_PRICE_COINS * quantity;
        int currentCoins = stat.getCoins() != null ? stat.getCoins() : 0;
        if (currentCoins < price) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Bạn không đủ Coin (cần " + price + ", hiện có " + currentCoins + ")");
        }

        stat.setCoins(currentCoins - price);
        stat.setStreakFreezeCount((short) (owned + quantity));
        userStatRepository.save(stat);
        log.info("User {} bought {} x{}. Remaining coins: {}", userId, STREAK_FREEZE, quantity, stat.getCoins());
        return getDashboard(userId);
    }

    private UserStat createDefaultUserStat(Long userId) {
        UserStat stat = UserStat.builder()
                .userId(userId)
                .xpTotal(0L)
                .xpThisWeek(0)
                .level(1)
                .coins(0)
                .gems(0)
                .hearts((short) 5)
                .streakCurrent(0)
                .streakLongest(0)
                .streakFreezeCount((short) 0)
                .league(LeagueLevel.BRONZE)
                .totalStudyDays(0)
                .longestSessionMin(0)
                .build();
        return userStatRepository.save(stat);
    }
}
