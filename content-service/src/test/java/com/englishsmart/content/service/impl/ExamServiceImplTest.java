package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.request.PublicExamFilterDTO;
import com.englishsmart.content.dto.response.PublicExamDetailResponseDTO;
import com.englishsmart.content.dto.response.PublicExamSummaryResponseDTO;
import com.englishsmart.content.entity.Exam;
import com.englishsmart.content.exception.ResourceNotFoundException;
import com.englishsmart.content.repository.ExamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExamServiceImplTest {

    @Mock
    private ExamRepository repository;

    @Mock
    private ModelMapper modelMapper;

    private ExamServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ExamServiceImpl(repository, modelMapper);
    }

    @Test
    void publicListAlwaysQueriesOnlyPublishedAndNonDeletedExams() {
        Exam entity = Exam.builder().id(10L).title("TOEIC Mini").build();
        PublicExamSummaryResponseDTO summary = PublicExamSummaryResponseDTO.builder()
                .id(10L)
                .title("TOEIC Mini")
                .build();

        when(repository.findWithFilters(eq(null), eq("TOEIC_MINI"), eq("B2"), eq("published"), eq(false), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(entity)));
        when(modelMapper.map(entity, PublicExamSummaryResponseDTO.class)).thenReturn(summary);

        var result = service.getPublicExams(PublicExamFilterDTO.builder()
                .category("TOEIC_MINI")
                .cefrLevel("B2")
                .build());

        assertThat(result.getItems()).containsExactly(summary);
        verify(repository).findWithFilters(eq(null), eq("TOEIC_MINI"), eq("B2"), eq("published"), eq(false), any(Pageable.class));
    }

    @Test
    void publicDetailReturnsMetadataAndSectionCountsWithoutQuestionPayload() {
        Exam entity = Exam.builder()
                .id(12L)
                .title("TOEIC Mini")
                .totalQuestions(2)
                .sections(List.of(Map.of(
                        "id", 1,
                        "sectionName", "LISTENING",
                        "partNumber", 1,
                        "title", "Part 1: Photographs"
                )))
                .questions(List.of(
                        Map.of("part", 1, "correctAnswer", "A", "explanation", "secret"),
                        Map.of("part", 1, "correctAnswer", "B", "explanation", "secret")
                ))
                .build();
        PublicExamSummaryResponseDTO summary = PublicExamSummaryResponseDTO.builder()
                .id(12L)
                .title("TOEIC Mini")
                .totalQuestions(2)
                .build();

        when(repository.findByIdAndStatusIgnoreCaseAndDeletedAtIsNull(12L, "published"))
                .thenReturn(Optional.of(entity));
        when(modelMapper.map(entity, PublicExamSummaryResponseDTO.class)).thenReturn(summary);

        PublicExamDetailResponseDTO result = service.getPublicExamById(12L);

        assertThat(result.getId()).isEqualTo(12L);
        assertThat(result.getSections()).hasSize(1);
        assertThat(result.getSections().get(0).getQuestionCount()).isEqualTo(2);
        assertThat(result.getQuestions()).hasSize(2);
        assertThat(result.getQuestions().get(0)).doesNotContainKey("correctAnswer");
        assertThat(result.getQuestions().get(0)).doesNotContainKey("explanation");
        assertThat(result.getQuestions().get(1)).doesNotContainKey("correctAnswer");
        assertThat(result.getQuestions().get(1)).doesNotContainKey("explanation");
    }

    @Test
    void publicPlacementExamStripsCorrectAnswerAndExplanation() {
        Exam entity = Exam.builder()
                .id(2L)
                .title("Official Placement Test")
                .category("PLACEMENT")
                .totalQuestions(1)
                .questions(List.of(
                        Map.of("id", 1, "questionText", "What is AI?", "correctAnswer", "A", "explanation", "AI is...", "explanationVi", "AI là...")
                ))
                .build();
        PublicExamSummaryResponseDTO summary = PublicExamSummaryResponseDTO.builder()
                .id(2L)
                .title("Official Placement Test")
                .category("PLACEMENT")
                .totalQuestions(1)
                .build();

        when(repository.findFirstByCategoryIgnoreCaseAndStatusIgnoreCaseAndDeletedAtIsNullOrderByIdDesc("PLACEMENT", "published"))
                .thenReturn(Optional.of(entity));
        when(modelMapper.map(entity, PublicExamSummaryResponseDTO.class)).thenReturn(summary);

        PublicExamDetailResponseDTO result = service.getPublicPlacementExam();

        assertThat(result.getId()).isEqualTo(2L);
        assertThat(result.getCategory()).isEqualTo("PLACEMENT");
        assertThat(result.getQuestions()).hasSize(1);
        assertThat(result.getQuestions().get(0)).containsEntry("questionText", "What is AI?");
        assertThat(result.getQuestions().get(0)).doesNotContainKey("correctAnswer");
        assertThat(result.getQuestions().get(0)).doesNotContainKey("explanation");
        assertThat(result.getQuestions().get(0)).doesNotContainKey("explanationVi");
    }

    @Test
    void internalPlacementExamRetainsCorrectAnswerAndExplanation() {
        Exam entity = Exam.builder()
                .id(2L)
                .title("Official Placement Test")
                .category("PLACEMENT")
                .totalQuestions(1)
                .questions(List.of(
                        Map.of("id", 1, "questionText", "What is AI?", "correctAnswer", "A", "explanation", "AI is...")
                ))
                .build();
        com.englishsmart.content.dto.response.ExamResponseDTO internalDto = new com.englishsmart.content.dto.response.ExamResponseDTO();
        internalDto.setId(2L);
        internalDto.setQuestions(entity.getQuestions());

        when(repository.findFirstByCategoryIgnoreCaseAndStatusIgnoreCaseAndDeletedAtIsNullOrderByIdDesc("PLACEMENT", "published"))
                .thenReturn(Optional.of(entity));
        when(modelMapper.map(entity, com.englishsmart.content.dto.response.ExamResponseDTO.class)).thenReturn(internalDto);

        var result = service.getInternalPlacementExam();

        assertThat(result.getId()).isEqualTo(2L);
        assertThat(result.getQuestions()).hasSize(1);
        assertThat(result.getQuestions().get(0)).containsEntry("correctAnswer", "A");
    }

    @Test
    void publicDetailRejectsExamThatIsNotPublishedOrWasDeleted() {
        when(repository.findByIdAndStatusIgnoreCaseAndDeletedAtIsNull(99L, "published"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getPublicExamById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
