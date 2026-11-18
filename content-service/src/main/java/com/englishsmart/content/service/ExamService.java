package com.englishsmart.content.service;

import com.englishsmart.content.dto.request.ExamFilterDTO;
import com.englishsmart.content.dto.request.ExamRequestDTO;
import com.englishsmart.content.dto.request.PublicExamFilterDTO;
import com.englishsmart.content.dto.response.ExamResponseDTO;
import com.englishsmart.content.dto.response.ExamValidationResponseDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.dto.response.PublicExamDetailResponseDTO;
import com.englishsmart.content.dto.response.PublicExamSummaryResponseDTO;

import java.util.List;

public interface ExamService {

    PageResponseDTO<ExamResponseDTO> getExams(ExamFilterDTO filter);

    ExamResponseDTO getExamById(Long id);

    List<String> getCategories();

    long getTrashCount();

    PageResponseDTO<PublicExamSummaryResponseDTO> getPublicExams(PublicExamFilterDTO filter);

    PublicExamDetailResponseDTO getPublicExamById(Long id);

    PublicExamDetailResponseDTO getPublicPlacementExam();

    ExamResponseDTO getInternalPlacementExam();

    ExamResponseDTO getInternalExamById(Long id);

    List<String> getPublicCategories();

    /** Chuẩn hoá + kiểm tra đề, không lưu. excludeId: bỏ qua chính đề đang sửa khi dò trùng. */
    ExamValidationResponseDTO validateExam(ExamRequestDTO request, Long excludeId);

    ExamResponseDTO createExam(ExamRequestDTO request);

    ExamResponseDTO updateExam(Long id, ExamRequestDTO request);

    ExamResponseDTO togglePublish(Long id);

    ExamResponseDTO duplicateExam(Long id, String authorName, String authorEmail);

    void deleteExam(Long id);

    void restoreExam(Long id);

    void permanentDeleteExam(Long id);
}

