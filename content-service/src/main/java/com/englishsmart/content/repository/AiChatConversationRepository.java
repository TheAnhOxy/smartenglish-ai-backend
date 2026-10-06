package com.englishsmart.content.repository;

import com.englishsmart.content.entity.AiChatConversation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AiChatConversationRepository extends JpaRepository<AiChatConversation, Long> {
    Page<AiChatConversation> findByUserIdAndArchivedFalseOrderByLastMessageAtDesc(Long userId, Pageable pageable);
    Optional<AiChatConversation> findByIdAndUserId(Long id, Long userId);
}
