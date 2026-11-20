package com.englishsmart.learning.util;

import com.englishsmart.learning.entity.BadgeDefinition;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Xét huy hiệu theo tiến độ của học viên. Mỗi huy hiệu có {@code conditionType} và mốc {@code conditionValue};
 * học viên đạt khi giá trị tiến độ tương ứng ≥ mốc. Loại điều kiện chưa theo dõi được thì bỏ qua.
 */
public final class BadgeRules {

    /** Số lần đã hoàn thành và nhận thưởng nhiệm vụ hằng ngày. */
    public static final String DAILY_QUESTS_COMPLETED = "DAILY_QUESTS_COMPLETED";
    /** Chuỗi ngày học liên tiếp hiện tại. */
    public static final String STREAK_DAYS = "STREAK_DAYS";

    private BadgeRules() {}

    /** Huy hiệu vừa đạt: chưa sở hữu và tiến độ đã chạm mốc. Giữ thứ tự danh sách đầu vào. */
    public static List<BadgeDefinition> newlyEarned(Collection<BadgeDefinition> all,
                                                    Set<Long> ownedIds,
                                                    Map<String, Integer> progress) {
        if (all == null || all.isEmpty() || progress == null) return List.of();
        return all.stream()
                .filter(b -> b.getId() != null && !ownedIds.contains(b.getId()))
                .filter(b -> b.getConditionType() != null && b.getConditionValue() != null)
                .filter(b -> {
                    Integer value = progress.get(b.getConditionType());
                    return value != null && value >= b.getConditionValue();
                })
                .toList();
    }

    /** Tổng XP thưởng thêm từ các huy hiệu. */
    public static int xpOf(Collection<BadgeDefinition> badges) {
        return badges.stream().mapToInt(b -> b.getXpReward() != null ? Math.max(0, b.getXpReward()) : 0).sum();
    }
}
