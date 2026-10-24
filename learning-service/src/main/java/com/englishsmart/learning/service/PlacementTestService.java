package com.englishsmart.learning.service;

import com.englishsmart.learning.dto.request.PlacementSubmitRequestDTO;
import com.englishsmart.learning.dto.response.PlacementSessionResponseDTO;
import com.englishsmart.learning.dto.response.PlacementTestResultDTO;

public interface PlacementTestService {

    PlacementSessionResponseDTO startPlacementSession(Long userId);

    PlacementSessionResponseDTO getActivePlacementSession(Long userId);

    PlacementTestResultDTO submitPlacementTest(Long userId, PlacementSubmitRequestDTO request);

    PlacementTestResultDTO getPlacementResult(Long userId, Long attemptId);
}
