package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.response.WordDetailResponseDTO;
import com.englishsmart.content.dto.response.WordMeaningDTO;
import com.englishsmart.content.service.GeminiAiService;
import com.englishsmart.content.service.PublicVocabularyService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class TranslationServiceTest {

    private final PublicVocabularyService vocabulary = mock(PublicVocabularyService.class);
    private final GeminiAiService gemini = mock(GeminiAiService.class);
    private final TranslationService service = new TranslationService(vocabulary, gemini);

    @Test
    void singleWordUsesDictionaryMeanings() {
        WordDetailResponseDTO detail = new WordDetailResponseDTO();
        detail.setWord("negotiate");
        detail.setIpaUs("/nɪˈɡoʊʃieɪt/");
        WordMeaningDTO m = new WordMeaningDTO();
        m.setMeaningVi("đàm phán");
        detail.setMeanings(List.of(m));
        when(vocabulary.lookupWord("negotiate")).thenReturn(detail);

        Map<String, Object> result = service.translate("  negotiate ");

        assertEquals("đàm phán", result.get("translation"));
        assertEquals("dictionary", result.get("source"));
        verifyNoInteractions(gemini);
    }

    @Test
    void phraseUsesTranslator() {
        when(gemini.translatePhrase("look after the kids")).thenReturn(Map.of("translation", "trông bọn trẻ"));

        Map<String, Object> result = service.translate("look   after the kids");

        assertEquals("trông bọn trẻ", result.get("translation"));
        assertEquals("ai", result.get("source"));
        verify(vocabulary, never()).lookupWord(anyString());
    }

    @Test
    void rejectsEmptyAndTooLongText() {
        assertThrows(ResponseStatusException.class, () -> service.translate("   "));
        assertThrows(ResponseStatusException.class, () -> service.translate("a".repeat(TranslationService.MAX_LENGTH + 1)));
    }

    @Test
    void failsWhenNoTranslationAvailable() {
        when(gemini.translatePhrase(anyString())).thenReturn(null);
        assertThrows(ResponseStatusException.class, () -> service.translate("some phrase"));
    }
}
