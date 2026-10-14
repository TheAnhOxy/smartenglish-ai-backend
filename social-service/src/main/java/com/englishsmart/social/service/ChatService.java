package com.englishsmart.social.service;

import com.englishsmart.social.dto.request.CreateConversationRequest;
import com.englishsmart.social.dto.request.SendMessageRequest;
import com.englishsmart.social.entity.ChatConversation;
import com.englishsmart.social.entity.ChatMessage;

import java.util.List;

public interface ChatService {
    List<ChatConversation> getUserConversations(Long userId);
    long getUnreadCount(Long userId);
    void markConversationAsRead(String conversationId, Long userId);
    void broadcastTyping(String conversationId, Long userId, String userName, Boolean isTyping);
    ChatConversation getConversationById(String conversationId);
    ChatConversation getConversationById(String conversationId, Long userId);
    ChatConversation getOrCreateDirectConversation(
            Long myId, String myName, String myAvatar,
            Long friendId, String friendName, String friendAvatar
    );
    ChatConversation createGroupConversation(CreateConversationRequest req);
    List<ChatMessage> getMessages(String conversationId);
    List<ChatMessage> getMessages(String conversationId, int page, int size, java.time.Instant before);
    ChatMessage sendMessage(String conversationId, SendMessageRequest req);
    ChatMessage upsertReaction(String conversationId, String messageId, Long userId, String reactionType);
    ChatMessage recallMessage(String conversationId, String messageId, Long userId);
    ChatMessage togglePinMessage(String conversationId, String messageId);
    void ensureUserInDefaultGroup(Long userId);
}
