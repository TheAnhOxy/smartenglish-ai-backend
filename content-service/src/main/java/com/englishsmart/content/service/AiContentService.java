package com.englishsmart.content.service;

import com.englishsmart.content.dto.request.AiContentRequestDTO;
import com.englishsmart.content.dto.request.AiContentUpdateDTO;
import com.englishsmart.content.dto.response.AiContentResponseDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

public interface AiContentService {

    PageResponseDTO<AiContentResponseDTO> findAll(
            String type,
            String status,
            String search,
            String createdBy,
            boolean trash,
            Pageable pageable
    );

    AiContentResponseDTO getById(String id);

    AiContentResponseDTO create(AiContentRequestDTO dto, String currentUser);

    AiContentResponseDTO update(String id, AiContentUpdateDTO dto);

    AiContentResponseDTO approve(String id, String currentUser);

    AiContentResponseDTO reject(String id, String reason, String currentUser);

    AiContentResponseDTO revoke(String id, String currentUser);

    void softDelete(String id, String currentUser);

    AiContentResponseDTO restore(String id);

    void bulkApprove(List<String> ids, String currentUser);

    Map<String, Long> getStatistics();
}
