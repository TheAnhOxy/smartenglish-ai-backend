package com.englishsmart.social.service.impl;

import com.englishsmart.social.dto.request.CreateConversationRequest;
import com.englishsmart.social.dto.request.SendMessageRequest;
import com.englishsmart.social.entity.ChatConversation;
import com.englishsmart.social.entity.ChatMessage;
import com.englishsmart.social.enums.ConversationType;
import com.englishsmart.social.enums.MessageType;
import com.englishsmart.social.repository.ChatConversationRepository;
import com.englishsmart.social.repository.ChatMessageRepository;
import com.englishsmart.social.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

@Service
@Slf4j
public class ChatServiceImpl implements ChatService {
    private final ChatConversationRepository conversationRepository;
    private final ChatMessageRepository messageRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final MongoTemplate mongoTemplate;
    private final org.modelmapper.ModelMapper modelMapper;
    private final com.englishsmart.social.client.NotificationProducerClient notificationProducerClient;

    public ChatServiceImpl(
            ChatConversationRepository conversationRepository,
            ChatMessageRepository messageRepository,
            @org.springframework.context.annotation.Lazy SimpMessagingTemplate messagingTemplate,
            MongoTemplate mongoTemplate,
            org.modelmapper.ModelMapper modelMapper,
            com.englishsmart.social.client.NotificationProducerClient notificationProducerClient
    ) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.messagingTemplate = messagingTemplate;
        this.mongoTemplate = mongoTemplate;
        this.modelMapper = modelMapper;
        this.notificationProducerClient = notificationProducerClient;
    }

    @Override
    public void ensureUserInDefaultGroup(Long userId) {
        if (userId == null || userId <= 0) return;
        try {
            String defaultGroupId = "6aa25b62dedd11425c017e6a";
            Optional<ChatConversation> opt = conversationRepository.findById(defaultGroupId);
            if (opt.isPresent()) {
                ChatConversation group = opt.get();
                List<Long> memberIds = group.getMemberIds();
                if (memberIds == null) {
                    memberIds = new ArrayList<>();
                }
                if (!memberIds.contains(userId)) {
                    List<Long> updated = new ArrayList<>(memberIds);
                    updated.add(userId);
                    group.setMemberIds(updated);

                    List<ChatConversation.ConversationMember> members = group.getMembers();
                    if (members == null) members = new ArrayList<>();
                    boolean exists = members.stream().anyMatch(m -> m != null && userId.equals(m.getUserId()));
                    if (!exists) {
                        members.add(ChatConversation.ConversationMember.builder()
                                .userId(userId)
                                .name("Thành viên " + userId)
                                .role("MEMBER")
                                .joinedAt(Instant.now())
                                .build());
                        group.setMembers(members);
                    }
                    conversationRepository.save(group);
                    log.info("[Chat] Đã tự động thêm userId {} vào nhóm học tập cộng đồng {}", userId, defaultGroupId);
                }
            }
        } catch (Exception e) {
            log.warn("Không thể đảm bảo userId {} trong nhóm cộng đồng: {}", userId, e.getMessage());
        }
    }

    @Override
    public List<ChatConversation> getUserConversations(Long userId) {
        ensureUserInDefaultGroup(userId);
        List<ChatConversation> list = conversationRepository.findByMemberIdsContainingOrderByUpdatedAtDesc(userId);
        for (ChatConversation c : list) {
            Query q = new Query(
                    Criteria.where("conversationId").is(c.getId())
                            .and("senderId").ne(userId)
                            .and("seenByUserIds").ne(userId)
                            .and("isRecalled").is(false)
            );
            long unread = mongoTemplate.count(q, ChatMessage.class);
            c.setUnreadCount(unread);
        }
        return list;
    }

    @Override
    public long getUnreadCount(Long userId) {
        ensureUserInDefaultGroup(userId);
        List<ChatConversation> list = conversationRepository.findByMemberIdsContainingOrderByUpdatedAtDesc(userId);
        if (list.isEmpty()) return 0L;
        List<String> convIds = list.stream().map(ChatConversation::getId).toList();
        Query q = new Query(
                Criteria.where("conversationId").in(convIds)
                        .and("senderId").ne(userId)
                        .and("seenByUserIds").ne(userId)
                        .and("isRecalled").is(false)
        );
        return mongoTemplate.count(q, ChatMessage.class);
    }

    @Override
    public void markConversationAsRead(String conversationId, Long userId) {
        Query q = new Query(
                Criteria.where("conversationId").is(conversationId)
                        .and("seenByUserIds").ne(userId)
        );
        Update u = new Update().addToSet("seenByUserIds", userId);
        mongoTemplate.updateMulti(q, u, ChatMessage.class);

        try {
            Map<String, Object> event = new HashMap<>();
            event.put("type", "READ_RECEIPT");
            event.put("conversationId", conversationId);
            event.put("userId", userId);
            messagingTemplate.convertAndSend("/topic/conversation/" + conversationId, event);
        } catch (Exception e) {
            log.warn("Không thể broadcast read receipt: {}", e.getMessage());
        }
    }

    @Override
    public void broadcastTyping(String conversationId, Long userId, String userName, Boolean isTyping) {
        try {
            Map<String, Object> event = new HashMap<>();
            event.put("conversationId", conversationId);
            event.put("userId", userId);
            event.put("userName", userName);
            event.put("isTyping", isTyping);
            messagingTemplate.convertAndSend("/topic/conversation/" + conversationId + "/typing", event);
        } catch (Exception e) {
            log.warn("Không thể broadcast typing: {}", e.getMessage());
        }
    }

    @Override
    public ChatConversation getConversationById(String conversationId) {
        return conversationRepository.findById(conversationId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy cuộc trò chuyện: " + conversationId));
    }

    @Override
    public ChatConversation getConversationById(String conversationId, Long userId) {
        ChatConversation c = getConversationById(conversationId);
        if (userId != null && userId > 0) {
            Query q = new Query(
                    Criteria.where("conversationId").is(c.getId())
                            .and("senderId").ne(userId)
                            .and("seenByUserIds").ne(userId)
                            .and("isRecalled").is(false)
            );
            long unread = mongoTemplate.count(q, ChatMessage.class);
            c.setUnreadCount(unread);
        }
        return c;
    }

    @Override
    @Caching(evict = {
            @CacheEvict(value = "chat_conversations", allEntries = true)
    })
    public ChatConversation getOrCreateDirectConversation(
            Long myId, String myName, String myAvatar,
            Long friendId, String friendName, String friendAvatar
    ) {
        Optional<ChatConversation> existing = conversationRepository.findDirectConversation(myId, friendId);
        if (existing.isPresent()) {
            return existing.get();
        }

        List<ChatConversation.ConversationMember> members = new ArrayList<>();
        members.add(ChatConversation.ConversationMember.builder()
                .userId(myId)
                .name(myName)
                .avatar(myAvatar)
                .role("MEMBER")
                .joinedAt(Instant.now())
                .build());
        members.add(ChatConversation.ConversationMember.builder()
                .userId(friendId)
                .name(friendName)
                .avatar(friendAvatar)
                .role("MEMBER")
                .joinedAt(Instant.now())
                .build());

        ChatConversation conv = ChatConversation.builder()
                .type(ConversationType.DIRECT)
                .name(friendName)
                .avatar(friendAvatar)
                .createdBy(myId)
                .memberIds(Arrays.asList(myId, friendId))
                .members(members)
                .lastMessage("Bắt đầu cuộc trò chuyện")
                .lastMessageSenderId(myId)
                .lastMessageSenderName(myName)
                .lastMessageAt(Instant.now())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        return conversationRepository.save(conv);
    }

    @Override
    @Caching(evict = {
            @CacheEvict(value = "chat_conversations", allEntries = true)
    })
    public ChatConversation createGroupConversation(CreateConversationRequest req) {
        List<Long> memberIds = new ArrayList<>();
        if (req.getMembers() != null) {
            for (ChatConversation.ConversationMember m : req.getMembers()) {
                if (m.getUserId() != null && !memberIds.contains(m.getUserId())) {
                    memberIds.add(m.getUserId());
                }
            }
        }
        if (req.getCreatedBy() != null && !memberIds.contains(req.getCreatedBy())) {
            memberIds.add(req.getCreatedBy());
        }

        ChatConversation conv = ChatConversation.builder()
                .type(ConversationType.GROUP)
                .name(req.getName() != null && !req.getName().isBlank() ? req.getName() : "Nhóm mới")
                .avatar(req.getAvatar() != null && !req.getAvatar().isBlank() ? req.getAvatar() : null)
                .createdBy(req.getCreatedBy())
                .memberIds(memberIds)
                .members(req.getMembers() != null ? req.getMembers() : new ArrayList<>())
                .lastMessage("Đã tạo nhóm trò chuyện")
                .lastMessageSenderId(req.getCreatedBy())
                .lastMessageAt(Instant.now())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        return conversationRepository.save(conv);
    }

    @Override
    public List<ChatMessage> getMessages(String conversationId) {
        return getMessages(conversationId, 0, 50, null);
    }

    @Override
    public List<ChatMessage> getMessages(String conversationId, int page, int size, Instant before) {
        if (size <= 0) {
            return messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
        }
        List<ChatMessage> messages;
        if (before != null) {
            messages = new ArrayList<>(messageRepository.findByConversationIdAndCreatedAtBeforeOrderByCreatedAtDesc(
                    conversationId, before, org.springframework.data.domain.PageRequest.of(0, size)));
        } else {
            org.springframework.data.domain.Page<ChatMessage> pageResult = messageRepository.findByConversationId(
                    conversationId, org.springframework.data.domain.PageRequest.of(
                            Math.max(0, page), size, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt")));
            messages = new ArrayList<>(pageResult.getContent());
        }
        // Đảo ngược lại theo thứ tự thời gian tăng dần (cũ ở trên, mới ở dưới) để UI hiển thị từ trên xuống dưới
        Collections.reverse(messages);
        return messages;
    }

    @Override
    @Caching(evict = {
            @CacheEvict(value = "chat_conversations", allEntries = true)
    })
    public ChatMessage sendMessage(String conversationId, SendMessageRequest req) {
        ChatConversation conversation = getConversationById(conversationId);

        MessageType messageType = req.getType() != null ? req.getType() : MessageType.TEXT;

        String preview = req.getContent();
        if (messageType == MessageType.IMAGE) preview = "[Hình ảnh]";
        else if (messageType == MessageType.FILE) preview = "[Tệp đính kèm] " + (req.getAttachmentName() != null ? req.getAttachmentName() : "");
        else if (messageType == MessageType.SHARE_POST) preview = "[Chia sẻ bài viết]";

        ChatMessage message = modelMapper.map(req, ChatMessage.class);
        message.setConversationId(conversationId);
        message.setType(messageType);
        message.setIsRecalled(false);
        message.setIsPinned(false);
        message.setReactions(new ArrayList<>());
        message.setSeenByUserIds(new HashSet<>(Collections.singletonList(req.getSenderId())));
        message.setCreatedAt(Instant.now());

        ChatMessage savedMessage = messageRepository.save(message);

        // Update conversation summary
        conversation.setLastMessage(preview);
        conversation.setLastMessageSenderId(req.getSenderId());
        conversation.setLastMessageSenderName(req.getSenderName());
        conversation.setLastMessageAt(Instant.now());
        conversation.setUpdatedAt(Instant.now());
        conversationRepository.save(conversation);

        // Broadcast to WebSocket subscribers of this conversation
        broadcastMessageUpdate(conversationId, savedMessage);

        // Broadcast user notification to other members so their list updates in real-time
        try {
            if (conversation.getMemberIds() != null) {
                for (Object rawMemberId : conversation.getMemberIds()) {
                    if (rawMemberId == null) continue;
                    long memberIdLong = Long.parseLong(rawMemberId.toString());
                    if (req.getSenderId() == null || memberIdLong != req.getSenderId().longValue()) {
                        Map<String, Object> userEvent = new HashMap<>();
                        userEvent.put("type", "NEW_MESSAGE");
                        userEvent.put("conversationId", conversationId);
                        userEvent.put("conversationName", conversation.getName());
                        userEvent.put("senderName", req.getSenderName());
                        userEvent.put("message", savedMessage);
                        log.info("Dispatching NEW_MESSAGE to /topic/user/{} for convId {}", memberIdLong, conversationId);
                        messagingTemplate.convertAndSend("/topic/user/" + memberIdLong, userEvent);

                        // Phát sự kiện Tin nhắn mới sang notification-service (In-app + Mobile Push)
                        if (notificationProducerClient != null) {
                            notificationProducerClient.sendChatMessage(memberIdLong, req.getSenderName(), preview, conversationId);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Không thể broadcast NEW_MESSAGE tới user: {}", e.getMessage(), e);
        }

        return savedMessage;
    }

    @Override
    public ChatMessage upsertReaction(String conversationId, String messageId, Long userId, String reactionType) {
        ChatMessage message = messageRepository.findById(messageId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy tin nhắn: " + messageId));

        if (message.getReactions() == null) {
            message.setReactions(new ArrayList<>());
        }

        // Check if user already reacted with this type -> toggle/remove; if different type -> update
        Optional<ChatMessage.MessageReaction> existing = message.getReactions().stream()
                .filter(r -> r.getUserId().equals(userId))
                .findFirst();

        if (existing.isPresent()) {
            ChatMessage.MessageReaction r = existing.get();
            if (r.getReactionType().equalsIgnoreCase(reactionType)) {
                // Remove reaction (toggle off)
                message.getReactions().remove(r);
            } else {
                // Update to new reaction
                r.setReactionType(reactionType.toUpperCase());
            }
        } else {
            message.getReactions().add(ChatMessage.MessageReaction.builder()
                    .userId(userId)
                    .reactionType(reactionType.toUpperCase())
                    .build());
        }

        ChatMessage saved = messageRepository.save(message);
        broadcastMessageUpdate(conversationId, saved);
        return saved;
    }

    @Override
    public ChatMessage recallMessage(String conversationId, String messageId, Long userId) {
        ChatMessage message = messageRepository.findById(messageId)
                .orElseThrow(() -> new com.englishsmart.social.exception.ResourceNotFoundException("Không tìm thấy tin nhắn: " + messageId));

        if (!message.getSenderId().equals(userId)) {
            throw new com.englishsmart.social.exception.ForBiddenException("Chỉ người gửi mới có quyền thu hồi tin nhắn này");
        }

        message.setIsRecalled(true);
        message.setContent("Tin nhắn đã được thu hồi");
        message.setAttachmentUrl(null);
        message.setSharedPost(null);

        ChatMessage saved = messageRepository.save(message);

        // Update conversation preview if it was the last message
        ChatConversation conversation = getConversationById(conversationId);
        conversation.setLastMessage("Tin nhắn đã được thu hồi");
        conversation.setUpdatedAt(Instant.now());
        conversationRepository.save(conversation);

        broadcastMessageUpdate(conversationId, saved);
        return saved;
    }

    @Override
    public ChatMessage togglePinMessage(String conversationId, String messageId) {
        ChatMessage message = messageRepository.findById(messageId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy tin nhắn: " + messageId));

        boolean nextPinned = !Boolean.TRUE.equals(message.getIsPinned());
        message.setIsPinned(nextPinned);

        ChatMessage saved = messageRepository.save(message);
        broadcastMessageUpdate(conversationId, saved);
        return saved;
    }

    private void broadcastMessageUpdate(String conversationId, ChatMessage message) {
        try {
            messagingTemplate.convertAndSend("/topic/conversation/" + conversationId, message);
        } catch (Exception e) {
            log.warn("Không thể gửi WebSocket event cho conversation {}: {}", conversationId, e.getMessage());
        }
    }
}
