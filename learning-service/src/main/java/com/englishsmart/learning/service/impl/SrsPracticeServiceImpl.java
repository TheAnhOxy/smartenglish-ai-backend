package com.englishsmart.learning.service.impl;

import com.englishsmart.learning.converter.DeckConverter;
import com.englishsmart.learning.dto.request.SrsReviewRequestDTO;
import com.englishsmart.learning.dto.response.DeckCardResponseDTO;
import com.englishsmart.learning.dto.response.FlashcardStudyResponseDTO;
import com.englishsmart.learning.dto.response.SrsReviewResponseDTO;
import com.englishsmart.learning.entity.Deck;
import com.englishsmart.learning.entity.DeckCard;
import com.englishsmart.learning.entity.ReviewLog;
import com.englishsmart.learning.entity.SrsState;
import com.englishsmart.learning.entity.UserStat;
import com.englishsmart.learning.enums.LeagueLevel;
import com.englishsmart.learning.enums.SrsStage;
import com.englishsmart.learning.exception.ResourceNotFoundException;
import com.englishsmart.learning.publisher.LearningEventPublisher;
import com.englishsmart.learning.repository.DeckCardRepository;
import com.englishsmart.learning.repository.ReviewLogRepository;
import com.englishsmart.learning.repository.SrsStateRepository;
import com.englishsmart.learning.repository.UserStatRepository;
import com.englishsmart.learning.service.SrsPracticeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SrsPracticeServiceImpl implements SrsPracticeService {

    private final SrsStateRepository srsStateRepository;
    private final com.englishsmart.learning.repository.DeckRepository deckRepository;
    private final DeckCardRepository deckCardRepository;
    private final ReviewLogRepository reviewLogRepository;
    private final UserStatRepository userStatRepository;
    private final DeckConverter deckConverter;
    private final LearningEventPublisher learningEventPublisher;
    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    @Transactional(readOnly = true)
    public FlashcardStudyResponseDTO getDueCardsForStudy(Long userId, Long deckId) {
        log.info("Lấy danh sách thẻ đến hạn ôn tập cho userId: {}, deckId: {}", userId, deckId);
        if (deckId != null) {
            Deck deck = deckRepository.findById(deckId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bộ thẻ với ID: " + deckId));
            boolean isOwner = deck.getUserId() != null && deck.getUserId().equals(userId);
            boolean isPublic = Boolean.TRUE.equals(deck.getIsPublic());
            boolean isSystem = deck.getSource() == com.englishsmart.learning.enums.DeckSource.SYSTEM_TOPIC;
            if (!isOwner && !isPublic && !isSystem) {
                throw new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.FORBIDDEN, "Bạn không có quyền truy cập bộ thẻ này");
            }
        }
        String redisKey = "srs:due:" + userId + ":" + (deckId != null ? deckId : "all");

        try {
            FlashcardStudyResponseDTO cached = (FlashcardStudyResponseDTO) redisTemplate.opsForValue().get(redisKey);
            if (cached != null) {
                log.info("Lấy danh sách thẻ đến hạn từ Redis Cache thành công (Key: {})", redisKey);
                return cached;
            }
        } catch (Exception e) {
            log.warn("Lỗi đọc Redis Cache: {}", e.getMessage());
        }

        List<SrsState> dueStates = srsStateRepository.findDueCardsForUser(userId, deckId, LocalDate.now());

        List<DeckCardResponseDTO> dueCardDTOs = dueStates.stream()
                .map(state -> deckConverter.toCardResponse(state.getDeckCard()))
                .collect(Collectors.toList());

        FlashcardStudyResponseDTO result = FlashcardStudyResponseDTO.builder()
                .totalDue(dueCardDTOs.size())
                .dueCards(dueCardDTOs)
                .build();

        try {
            redisTemplate.opsForValue().set(redisKey, result, Duration.ofMinutes(15));
        } catch (Exception e) {
            log.warn("Lỗi ghi Redis Cache: {}", e.getMessage());
        }

        return result;
    }

    @Override
    @Transactional
    public SrsReviewResponseDTO submitSrsReview(Long userId, SrsReviewRequestDTO request) {
        log.info("Đánh giá độ nhớ thẻ cardId: {} bởi userId: {}, rating: {}", request.getCardId(), userId, request.getRating());

        DeckCard card = deckCardRepository.findById(request.getCardId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thẻ học với ID: " + request.getCardId()));

        if (card.getDeck() != null) {
            Deck deck = card.getDeck();
            boolean isOwner = deck.getUserId() != null && deck.getUserId().equals(userId);
            boolean isPublic = Boolean.TRUE.equals(deck.getIsPublic());
            boolean isSystem = deck.getSource() == com.englishsmart.learning.enums.DeckSource.SYSTEM_TOPIC;
            if (!isOwner && !isPublic && !isSystem) {
                throw new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.FORBIDDEN, "Bạn không có quyền ôn tập thẻ này");
            }
        }

        SrsState srsState = srsStateRepository.findByUserIdAndDeckCard(userId, card)
                .orElseGet(() -> srsStateRepository.save(SrsState.builder()
                        .userId(userId)
                        .deckCard(card)
                        .intervalDays(1)
                        .repetitions(0)
                        .easeFactor(BigDecimal.valueOf(2.50))
                        .dueDate(LocalDate.now())
                        .srsStage(SrsStage.LEARNING)
                        .correctCount(0)
                        .incorrectCount(0)
                        .lapses(0)
                        .build()));

        int oldInterval = srsState.getIntervalDays() != null ? srsState.getIntervalDays() : 1;
        int repetitions = srsState.getRepetitions() != null ? srsState.getRepetitions() : 0;
        BigDecimal easeFactor = srsState.getEaseFactor() != null ? srsState.getEaseFactor() : BigDecimal.valueOf(2.50);
        short rating = request.getRating();

        int newInterval;
        if (rating < 2) {
            repetitions = 0;
            newInterval = 1;
            srsState.setLapses((srsState.getLapses() != null ? srsState.getLapses() : 0) + 1);
            srsState.setIncorrectCount((srsState.getIncorrectCount() != null ? srsState.getIncorrectCount() : 0) + 1);
            srsState.setSrsStage(SrsStage.LEARNING);
        } else {
            repetitions++;
            srsState.setCorrectCount((srsState.getCorrectCount() != null ? srsState.getCorrectCount() : 0) + 1);

            if (repetitions == 1) {
                newInterval = 1;
            } else if (repetitions == 2) {
                newInterval = 6;
            } else {
                newInterval = BigDecimal.valueOf(oldInterval)
                        .multiply(easeFactor)
                        .setScale(0, RoundingMode.HALF_UP)
                        .intValue();
            }

            if (newInterval > 30) {
                srsState.setSrsStage(SrsStage.MASTERED);
            } else {
                srsState.setSrsStage(SrsStage.REVIEW);
            }
        }

        double q = rating;
        double efDiff = 0.1 - (3.0 - q) * (0.08 + (3.0 - q) * 0.02);
        double newEfDouble = easeFactor.doubleValue() + efDiff;
        if (newEfDouble < 1.30) {
            newEfDouble = 1.30;
        }
        BigDecimal newEaseFactor = BigDecimal.valueOf(newEfDouble).setScale(2, RoundingMode.HALF_UP);

        srsState.setRepetitions(repetitions);
        srsState.setIntervalDays(newInterval);
        srsState.setEaseFactor(newEaseFactor);
        LocalDate nextDueDate = LocalDate.now().plusDays(newInterval);
        srsState.setDueDate(nextDueDate);

        srsStateRepository.save(srsState);

        ReviewLog reviewLog = ReviewLog.builder()
                .srsState(srsState)
                .rating(rating)
                .responseTimeMs(request.getResponseTimeMs() != null ? request.getResponseTimeMs() : 2000)
                .prevInterval(oldInterval)
                .newInterval(newInterval)
                .studyMode("srs")
                .build();
        reviewLogRepository.save(reviewLog);

        int xpEarned = rating >= 2 ? (10 + (rating == 3 ? 5 : 0)) : 2;
        UserStat userStat = userStatRepository.findById(userId)
                .orElseGet(() -> UserStat.builder()
                        .userId(userId)
                        .xpTotal(0L)
                        .xpThisWeek(0)
                        .level(1)
                        .coins(0)
                        .streakCurrent(1)
                        .streakLongest(1)
                        .league(LeagueLevel.BRONZE)
                        .build());

        userStat.setXpTotal((userStat.getXpTotal() != null ? userStat.getXpTotal() : 0L) + xpEarned);
        userStat.setXpThisWeek((userStat.getXpThisWeek() != null ? userStat.getXpThisWeek() : 0) + xpEarned);
        userStatRepository.save(userStat);

        SrsReviewResponseDTO response = SrsReviewResponseDTO.builder()
                .cardId(card.getId())
                .rating(rating)
                .srsStage(srsState.getSrsStage().name())
                .repetitions(repetitions)
                .intervalDays(newInterval)
                .easeFactor(newEaseFactor)
                .nextDueDate(nextDueDate)
                .xpEarned(xpEarned)
                .currentStreak(userStat.getStreakCurrent())
                .build();

        // Xóa cache Redis để lần query tới tự động lấy dữ liệu mới
        try {
            redisTemplate.delete("srs:due:" + userId + ":all");
            if (card.getDeck() != null) {
                redisTemplate.delete("srs:due:" + userId + ":" + card.getDeck().getId());
            }
        } catch (Exception e) {
            log.warn("Lỗi xóa Redis Cache: {}", e.getMessage());
        }

        // Gửi sự kiện Kafka bất đồng bộ
        learningEventPublisher.publishSrsReviewEvent(userId, response);

        return response;
    }
}
