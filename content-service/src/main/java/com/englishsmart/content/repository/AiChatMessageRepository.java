package com.englishsmart.content.repository;

import com.englishsmart.content.entity.AiChatMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AiChatMessageRepository extends JpaRepository<AiChatMessage, Long> {
    Page<AiChatMessage> findByConversation_IdOrderByCreatedAtDescIdDesc(Long conversationId, Pageable pageable);
    List<AiChatMessage> findTop10ByConversation_IdOrderByCreatedAtDescIdDesc(Long conversationId);
}
