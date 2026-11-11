package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.response.WordDetailResponseDTO;
import com.englishsmart.content.dto.response.WordMeaningDTO;
import com.englishsmart.content.service.GeminiAiService;
import com.englishsmart.content.service.PublicVocabularyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Dịch nhanh từ/cụm từ người dùng bôi đen sang tiếng Việt.
 * Một từ đơn: tra từ điển nội bộ (có phiên âm); cụm từ hoặc từ không có trong từ điển: dịch bằng Gemini.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TranslationService {

    public static final int MAX_LENGTH = 300;
    private static final Pattern SINGLE_WORD = Pattern.compile("^[A-Za-z][A-Za-z'\\-]{0,40}$");

    private final PublicVocabularyService publicVocabularyService;
    private final GeminiAiService geminiAiService;

    public static String normalize(String text) {
        return text == null ? "" : text.trim().replaceAll("\\s+", " ");
    }

    @Cacheable(value = "translations", key = "T(com.englishsmart.content.service.impl.TranslationService).normalize(#text).toLowerCase()")
    public Map<String, Object> translate(String text) {
        String clean = normalize(text);
        if (clean.isEmpty() || clean.length() > MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Đoạn cần dịch phải từ 1 đến " + MAX_LENGTH + " ký tự");
        }

        if (SINGLE_WORD.matcher(clean).matches()) {
            Map<String, Object> fromDictionary = lookupDictionary(clean);
            if (fromDictionary != null) {
                return fromDictionary;
            }
        }

        Map<String, Object> ai = geminiAiService.translatePhrase(clean);
        Object translation = ai != null ? ai.get("translation") : null;
        if (translation == null || translation.toString().isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Chưa dịch được lúc này, vui lòng thử lại");
        }
        Map<String, Object> result = new HashMap<>();
        result.put("text", clean);
        result.put("translation", translation.toString().trim());
        Object note = ai.get("note");
        result.put("note", note != null && !note.toString().isBlank() ? note.toString().trim() : null);
        result.put("source", "ai");
        return result;
    }

    private Map<String, Object> lookupDictionary(String word) {
        try {
            WordDetailResponseDTO detail = publicVocabularyService.lookupWord(word);
            if (detail == null || detail.getMeanings() == null || detail.getMeanings().isEmpty()) {
                return null;
            }
            List<String> meanings = detail.getMeanings().stream()
                    .map(WordMeaningDTO::getMeaningVi)
                    .filter(Objects::nonNull)
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .distinct()
                    .limit(3)
                    .collect(Collectors.toList());
            if (meanings.isEmpty()) {
                return null;
            }
            Map<String, Object> result = new HashMap<>();
            result.put("text", detail.getWord() != null ? detail.getWord() : word);
            result.put("translation", String.join("; ", meanings));
            result.put("ipa", detail.getIpaUs());
            result.put("partOfSpeech", detail.getPartOfSpeech());
            result.put("source", "dictionary");
            return result;
        } catch (Exception e) {
            log.debug("Không tra được '{}' trong từ điển: {}", word, e.getMessage());
            return null;
        }
    }
}
