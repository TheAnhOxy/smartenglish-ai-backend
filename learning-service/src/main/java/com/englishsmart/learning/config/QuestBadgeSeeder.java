package com.englishsmart.learning.config;

import com.englishsmart.learning.entity.BadgeDefinition;
import com.englishsmart.learning.enums.BadgeCategory;
import com.englishsmart.learning.enums.BadgeRarity;
import com.englishsmart.learning.repository.BadgeDefinitionRepository;
import com.englishsmart.learning.util.BadgeRules;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Bảo đảm có bộ huy hiệu nhiệm vụ hằng ngày (Flyway đang tắt nên không seed bằng migration).
 * Chỉ thêm huy hiệu còn thiếu theo slug, không sửa huy hiệu admin đã chỉnh.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class QuestBadgeSeeder implements ApplicationRunner {

    private final BadgeDefinitionRepository badgeDefinitionRepository;

    static final List<BadgeDefinition> QUEST_BADGES = List.of(
            badge("quest_first", "Nhiệm Vụ Đầu Tiên", "Hoàn thành nhiệm vụ hằng ngày lần đầu tiên.", 1, BadgeRarity.COMMON, 20),
            badge("quest_7", "Chiến Binh Nhiệm Vụ", "Hoàn thành nhiệm vụ hằng ngày 7 lần.", 7, BadgeRarity.RARE, 100),
            badge("quest_30", "Huyền Thoại Kỷ Luật", "Hoàn thành nhiệm vụ hằng ngày 30 lần.", 30, BadgeRarity.EPIC, 300)
    );

    private static BadgeDefinition badge(String slug, String name, String desc, int value, BadgeRarity rarity, int xp) {
        return BadgeDefinition.builder()
                .slug(slug)
                .nameVi(name)
                .descriptionVi(desc)
                .category(BadgeCategory.SPECIAL)
                .conditionType(BadgeRules.DAILY_QUESTS_COMPLETED)
                .conditionValue(value)
                .rarity(rarity)
                .xpReward(xp)
                .seriesId(10)
                .build();
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        try {
            for (BadgeDefinition template : QUEST_BADGES) {
                if (badgeDefinitionRepository.findBySlug(template.getSlug()).isEmpty()) {
                    badgeDefinitionRepository.save(BadgeDefinition.builder()
                            .slug(template.getSlug())
                            .nameVi(template.getNameVi())
                            .descriptionVi(template.getDescriptionVi())
                            .category(template.getCategory())
                            .conditionType(template.getConditionType())
                            .conditionValue(template.getConditionValue())
                            .rarity(template.getRarity())
                            .xpReward(template.getXpReward())
                            .seriesId(template.getSeriesId())
                            .build());
                    log.info("[Badges] Thêm huy hiệu nhiệm vụ {}", template.getSlug());
                }
            }
        } catch (Exception e) {
            // Không chặn service khởi động nếu DB tạm thời lỗi; lần khởi động sau sẽ bổ sung
            log.warn("[Badges] Không seed được huy hiệu nhiệm vụ: {}", e.getMessage());
        }
    }
}
