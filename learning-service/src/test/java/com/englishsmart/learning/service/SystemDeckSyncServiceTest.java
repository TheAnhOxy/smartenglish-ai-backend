package com.englishsmart.learning.service;

import com.englishsmart.learning.client.ContentServiceClient;
import com.englishsmart.learning.client.dto.ClientApiResponse;
import com.englishsmart.learning.client.dto.PageClientDTO;
import com.englishsmart.learning.client.dto.TopicClientDTO;
import com.englishsmart.learning.client.dto.WordExploreClientDTO;
import com.englishsmart.learning.entity.Deck;
import com.englishsmart.learning.entity.DeckCard;
import com.englishsmart.learning.enums.DeckSource;
import com.englishsmart.learning.repository.DeckCardRepository;
import com.englishsmart.learning.repository.DeckRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SystemDeckSyncServiceTest {

    @Mock private DeckRepository deckRepository;
    @Mock private DeckCardRepository deckCardRepository;
    @Mock private ContentServiceClient content;
    @Mock private StringRedisTemplate redis;
    @Mock private ValueOperations<String, String> ops;
    @Mock private CacheManager cacheManager;

    private SystemDeckSyncService service;
    private Deck deck;

    @BeforeEach
    void setUp() {
        service = new SystemDeckSyncService(deckRepository, deckCardRepository, content, redis, cacheManager);
        deck = Deck.builder().id(60L).name("📰 Truyền thông & Báo chí").source(DeckSource.SYSTEM_TOPIC).cardCount(4).build();
        when(deckRepository.findById(60L)).thenReturn(Optional.of(deck));
        when(redis.opsForValue()).thenReturn(ops);
        when(redis.hasKey(anyString())).thenReturn(false);
        when(ops.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        TopicClientDTO other = TopicClientDTO.builder().id(1L).nameVi("Du lịch & Di chuyển").build();
        TopicClientDTO topic = TopicClientDTO.builder().id(15L).nameVi("Truyền thông & Báo chí").build();
        when(content.getTopics()).thenReturn(ClientApiResponse.<List<TopicClientDTO>>builder().data(List.of(other, topic)).build());
        cards = new ArrayList<>(List.of(card(1L, 143L, "ad  /æd/", 1), card(2L, 156L, "advertise  /ˈædvətaɪz/", 2)));
        when(deckCardRepository.findAllByDeckIdOrdered(60L)).thenAnswer(i -> cards);
        when(deckCardRepository.findStudiedCardIdsByDeckId(60L)).thenReturn(Set.of());
        when(deckCardRepository.findMaxPositionByDeckId(60L)).thenReturn((short) 4);
        when(deckCardRepository.countActiveByDeckId(60L)).thenReturn(5L);
    }

    private List<DeckCard> cards;

    private DeckCard card(Long id, Long wordId, String front, int pos) {
        return DeckCard.builder().id(id).deck(deck).wordId(wordId).customFront(front)
                .position((short) pos).isSuspended(false).build();
    }

    @SuppressWarnings("unchecked")
    private List<List<DeckCard>> savedLists() {
        ArgumentCaptor<List<DeckCard>> cap = ArgumentCaptor.forClass(List.class);
        verify(deckCardRepository, atLeast(0)).saveAll(cap.capture());
        return cap.getAllValues();
    }

    private static WordExploreClientDTO word(long id, String w, String ipa, String vi, String ex) {
        return WordExploreClientDTO.builder().id(id).word(w).ipaUs(ipa)
                .meanings(List.of(new WordExploreClientDTO.WordMeaningClientDTO(vi, null, null)))
                .examples(ex == null ? List.of() : List.of(new WordExploreClientDTO.WordExampleClientDTO(ex, null)))
                .build();
    }

    private void page(int page, int totalPages, WordExploreClientDTO... items) {
        PageClientDTO<WordExploreClientDTO> p = PageClientDTO.<WordExploreClientDTO>builder()
                .items(List.of(items)).page(page).totalPages(totalPages).total(items.length).build();
        when(content.exploreWordsPage(eq(15L), eq(page), anyInt()))
                .thenReturn(ClientApiResponse.<PageClientDTO<WordExploreClientDTO>>builder().data(p).build());
    }

    @SuppressWarnings("unchecked")
    @Test
    void addsOnlyMissingWordsOfMatchingTopic_andMarksSynced() {
        page(1, 2, word(143, "ad", "/æd/", "quảng cáo", null),
                word(200, "journalist", "ˈdʒɜː.nə.lɪst", "nhà báo", "She is a journalist."));
        page(2, 2, word(156, "advertise", "/ˈædvətaɪz/", "quảng cáo", null),
                word(201, "headline", null, "tiêu đề", null));

        int added = service.syncIfStale(60L);

        assertThat(added).isEqualTo(2);
        ArgumentCaptor<List<DeckCard>> cap = ArgumentCaptor.forClass(List.class);
        verify(deckCardRepository).saveAll(cap.capture());
        List<DeckCard> cards = cap.getValue();
        assertThat(cards).extracting(DeckCard::getWordId).containsExactly(200L, 201L);
        assertThat(cards.get(0).getCustomFront()).isEqualTo("journalist  /ˈdʒɜː.nə.lɪst/");
        assertThat(cards.get(0).getCustomBack()).isEqualTo("nhà báo\nVí dụ: She is a journalist.");
        assertThat(cards.get(1).getCustomFront()).isEqualTo("headline");
        assertThat(cards).extracting(DeckCard::getPosition).containsExactly((short) 5, (short) 6);
        assertThat(deck.getCardCount()).isEqualTo(5);
        verify(ops).set(eq("learning:sysdeck:v2:synced:60"), eq("2"), any(Duration.class));
        verify(redis).delete("learning:sysdeck:lock:60");
    }

    @Test
    void skipsWhenRecentlySynced() {
        when(redis.hasKey("learning:sysdeck:v2:synced:60")).thenReturn(true);
        assertThat(service.syncIfStale(60L)).isZero();
        verifyNoInteractions(content);
        verify(deckCardRepository, never()).saveAll(any());
    }

    @Test
    void skipsWhenAnotherRequestHoldsTheLock() {
        when(ops.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);
        assertThat(service.syncIfStale(60L)).isZero();
        verifyNoInteractions(content);
    }

    @Test
    void noMatchingTopic_addsNothing() {
        deck.setName("📚 Work and Jobs");
        assertThat(service.syncIfStale(60L)).isZero();
        verify(deckCardRepository, never()).saveAll(any());
        verify(content, never()).exploreWordsPage(anyLong(), anyInt(), anyInt());
    }

    @Test
    void nonSystemDeck_isIgnored() {
        deck.setSource(DeckSource.MANUAL);
        assertThat(service.syncIfStale(60L)).isZero();
        verifyNoInteractions(content);
    }

    @Test
    void contentServiceDown_doesNotThrow_andIsNotMarkedSynced() {
        when(content.getTopics()).thenThrow(new RuntimeException("content-service down"));
        assertThat(service.syncIfStale(60L)).isZero();
        verify(ops, never()).set(eq("learning:sysdeck:v2:synced:60"), anyString(), any(Duration.class));
        verify(redis).delete("learning:sysdeck:lock:60");
    }

    @Test
    void redisDown_stillSyncs() {
        when(redis.hasKey(anyString())).thenThrow(new RedisConnectionFailureException("down"));
        page(1, 1, word(200, "journalist", "/x/", "nhà báo", null));
        assertThat(service.syncIfStale(60L)).isEqualTo(1);
        verify(redis, never()).delete("learning:sysdeck:lock:60");
        verify(redis).delete("learning:sysdeck:cards:60");
    }

    @Test
    void normalizeIgnoresEmojiAndCase() {
        assertThat(SystemDeckSyncService.normalize("🗣️ Đời sống & Giao tiếp"))
                .isEqualTo(SystemDeckSyncService.normalize("đời sống & giao tiếp"));
        assertThat(SystemDeckSyncService.normalize("👨‍👩‍👧‍👦 Gia đình & Mối quan hệ")).isEqualTo("gia đình & mối quan hệ");
    }

    @Test
    void staleSeedCards_areRelinkedOrSuspended_andDuplicatesKeepStudiedCard() {
        // seed cũ: wordId lệch, một thẻ ngoài chủ đề, hai thẻ cùng chữ "journalist" (thẻ sau đã có người học)
        cards = new ArrayList<>(List.of(
                card(1L, 9L, "ad  /æd/", 1),
                card(2L, 205L, "Collaboration  /x/", 2),
                card(3L, null, "journalist", 3),
                card(4L, 77L, "Journalist  /y/", 4)));
        when(deckCardRepository.findStudiedCardIdsByDeckId(60L)).thenReturn(Set.of(4L));
        page(1, 1, word(143, "ad", "/æd/", "quảng cáo", null),
                word(200, "journalist", null, "nhà báo", null),
                word(201, "headline", null, "tiêu đề", null),
                word(202, "Headline", null, "tiêu đề", null));

        int added = service.syncIfStale(60L);

        assertThat(added).isEqualTo(1);
        DeckCard ad = cards.get(0), collab = cards.get(1), dupNew = cards.get(2), studied = cards.get(3);
        assertThat(ad.getWordId()).isEqualTo(143L);
        assertThat(ad.getIsSuspended()).isFalse();
        assertThat(collab.getIsSuspended()).isTrue();
        assertThat(studied.getIsSuspended()).isFalse();
        assertThat(studied.getWordId()).isEqualTo(200L);
        assertThat(dupNew.getIsSuspended()).isTrue();
        List<List<DeckCard>> saved = savedLists();
        assertThat(saved).hasSize(2);
        assertThat(saved.get(1)).extracting(DeckCard::getWordId).containsExactly(201L);
    }

    @Test
    void suspendedCard_isRestored_whenWordReturnsToTopic() {
        DeckCard old = card(5L, 1L, "headline", 5);
        old.setIsSuspended(true);
        cards.add(old);
        page(1, 1, word(143, "ad", null, "quảng cáo", null), word(156, "advertise", null, "quảng cáo", null),
                word(201, "headline", null, "tiêu đề", null));

        assertThat(service.syncIfStale(60L)).isZero();
        assertThat(old.getIsSuspended()).isFalse();
        assertThat(old.getWordId()).isEqualTo(201L);
    }

    @Test
    void frontWordStripsIpa() {
        assertThat(SystemDeckSyncService.frontWord("take part  /teɪk pɑːt/")).isEqualTo("take part");
        assertThat(SystemDeckSyncService.frontWord("ad /æd/")).isEqualTo("ad ");
        assertThat(SystemDeckSyncService.wordKey(" Ad ")).isEqualTo("ad");
    }
}
