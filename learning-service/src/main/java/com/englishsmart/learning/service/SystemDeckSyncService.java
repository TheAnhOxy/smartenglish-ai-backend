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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Bộ thẻ hệ thống (SYSTEM_TOPIC) của learning-service chỉ được seed vài thẻ, trong khi chủ đề cùng tên
 * bên content-service có đầy đủ từ vựng và vẫn được thêm từ mới. Trước khi lập hàng đợi ôn, bổ sung
 * các từ còn thiếu vào bộ thẻ.
 * Redis: cờ "đã đồng bộ" (tránh gọi content-service ở mỗi lần mở bộ thẻ) và khóa ngắn (tránh hai
 * yêu cầu cùng lúc chèn trùng thẻ).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SystemDeckSyncService {

    static final String SYNCED_KEY = "learning:sysdeck:synced:";
    static final String LOCK_KEY = "learning:sysdeck:lock:";
    static final Duration SYNCED_TTL = Duration.ofMinutes(30);
    static final Duration LOCK_TTL = Duration.ofSeconds(60);
    static final int PAGE_SIZE = 200;
    static final int MAX_PAGES = 20;

    private final DeckRepository deckRepository;
    private final DeckCardRepository deckCardRepository;
    private final ContentServiceClient contentServiceClient;
    private final StringRedisTemplate redis;
    private final CacheManager cacheManager;

    /**
     * Bổ sung thẻ còn thiếu cho bộ thẻ hệ thống nếu lâu chưa đồng bộ. Trả về số thẻ đã thêm.
     * Không bao giờ ném lỗi ra ngoài: nếu content-service hoặc Redis lỗi thì giữ nguyên bộ thẻ.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int syncIfStale(Long deckId) {
        if (deckId == null) return 0;
        boolean redisOk = true;
        try {
            if (Boolean.TRUE.equals(redis.hasKey(SYNCED_KEY + deckId))) return 0;
            Boolean locked = redis.opsForValue().setIfAbsent(LOCK_KEY + deckId, "1", LOCK_TTL);
            if (!Boolean.TRUE.equals(locked)) return 0;
        } catch (Exception e) {
            redisOk = false;
            log.warn("Redis không dùng được khi đồng bộ bộ thẻ {}: {}", deckId, e.getMessage());
        }
        try {
            int added = sync(deckId);
            if (redisOk) {
                redis.opsForValue().set(SYNCED_KEY + deckId, String.valueOf(added), SYNCED_TTL);
            }
            return added;
        } catch (Exception e) {
            log.warn("Không đồng bộ được bộ thẻ hệ thống {}: {}", deckId, e.getMessage());
            return 0;
        } finally {
            if (redisOk) {
                try {
                    redis.delete(LOCK_KEY + deckId);
                } catch (Exception ignored) {
                    // khóa tự hết hạn sau LOCK_TTL
                }
            }
        }
    }

    int sync(Long deckId) {
        Deck deck = deckRepository.findById(deckId).orElse(null);
        if (deck == null || deck.getSource() != DeckSource.SYSTEM_TOPIC) return 0;

        TopicClientDTO topic = findTopic(deck.getName());
        if (topic == null) return 0;

        Set<Long> existing = new HashSet<>(deckCardRepository.findWordIdsByDeckId(deckId));
        Number maxPos = deckCardRepository.findMaxPositionByDeckId(deckId);
        int position = maxPos != null ? maxPos.intValue() : 0;

        List<DeckCard> toAdd = new ArrayList<>();
        for (int page = 1; page <= MAX_PAGES; page++) {
            ClientApiResponse<PageClientDTO<WordExploreClientDTO>> res =
                    contentServiceClient.exploreWordsPage(topic.getId(), page, PAGE_SIZE);
            PageClientDTO<WordExploreClientDTO> data = res != null ? res.getData() : null;
            if (data == null || data.getItems() == null || data.getItems().isEmpty()) break;
            for (WordExploreClientDTO w : data.getItems()) {
                if (w.getId() == null || w.getWord() == null || !existing.add(w.getId())) continue;
                position = Math.min(position + 1, Short.MAX_VALUE);
                toAdd.add(DeckCard.builder()
                        .deck(deck)
                        .wordId(w.getId())
                        .customFront(front(w))
                        .customBack(back(w))
                        .position((short) position)
                        .isSuspended(false)
                        .build());
            }
            if (page >= data.getTotalPages()) break;
        }
        if (toAdd.isEmpty()) return 0;

        deckCardRepository.saveAll(toAdd);
        deck.setCardCount((int) deckCardRepository.countByDeckId(deckId));
        deckRepository.save(deck);
        evictDeckLists();
        log.info("Đã bổ sung {} thẻ cho bộ thẻ hệ thống {} ({})", toAdd.size(), deckId, deck.getName());
        return toAdd.size();
    }

    private TopicClientDTO findTopic(String deckName) {
        String key = normalize(deckName);
        if (key.isEmpty()) return null;
        ClientApiResponse<List<TopicClientDTO>> res = contentServiceClient.getTopics();
        if (res == null || res.getData() == null) return null;
        for (TopicClientDTO t : res.getData()) {
            if (key.equals(normalize(t.getNameVi())) || key.equals(normalize(t.getNameEn()))) return t;
        }
        return null;
    }

    /** Bỏ emoji, ký hiệu ở đầu, khoảng trắng thừa; so sánh không phân biệt hoa thường. */
    static String normalize(String s) {
        if (s == null) return "";
        String t = Normalizer.normalize(s, Normalizer.Form.NFC);
        t = t.replaceAll("[^\\p{L}\\p{N}&]+", " ").trim().replaceAll("\\s+", " ");
        return t.toLowerCase(Locale.ROOT);
    }

    static String front(WordExploreClientDTO w) {
        String ipa = w.getIpaUs() != null && !w.getIpaUs().isBlank() ? w.getIpaUs() : w.getIpaUk();
        if (ipa == null || ipa.isBlank()) return w.getWord();
        ipa = ipa.trim();
        if (!ipa.startsWith("/")) ipa = "/" + ipa;
        if (!ipa.endsWith("/")) ipa = ipa + "/";
        return w.getWord() + "  " + ipa;
    }

    static String back(WordExploreClientDTO w) {
        String meaning = "";
        if (w.getMeanings() != null) {
            meaning = w.getMeanings().stream()
                    .map(WordExploreClientDTO.WordMeaningClientDTO::getMeaningVi)
                    .filter(m -> m != null && !m.isBlank())
                    .findFirst().orElse("");
        }
        String example = null;
        if (w.getExamples() != null) {
            example = w.getExamples().stream()
                    .map(WordExploreClientDTO.WordExampleClientDTO::getSentenceEn)
                    .filter(e -> e != null && !e.isBlank())
                    .findFirst().orElse(null);
        }
        return example != null ? meaning + "\nVí dụ: " + example : meaning;
    }

    private void evictDeckLists() {
        try {
            Cache c = cacheManager.getCache("system_decks");
            if (c != null) c.clear();
        } catch (Exception e) {
            log.warn("Không xóa được cache system_decks: {}", e.getMessage());
        }
    }
}
