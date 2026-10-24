package com.englishsmart.learning.service;

import com.englishsmart.learning.dto.request.ShopBuyRequestDTO;
import com.englishsmart.learning.dto.response.*;

import java.util.List;

public interface GamificationService {

    GamificationDashboardDTO getDashboard(Long userId);

    List<BadgeResponseDTO> getBadges(Long userId);

    LeaderboardResponseDTO getLeaderboard(Long userId);

    LeaderboardResponseDTO getLeaderboard(Long userId, String type);

    void recordDailyStreak(Long userId);

    DailyQuestResponseDTO getDailyQuest(Long userId);

    GamificationDashboardDTO claimDailyQuestReward(Long userId, Long questId);

    List<ShopItemResponseDTO> getShopItems();

    GamificationDashboardDTO buyShopItem(Long userId, ShopBuyRequestDTO request);
}
