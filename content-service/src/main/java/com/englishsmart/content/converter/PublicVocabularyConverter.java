package com.englishsmart.content.converter;

import com.englishsmart.content.dto.response.*;
import com.englishsmart.content.entity.Phrase;
import com.englishsmart.content.entity.Topic;
import com.englishsmart.content.entity.Word;
import com.englishsmart.content.entity.WordExample;
import com.englishsmart.content.entity.WordMeaning;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class PublicVocabularyConverter {

    private final ModelMapper modelMapper;

    public WordDetailResponseDTO toWordDetailResponse(Word word) {
        WordDetailResponseDTO dto = modelMapper.map(word, WordDetailResponseDTO.class);
        if (word.getPartOfSpeech() != null) {
            dto.setPartOfSpeech(word.getPartOfSpeech().name());
        }
        if (word.getTopic() != null) {
            dto.setTopicId(word.getTopic().getId());
            dto.setTopicName(word.getTopic().getNameVi());
        }

        if (word.getMeanings() != null) {
            dto.setMeanings(word.getMeanings().stream()
                    .map(this::toMeaningDTO)
                    .collect(Collectors.toList()));
        } else {
            dto.setMeanings(Collections.emptyList());
        }

        if (word.getExamples() != null) {
            dto.setExamples(word.getExamples().stream()
                    .map(this::toExampleDTO)
                    .collect(Collectors.toList()));
        } else {
            dto.setExamples(Collections.emptyList());
        }

        if (word.getPhrases() != null) {
            dto.setPhrases(word.getPhrases().stream()
                    .map(this::toPhraseDTO)
                    .collect(Collectors.toList()));
        } else {
            dto.setPhrases(Collections.emptyList());
        }

        return dto;
    }

    public WordMeaningDTO toMeaningDTO(WordMeaning meaning) {
        return modelMapper.map(meaning, WordMeaningDTO.class);
    }

    public WordExampleDTO toExampleDTO(WordExample example) {
        return modelMapper.map(example, WordExampleDTO.class);
    }

    public PhraseDTO toPhraseDTO(Phrase phrase) {
        return modelMapper.map(phrase, PhraseDTO.class);
    }

    public TopicExploreResponseDTO toTopicResponse(Topic topic) {
        TopicExploreResponseDTO dto = modelMapper.map(topic, TopicExploreResponseDTO.class);
        dto.setIsPremium(topic.getIsPremium() != null ? topic.getIsPremium() : false);
        return dto;
    }
}
