package com.englishsmart.content.service;

import com.englishsmart.content.dto.request.ReadingPassageFilterDTO;
import com.englishsmart.content.dto.request.ReadingPassageRequestDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.dto.response.ReadingPassageResponseDTO;

import java.util.List;

public interface ReadingPassageService {

    PageResponseDTO<ReadingPassageResponseDTO> getPassages(ReadingPassageFilterDTO filter);

    ReadingPassageResponseDTO getPassageById(Long id);

    ReadingPassageResponseDTO createPassage(ReadingPassageRequestDTO request);

    ReadingPassageResponseDTO updatePassage(Long id, ReadingPassageRequestDTO request);

    ReadingPassageResponseDTO togglePublish(Long id);

    void deletePassage(Long id);

    ReadingPassageResponseDTO restorePassage(Long id);

    void permanentDeletePassage(Long id);

    ReadingPassageResponseDTO duplicatePassage(Long id, String authorName, String authorEmail);

    List<String> getTopics();

    long getTrashCount();
}
