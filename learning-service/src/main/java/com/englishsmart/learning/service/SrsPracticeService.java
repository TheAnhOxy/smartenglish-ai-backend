package com.englishsmart.learning.service;

import com.englishsmart.learning.dto.request.SrsReviewRequestDTO;
import com.englishsmart.learning.dto.response.FlashcardStudyResponseDTO;
import com.englishsmart.learning.dto.response.SrsReviewResponseDTO;

public interface SrsPracticeService {

    FlashcardStudyResponseDTO getDueCardsForStudy(Long userId, Long deckId);

    SrsReviewResponseDTO submitSrsReview(Long userId, SrsReviewRequestDTO request);

    /**
     * Hàng đợi ôn tập hôm nay: thẻ đến hạn (dueDate <= hôm nay) của đúng người học, sau đó tối đa newLimit thẻ mới
     * (chưa ôn lần nào). deckId null = thẻ đến hạn của mọi bộ thẻ, không kèm thẻ mới.
     */
    com.englishsmart.learning.dto.response.StudyQueueResponseDTO getStudyQueue(Long userId, Long deckId, int newLimit);
}
