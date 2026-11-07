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

    @Override
    @Transactional(readOnly = true)
    public DailyQuestResponseDTO getDailyQuest(Long userId) {
        return DailyQuestResponseDTO.builder()
                .id(1L)
                .challengeDate(LocalDate.now())
                .theme("Thử Thách Hằng Ngày: Siêu Học Viên")
                .difficulty("MEDIUM")
                .totalXpReward(50)
                .isClaimed(false)
                .tasks(List.of(
                        Map.of("taskId", 1, "descriptionVi", "Học và ôn tập 10 từ vựng Flashcard", "targetCount", 10, "currentCount", 10, "isCompleted", true),
                        Map.of("taskId", 2, "descriptionVi", "Hoàn thành 1 bài đọc hiểu Reading", "targetCount", 1, "currentCount", 1, "isCompleted", true),
                        Map.of("taskId", 3, "descriptionVi", "Đạt 30 XP trong ngày", "targetCount", 30, "currentCount", 30, "isCompleted", true)
                ))
                .build();
    }

    @Override
    @Transactional
    public GamificationDashboardDTO claimDailyQuestReward(Long userId, Long questId) {
        UserStat stat = userStatRepository.findById(userId)
                .orElseGet(() -> createDefaultUserStat(userId));

        long currentXp = stat.getXpTotal() != null ? stat.getXpTotal() : 350L;
        int currentGems = stat.getGems() != null ? stat.getGems() : 85;

        long newXp = currentXp + 50;
        stat.setXpTotal(newXp);
        stat.setGems(currentGems + 10);
        userStatRepository.save(stat);

        log.info("User {} claimed daily quest reward! New XP: {}, New Gems: {}", userId, stat.getXpTotal(), stat.getGems());

        // Phát sự kiện Hoàn thành mục tiêu học tập & Thăng cấp sang notification-service (Async)
        try {
            int oldLevel = (int) Math.floor(Math.sqrt(currentXp / 100.0)) + 1;
            int newLevel = (int) Math.floor(Math.sqrt(newXp / 100.0)) + 1;
            if (newLevel > oldLevel) {
                notificationProducerClient.sendLevelUp(userId, newLevel, newXp);
            }
            notificationProducerClient.sendDailyGoalAchieved(userId, 50);
        } catch (Exception e) {
            log.warn("Lỗi phát notification quest reward: {}", e.getMessage());
        }

        return getDashboard(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShopItemResponseDTO> getShopItems() {
        return List.of(
                ShopItemResponseDTO.builder()
                        .itemId("STREAK_FREEZE")
                        .nameVi("Bảo Vệ Chuỗi (Streak Freeze)")
                        .descriptionVi("Tự động bảo vệ chuỗi ngày học liên tục khi bạn bận nghỉ 1 ngày")
                        .iconUrl("https://cdn.smartenglish.com/shop/streak_freeze.png")
                        .priceGems(50)
                        .priceCoins(0)
                        .itemType("STREAK_FREEZE")
                        .build(),
                ShopItemResponseDTO.builder()
                        .itemId("HEART_REFILL")
                        .nameVi("Hồi Phục 5 Mạng (Heart Refill)")
                        .descriptionVi("Hồi phục ngay lập tức 5 mạng học để tiếp tục làm bài tập")
                        .iconUrl("https://cdn.smartenglish.com/shop/heart_refill.png")
                        .priceGems(30)
                        .priceCoins(0)
                        .itemType("HEART_REFILL")
                        .build(),
                ShopItemResponseDTO.builder()
                        .itemId("DOUBLE_XP_BOOST")
                        .nameVi("Nhân Đôi XP (Double XP 30 Min)")
                        .descriptionVi("Tăng gấp đôi điểm kinh nghiệm XP nhận được trong 30 phút")
                        .iconUrl("https://cdn.smartenglish.com/shop/double_xp.png")
                        .priceGems(80)
                        .priceCoins(0)
                        .itemType("XP_BOOST")
                        .build()
        );
    }

    @Override
    @Transactional
    public GamificationDashboardDTO buyShopItem(Long userId, ShopBuyRequestDTO request) {
        UserStat stat = userStatRepository.findById(userId)
                .orElseGet(() -> createDefaultUserStat(userId));

        int currentGems = stat.getGems() != null ? stat.getGems() : 100;
        int price = "STREAK_FREEZE".equalsIgnoreCase(request.getItemId()) ? 50 : 30;

        if (currentGems < price) {
            throw new RuntimeException("Bạn không đủ Gems để mua vật phẩm này (Cần: " + price + " Gems, Hiện có: " + currentGems + " Gems)");
        }

        stat.setGems(currentGems - price);
        if ("STREAK_FREEZE".equalsIgnoreCase(request.getItemId())) {
            short freeze = stat.getStreakFreezeCount() != null ? stat.getStreakFreezeCount() : 0;
            stat.setStreakFreezeCount((short) (freeze + request.getQuantity()));
        } else if ("HEART_REFILL".equalsIgnoreCase(request.getItemId())) {
            stat.setHearts((short) 5);
        }

        userStatRepository.save(stat);
        log.info("User {} bought item {}. Remaining Gems: {}", userId, request.getItemId(), stat.getGems());
        return getDashboard(userId);
    }

    private UserStat createDefaultUserStat(Long userId) {
        UserStat stat = UserStat.builder()
                .userId(userId)
                .xpTotal(350L)
                .xpThisWeek(120)
                .level(3)
                .coins(450)
                .gems(100)
                .hearts((short) 5)
                .streakCurrent(5)
                .streakLongest(12)
                .streakFreezeCount((short) 1)
                .league(LeagueLevel.SILVER)
                .totalStudyDays(14)
                .longestSessionMin(45)
                .build();
        return userStatRepository.save(stat);
    }
}
