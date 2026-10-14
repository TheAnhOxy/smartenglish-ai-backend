package com.englishsmart.social.repository;

import com.englishsmart.social.entity.ChatMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface ChatMessageRepository extends MongoRepository<ChatMessage, String> {
    List<ChatMessage> findByConversationIdOrderByCreatedAtAsc(String conversationId);

    List<ChatMessage> findTop50ByConversationIdOrderByCreatedAtDesc(String conversationId);

    Page<ChatMessage> findByConversationId(String conversationId, Pageable pageable);

    List<ChatMessage> findByConversationIdAndCreatedAtBeforeOrderByCreatedAtDesc(
            String conversationId, Instant before, Pageable pageable);

    void deleteByConversationId(String conversationId);
}
