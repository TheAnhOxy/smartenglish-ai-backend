package com.englishsmart.learning.service;

import com.englishsmart.learning.dto.request.SrsReviewRequestDTO;
import com.englishsmart.learning.dto.response.FlashcardStudyResponseDTO;
import com.englishsmart.learning.dto.response.SrsReviewResponseDTO;

public interface SrsPracticeService {

    FlashcardStudyResponseDTO getDueCardsForStudy(Long userId, Long deckId);

    SrsReviewResponseDTO submitSrsReview(Long userId, SrsReviewRequestDTO request);
}
