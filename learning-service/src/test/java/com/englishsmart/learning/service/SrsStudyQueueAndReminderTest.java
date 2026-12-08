package com.englishsmart.learning.service;

import com.englishsmart.learning.converter.DeckConverter;
import com.englishsmart.learning.dto.response.DeckCardResponseDTO;
import com.englishsmart.learning.dto.response.StudyQueueResponseDTO;
import com.englishsmart.learning.entity.Deck;
import com.englishsmart.learning.entity.DeckCard;
import com.englishsmart.learning.entity.SrsState;
import com.englishsmart.learning.enums.DeckSource;
import com.englishsmart.learning.enums.SrsStage;
import com.englishsmart.learning.event.SrsDueReminderDomainEvent;
import com.englishsmart.learning.publisher.LearningEventPublisher;
import com.englishsmart.learning.repository.*;
import com.englishsmart.learning.scheduler.SrsDueReminderScheduler;
import com.englishsmart.learning.service.impl.SrsPracticeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Hàng đợi ôn tập theo đúng người học và nhắc ôn hằng ngày. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SrsStudyQueueAndReminderTest {

    @Mock private SrsStateRepository srsStateRepository;
    @Mock private DeckRepository deckRepository;
    @Mock private DeckCardRepository deckCardRepository;
    @Mock private ReviewLogRepository reviewLogRepository;
    @Mock private UserStatRepository userStatRepository;
    @Mock private LearningEventPublisher learningEventPublisher;
    @Mock private RedisTemplate<String, Object> redisTemplate;
    @Mock private com.englishsmart.learning.service.SystemDeckSyncService systemDeckSyncService;

    private SrsPracticeServiceImpl service;
    private Deck systemDeck;
    private final LocalDate today = LocalDate.now();

    @BeforeEach
    void setUp() {
        service = new SrsPracticeServiceImpl(srsStateRepository, deckRepository, deckCardRepository, reviewLogRepository,
                userStatRepository, new DeckConverter(new ModelMapper()), learningEventPublisher, redisTemplate, systemDeckSyncService);
        systemDeck = Deck.builder().id(5L).userId(1L).name("Gia đình").source(DeckSource.SYSTEM_TOPIC).isPublic(true).build();
        when(deckRepository.findById(5L)).thenReturn(Optional.of(systemDeck));
    }

    private DeckCard card(long id, Deck deck) {
        DeckCard c = new DeckCard();
        c.setId(id);
        c.setDeck(deck);
        c.setCustomFront("word" + id + "  /w/");
        c.setCustomBack("nghĩa " + id);
        c.setIsSuspended(false);
        c.setSrsStates(new ArrayList<>());
        return c;
    }

    private SrsState state(long userId, DeckCard c, LocalDate due) {
        SrsState s = SrsState.builder().id(c.getId() * 100 + userId).userId(userId).deckCard(c)
                .intervalDays(3).repetitions(2).dueDate(due).srsStage(SrsStage.REVIEW).build();
        c.getSrsStates().add(s);
        return s;
    }

    @Test
    @DisplayName("Bộ thẻ hệ thống: bổ sung từ còn thiếu của chủ đề trước khi lập hàng đợi; bộ thẻ riêng thì không")
    void systemDeckSyncedBeforeQueue() {
        when(deckCardRepository.findByDeckOrderByPositionAsc(systemDeck)).thenReturn(List.of());
        service.getStudyQueue(7L, 5L, 20);
        verify(systemDeckSyncService).syncIfStale(5L);

        Deck mine = Deck.builder().id(8L).userId(7L).name("Của tôi").source(DeckSource.MANUAL).build();
        when(deckRepository.findById(8L)).thenReturn(Optional.of(mine));
        when(deckCardRepository.findByDeckOrderByPositionAsc(mine)).thenReturn(List.of());
        service.getStudyQueue(7L, 8L, 20);
        verify(systemDeckSyncService, never()).syncIfStale(8L);
    }

    @Test
    @DisplayName("Hàng đợi: thẻ đến hạn trước, rồi thẻ mới; bỏ thẻ chưa tới hạn và thẻ tạm dừng")
    void queueOrdersDueThenNew() {
        DeckCard c1 = card(1, systemDeck), c2 = card(2, systemDeck), c3 = card(3, systemDeck),
                c4 = card(4, systemDeck), c5 = card(5, systemDeck);
        c5.setIsSuspended(true);
        SrsState s1 = state(7, c1, today.minusDays(2));
        SrsState s2 = state(7, c2, today.plusDays(4));
        when(srsStateRepository.findByUserIdAndDeckId(7L, 5L)).thenReturn(List.of(s1, s2));
        when(deckCardRepository.findByDeckOrderByPositionAsc(systemDeck)).thenReturn(List.of(c1, c2, c3, c4, c5));

        StudyQueueResponseDTO q = service.getStudyQueue(7L, 5L, 20);

        assertThat(q.getCards()).extracting(DeckCardResponseDTO::getId).containsExactly(1L, 3L, 4L);
        assertThat(q.getDueCount()).isEqualTo(1);
        assertThat(q.getNewCount()).isEqualTo(2);
        assertThat(q.getCards().get(0).getIsNew()).isFalse();
        assertThat(q.getCards().get(1).getIsNew()).isTrue();
        assertThat(q.getNextDueDate()).isEqualTo(today.plusDays(4));
        assertThat(q.getDeckName()).isEqualTo("Gia đình");
    }

    @Test
    @DisplayName("Trạng thái ôn của người khác không làm thẻ biến mất khỏi hàng đợi của mình")
    void otherUsersStateIgnored() {
        DeckCard c1 = card(1, systemDeck);
        state(99, c1, today.plusDays(10)); // của học viên khác
        when(srsStateRepository.findByUserIdAndDeckId(7L, 5L)).thenReturn(List.of());
        when(deckCardRepository.findByDeckOrderByPositionAsc(systemDeck)).thenReturn(List.of(c1));

        StudyQueueResponseDTO q = service.getStudyQueue(7L, 5L, 20);

        assertThat(q.getCards()).hasSize(1);
        assertThat(q.getCards().get(0).getIsNew()).isTrue();
        assertThat(q.getCards().get(0).getDueDate()).isNull();
    }


    @Test
    @DisplayName("Bộ thẻ hệ thống: danh sách thẻ lấy từ Redis, lần đầu đọc database rồi ghi vào Redis")
    @SuppressWarnings("unchecked")
    void systemDeckCardsCachedInRedis() {
        org.springframework.data.redis.core.ValueOperations<String, Object> ops = mock(org.springframework.data.redis.core.ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(ops);
        when(srsStateRepository.findByUserIdAndDeckId(7L, 5L)).thenReturn(List.of());
        DeckCard c1 = card(1, systemDeck);
        DeckCard hidden = card(2, systemDeck);
        hidden.setIsSuspended(true);
        when(deckCardRepository.findByDeckOrderByPositionAsc(systemDeck)).thenReturn(List.of(c1, hidden));

        assertThat(service.getStudyQueue(7L, 5L, 50).getNewCount()).isEqualTo(1);
        org.mockito.ArgumentCaptor<Object> saved = org.mockito.ArgumentCaptor.forClass(Object.class);
        verify(ops).set(org.mockito.ArgumentMatchers.eq("learning:sysdeck:cards:5"), saved.capture(), any(java.time.Duration.class));

        when(ops.get("learning:sysdeck:cards:5")).thenReturn(saved.getValue());
        clearInvocations(deckCardRepository);
        assertThat(service.getStudyQueue(7L, 5L, 50).getCards()).extracting(DeckCardResponseDTO::getId).containsExactly(1L);
        verify(deckCardRepository, never()).findByDeckOrderByPositionAsc(any());
    }

    @Test
    @DisplayName("Danh sách thẻ ghi vào Redis đọc lại được đúng kiểu")
    void systemDeckCardsSurviveRedisSerialization() {
        com.fasterxml.jackson.databind.ObjectMapper m = new com.fasterxml.jackson.databind.ObjectMapper();
        m.registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
        m.disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        m.activateDefaultTyping(com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator.instance,
                com.fasterxml.jackson.databind.ObjectMapper.DefaultTyping.NON_FINAL,
                com.fasterxml.jackson.annotation.JsonTypeInfo.As.PROPERTY);
        var ser = new org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer(m);
        var snap = new com.englishsmart.learning.dto.response.SystemDeckCardsDTO(List.of(
                DeckCardResponseDTO.builder().id(3L).deckId(5L).wordId(9L).customFront("ad  /æd/").position((short) 1).build()));
        Object back = ser.deserialize(ser.serialize(snap));
        assertThat(back).isInstanceOf(com.englishsmart.learning.dto.response.SystemDeckCardsDTO.class);
        assertThat(((com.englishsmart.learning.dto.response.SystemDeckCardsDTO) back).getCards().get(0).getCustomFront()).isEqualTo("ad  /æd/");
    }

    @Test
    @DisplayName("Giới hạn số thẻ mới mỗi lượt")
    void newLimitRespected() {
        List<DeckCard> cards = new ArrayList<>();
        for (long i = 1; i <= 30; i++) cards.add(card(i, systemDeck));
        when(srsStateRepository.findByUserIdAndDeckId(7L, 5L)).thenReturn(List.of());
        when(deckCardRepository.findByDeckOrderByPositionAsc(systemDeck)).thenReturn(cards);

        assertThat(service.getStudyQueue(7L, 5L, 10).getNewCount()).isEqualTo(10);
        assertThat(service.getStudyQueue(7L, 5L, 0).getCards()).isEmpty();

        List<DeckCard> big = new ArrayList<>();
        for (long i = 1; i <= 139; i++) big.add(card(i, systemDeck));
        when(deckCardRepository.findByDeckOrderByPositionAsc(systemDeck)).thenReturn(big);
        assertThat(service.getStudyQueue(7L, 5L, 1000).getNewCount()).isEqualTo(139);
    }

    @Test
    @DisplayName("Không có deckId: chỉ thẻ đến hạn của mọi bộ, không thêm thẻ mới")
    void allDecksDueOnly() {
        DeckCard c1 = card(1, systemDeck);
        SrsState s1 = state(7, c1, today);
        when(srsStateRepository.findDueCardsForUser(7L, null, today)).thenReturn(List.of(s1));

        StudyQueueResponseDTO q = service.getStudyQueue(7L, null, 20);

        assertThat(q.getDueCount()).isEqualTo(1);
        assertThat(q.getNewCount()).isZero();
        assertThat(q.getCards().get(0).getRepetitions()).isEqualTo(2);
        verifyNoInteractions(deckCardRepository);
    }

    @Test
    @DisplayName("Bộ thẻ riêng của người khác: bị từ chối")
    void privateDeckForbidden() {
        Deck other = Deck.builder().id(6L).userId(99L).source(DeckSource.MANUAL).isPublic(false).build();
        when(deckRepository.findById(6L)).thenReturn(Optional.of(other));
        assertThatThrownBy(() -> service.getStudyQueue(7L, 6L, 20)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    @DisplayName("Thẻ hiển thị trạng thái của chủ bộ thẻ, không lấy của người khác")
    void converterUsesOwnerState() {
        Deck mine = Deck.builder().id(8L).userId(7L).source(DeckSource.MANUAL).build();
        DeckCard c = card(1, mine);
        state(99, c, today.plusDays(9));
        state(7, c, today.plusDays(2));
        DeckCardResponseDTO dto = new DeckConverter(new ModelMapper()).toCardResponse(c);
        assertThat(dto.getDueDate()).isEqualTo(today.plusDays(2));
    }

    @Test
    @DisplayName("Nhắc ôn: phát sự kiện cho học viên có thẻ đến hạn, bỏ qua dòng không hợp lệ")
    void reminderPublishesPerUser() {
        when(srsStateRepository.countDueCardsByUser(today)).thenReturn(List.of(
                new Object[]{7L, 12L}, new Object[]{8L, 0L}, new Object[]{null, 3L}, new Object[]{9L, 1L}));
        SrsDueReminderScheduler scheduler = new SrsDueReminderScheduler(srsStateRepository, learningEventPublisher);

        int reminded = scheduler.remindDueCards(today);

        assertThat(reminded).isEqualTo(2);
        verify(learningEventPublisher).publishSrsDueReminder(7L, 12L, today);
        verify(learningEventPublisher).publishSrsDueReminder(9L, 1L, today);
        verifyNoMoreInteractions(learningEventPublisher);
    }

    @Test
    @DisplayName("Nhắc ôn: lỗi đọc CSDL không làm hỏng tác vụ")
    void reminderSurvivesRepositoryError() {
        when(srsStateRepository.countDueCardsByUser(any())).thenThrow(new RuntimeException("db down"));
        assertThat(new SrsDueReminderScheduler(srsStateRepository, learningEventPublisher).remindDueCards(today)).isZero();
        verifyNoInteractions(learningEventPublisher);
    }

    @Test
    @DisplayName("Sự kiện nhắc ôn có eventId cố định theo người học và ngày (chống gửi trùng)")
    void reminderEventIdDeterministic() {
        ApplicationEventPublisher spring = mock(ApplicationEventPublisher.class);
        LearningEventPublisher publisher = new LearningEventPublisher(spring);
        publisher.publishSrsDueReminder(7L, 5L, LocalDate.of(2026, 11, 18));
        publisher.publishSrsDueReminder(7L, 5L, LocalDate.of(2026, 11, 18));

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(spring, times(2)).publishEvent(captor.capture());
        SrsDueReminderDomainEvent e1 = (SrsDueReminderDomainEvent) captor.getAllValues().get(0);
        SrsDueReminderDomainEvent e2 = (SrsDueReminderDomainEvent) captor.getAllValues().get(1);
        assertThat(e1.getEnvelope().getEventId()).isEqualTo("srs-due-7-2026-11-18").isEqualTo(e2.getEnvelope().getEventId());
        assertThat(e1.getEnvelope().getEventType()).isEqualTo("SRS_DUE_REMINDER");
        assertThat(e1.getEnvelope().getPayload().getDueCount()).isEqualTo(5L);
    }
}
