package com.englishsmart.payment.service.impl;

import com.englishsmart.payment.dto.request.SubscribeRequestDTO;
import com.englishsmart.payment.dto.response.SubscriptionPlanDTO;
import com.englishsmart.payment.dto.response.SubscriptionStatusResponseDTO;
import com.englishsmart.payment.entity.Subscription;
import com.englishsmart.payment.enums.SubscriptionStatus;
import com.englishsmart.payment.enums.SubscriptionStore;
import com.englishsmart.payment.repository.SubscriptionRepository;
import com.englishsmart.payment.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionServiceImpl implements SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;

    @Override
    @Transactional(readOnly = true)
    public List<SubscriptionPlanDTO> getPlans() {
        return List.of(
                SubscriptionPlanDTO.builder()
                        .planId(1)
                        .nameEn("Free Learner")
                        .nameVi("Gói Miễn Phí Standard")
                        .descriptionVi("Dành cho người mới bắt đầu học từ vựng và làm quiz cơ bản")
                        .priceVnd(BigDecimal.ZERO)
                        .billingCycle("FREE")
                        .isPopular(false)
                        .features(List.of(
                                "Tra cứu từ vựng không giới hạn",
                                "Tạo 3 bộ thẻ từ vựng Flashcard",
                                "Làm Quiz kiểm tra cơ bản"
                        ))
                        .build(),
                SubscriptionPlanDTO.builder()
                        .planId(2)
                        .nameEn("Premium Monthly")
                        .nameVi("Gói Premium Theo Tháng")
                        .descriptionVi("Mở khóa toàn bộ tính năng AI Roleplay, Nhận diện hình ảnh và Lộ trình học tập")
                        .priceVnd(BigDecimal.valueOf(99000))
                        .billingCycle("MONTHLY")
                        .isPopular(true)
                        .features(List.of(
                                "Hội thoại AI Roleplay không giới hạn",
                                "Quét ảnh & Nhận diện vật thể không giới hạn",
                                "Lộ trình học tập cá nhân hóa & Placement Test",
                                "Báo cáo phân tích chuyên sâu 5 kỹ năng",
                                "Bảo vệ chuỗi Streak & Mạng học không giới hạn"
                        ))
                        .build(),
                SubscriptionPlanDTO.builder()
                        .planId(3)
                        .nameEn("Premium Yearly")
                        .nameVi("Gói Premium Theo Năm (Tiết Kiệm 50%)")
                        .descriptionVi("Trải nghiệm trọn vẹn toàn bộ dịch vụ AI cao cấp trong 1 năm")
                        .priceVnd(BigDecimal.valueOf(599000))
                        .billingCycle("YEARLY")
                        .isPopular(false)
                        .features(List.of(
                                "Toàn bộ quyền lợi gói Premium Monthly",
                                "Tặng 500 Gems hỗ trợ cửa hàng",
                                "Hỗ trợ 1-1 từ trợ lý AI 24/7"
                        ))
                        .build()
        );
    }

    @Override
    @Transactional
    public SubscriptionStatusResponseDTO subscribePlan(Long userId, SubscribeRequestDTO request) {
        Subscription subscription = subscriptionRepository.findByUserId(userId)
                .orElseGet(() -> Subscription.builder().userId(userId).build());

        subscription.setPlanId(request.getPlanId());
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setStore(SubscriptionStore.STRIPE);
        subscription.setStoreSubscriptionId("SUB_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        subscription.setCurrentPeriodStart(OffsetDateTime.now());

        if (request.getPlanId() == 3) {
            subscription.setCurrentPeriodEnd(OffsetDateTime.now().plusYears(1));
        } else {
            subscription.setCurrentPeriodEnd(OffsetDateTime.now().plusMonths(1));
        }

        Subscription saved = subscriptionRepository.save(subscription);
        log.info("User {} successfully subscribed to planId {}", userId, request.getPlanId());

        return mapToStatusResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public SubscriptionStatusResponseDTO getSubscriptionStatus(Long userId) {
        Subscription subscription = subscriptionRepository.findByUserId(userId)
                .orElseGet(() -> Subscription.builder()
                        .userId(userId)
                        .planId(1)
                        .status(SubscriptionStatus.ACTIVE)
                        .currentPeriodStart(OffsetDateTime.now().minusDays(30))
                        .currentPeriodEnd(OffsetDateTime.now().plusDays(365))
                        .build());

        return mapToStatusResponse(subscription);
    }

    private SubscriptionStatusResponseDTO mapToStatusResponse(Subscription sub) {
        boolean isPremium = sub.getPlanId() != null && sub.getPlanId() > 1 && sub.getStatus() == SubscriptionStatus.ACTIVE;
        String planName = sub.getPlanId() == 3 ? "Premium Yearly" : (sub.getPlanId() == 2 ? "Premium Monthly" : "Free Learner");

        return SubscriptionStatusResponseDTO.builder()
                .subscriptionId(sub.getId())
                .userId(sub.getUserId())
                .planId(sub.getPlanId() != null ? sub.getPlanId() : 1)
                .planName(planName)
                .status(sub.getStatus() != null ? sub.getStatus().name() : "ACTIVE")
                .currentPeriodStart(sub.getCurrentPeriodStart())
                .currentPeriodEnd(sub.getCurrentPeriodEnd())
                .isPremium(isPremium)
                .activeFeatures(isPremium ? List.of(
                        "AI Roleplay Practice",
                        "Unlimited Image Scan",
                        "Personalized Learning Path",
                        "Advanced Analytics",
                        "Unlimited Hearts"
                ) : List.of("Basic Vocabulary", "Basic Flashcards"))
                .build();
    }
}
