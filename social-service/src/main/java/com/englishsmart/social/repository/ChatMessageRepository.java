package com.englishsmart.social.repository;

import com.englishsmart.social.entity.ChatMessage;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends MongoRepository<ChatMessage, String> {
    List<ChatMessage> findByConversationIdOrderByCreatedAtAsc(String conversationId);

    List<ChatMessage> findTop50ByConversationIdOrderByCreatedAtDesc(String conversationId);

    void deleteByConversationId(String conversationId);
}
