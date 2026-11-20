package com.englishsmart.learning.util;

import com.englishsmart.learning.entity.BadgeDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class BadgeRulesTest {

    private static BadgeDefinition badge(long id, String type, Integer value, Integer xp) {
        return BadgeDefinition.builder().id(id).slug("b" + id).conditionType(type).conditionValue(value).xpReward(xp).build();
    }

    private final List<BadgeDefinition> all = List.of(
            badge(1, BadgeRules.DAILY_QUESTS_COMPLETED, 1, 20),
            badge(2, BadgeRules.DAILY_QUESTS_COMPLETED, 7, 100),
            badge(3, BadgeRules.STREAK_DAYS, 7, 100),
            badge(4, "WORDS_MASTERED", 100, 250),
            badge(5, null, null, 0));

    @Test
    void lanDauHoanThanhNhiemVuChiNhanHuyHieuMocMot() {
        List<BadgeDefinition> earned = BadgeRules.newlyEarned(all, Set.of(),
                Map.of(BadgeRules.DAILY_QUESTS_COMPLETED, 1, BadgeRules.STREAK_DAYS, 2));
        assertThat(earned).extracting(BadgeDefinition::getId).containsExactly(1L);
        assertThat(BadgeRules.xpOf(earned)).isEqualTo(20);
    }

    @Test
    void khongTraoLaiHuyHieuDaCo() {
        List<BadgeDefinition> earned = BadgeRules.newlyEarned(all, Set.of(1L),
                Map.of(BadgeRules.DAILY_QUESTS_COMPLETED, 7, BadgeRules.STREAK_DAYS, 7));
        assertThat(earned).extracting(BadgeDefinition::getId).containsExactly(2L, 3L);
    }

    @Test
    void chuaDatMocHoacLoaiChuaTheoDoiThiKhongTrao() {
        assertThat(BadgeRules.newlyEarned(all, Set.of(),
                Map.of(BadgeRules.DAILY_QUESTS_COMPLETED, 0, BadgeRules.STREAK_DAYS, 6))).isEmpty();
        assertThat(BadgeRules.newlyEarned(List.of(), Set.of(), Map.of())).isEmpty();
    }
}
