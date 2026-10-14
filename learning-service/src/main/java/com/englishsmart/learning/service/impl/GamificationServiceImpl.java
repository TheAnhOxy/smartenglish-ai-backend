package com.englishsmart.learning.service.impl;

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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class GamificationServiceImpl implements GamificationService {

    private final UserStatRepository userStatRepository;
    private final BadgeDefinitionRepository badgeDefinitionRepository;
    private final UserBadgeRepository userBadgeRepository;
    private final com.englishsmart.learning.client.NotificationProducerClient notificationProducerClient;

    @Override
    @Transactional
    public GamificationDashboardDTO getDashboard(Long userId) {
        UserStat stat = userStatRepository.findById(userId)
                .orElseGet(() -> createDefaultUserStat(userId));

        int level = (int) Math.floor(Math.sqrt((stat.getXpTotal() != null ? stat.getXpTotal() : 0) / 100.0)) + 1;

        return GamificationDashboardDTO.builder()
                .userId(userId)
                .level(stat.getLevel() != null ? stat.getLevel() : level)
                .xpTotal(stat.getXpTotal() != null ? stat.getXpTotal() : 350L)
                .xpThisWeek(stat.getXpThisWeek() != null ? stat.getXpThisWeek() : 120)
                .streakCurrent(stat.getStreakCurrent() != null ? stat.getStreakCurrent() : 5)
                .streakLongest(stat.getStreakLongest() != null ? stat.getStreakLongest() : 12)
                .streakFreezeCount(stat.getStreakFreezeCount() != null ? stat.getStreakFreezeCount() : (short) 1)
                .coins(stat.getCoins() != null ? stat.getCoins() : 450)
                .gems(stat.getGems() != null ? stat.getGems() : 85)
                .hearts(stat.getHearts() != null ? stat.getHearts() : (short) 5)
                .leagueLevel(stat.getLeague() != null ? stat.getLeague().name() : LeagueLevel.SILVER.name())
                .totalWordsLearned(128)
                .totalStudyDays(stat.getTotalStudyDays() != null ? stat.getTotalStudyDays() : 14)
                .longestSessionMin(stat.getLongestSessionMin() != null ? stat.getLongestSessionMin() : 45)
                .build();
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
        List<Map<String, Object>> rankList = List.of(
                Map.of("rank", 1, "userId", 101, "username", "alex_master", "displayName", "Alex Nguyen", "weeklyXp", 850, "avatarUrl", "https://cdn.smartenglish.com/avatars/user1.png"),
                Map.of("rank", 2, "userId", 102, "username", "english_pro", "displayName", "Trần Minh", "weeklyXp", 720, "avatarUrl", "https://cdn.smartenglish.com/avatars/user2.png"),
                Map.of("rank", 3, "userId", userId, "username", "current_learner", "displayName", "Bạn (Learner)", "weeklyXp", 540, "avatarUrl", "https://cdn.smartenglish.com/avatars/user3.png"),
                Map.of("rank", 4, "userId", 104, "username", "sarah_b2", "displayName", "Sarah Le", "weeklyXp", 480, "avatarUrl", "https://cdn.smartenglish.com/avatars/user4.png"),
                Map.of("rank", 5, "userId", 105, "username", "david_starter", "displayName", "David Pham", "weeklyXp", 390, "avatarUrl", "https://cdn.smartenglish.com/avatars/user5.png")
        );

        return LeaderboardResponseDTO.builder()
                .leagueName("Giải Đấu Bạc (Silver League)")
                .weekNumber(37)
                .userRank(3)
                .userWeeklyXp(540)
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
