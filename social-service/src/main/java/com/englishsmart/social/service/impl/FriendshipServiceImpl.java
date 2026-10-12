package com.englishsmart.social.service.impl;

import com.englishsmart.social.dto.request.FriendRequestDto;
import com.englishsmart.social.dto.request.FriendRespondDto;
import com.englishsmart.social.entity.ChatConversation;
import com.englishsmart.social.entity.Friendship;
import com.englishsmart.social.enums.FriendshipStatus;
import com.englishsmart.social.repository.FriendshipRepository;
import com.englishsmart.social.service.ChatService;
import com.englishsmart.social.service.FriendshipService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class FriendshipServiceImpl implements FriendshipService {
    private final FriendshipRepository friendshipRepository;
    private final ChatService chatService;
    private final SimpMessagingTemplate messagingTemplate;
    private final ModelMapper modelMapper;
    private final com.englishsmart.social.client.NotificationProducerClient notificationProducerClient;

    @Override
    public List<Friendship> getFriends(Long userId) {
        return friendshipRepository.findAcceptedFriends(userId);
    }

    @Override
    public List<Friendship> getPendingRequests(Long userId) {
        return friendshipRepository.findByAddresseeIdAndStatus(userId, FriendshipStatus.PENDING);
    }

    @Override
    public List<Friendship> getSentRequests(Long userId) {
        return friendshipRepository.findByRequesterIdAndStatus(userId, FriendshipStatus.PENDING);
    }

    @Override
    public Friendship sendFriendRequest(FriendRequestDto req) {
        if (req.getRequesterId().equals(req.getAddresseeId())) {
            throw new RuntimeException("Không thể gửi lời mời kết bạn cho chính mình");
        }

        Optional<Friendship> existing = friendshipRepository.findBetweenUsers(req.getRequesterId(), req.getAddresseeId());
        if (existing.isPresent()) {
            Friendship f = existing.get();
            if (f.getStatus() == FriendshipStatus.ACCEPTED) {
                throw new RuntimeException("Hai bạn đã là bạn bè của nhau");
            }
            if (f.getStatus() == FriendshipStatus.PENDING) {
                throw new RuntimeException("Lời mời kết bạn đã được gửi trước đó");
            }
        }

        Friendship friendship = modelMapper.map(req, Friendship.class);
        friendship.setStatus(FriendshipStatus.PENDING);
        friendship.setCreatedAt(Instant.now());

        Friendship saved = friendshipRepository.save(friendship);

        // Notify recipient via WebSocket
        try {
            Map<String, Object> event = new HashMap<>();
            event.put("type", "FRIEND_REQUEST_RECEIVED");
            event.put("request", saved);
            messagingTemplate.convertAndSend("/topic/user/" + saved.getAddresseeId(), event);

            // Phát sự kiện Lời mời kết bạn sang notification-service (In-app + Mobile Push)
            notificationProducerClient.sendFriendRequest(saved.getAddresseeId(), saved.getRequesterName());
        } catch (Exception e) {
            log.warn("Không thể gửi notification FRIEND_REQUEST_RECEIVED: {}", e.getMessage());
        }

        return saved;
    }

    @Override
    public Friendship respondFriendRequest(FriendRespondDto req) {
        Friendship friendship = friendshipRepository.findById(req.getFriendshipId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy lời mời kết bạn"));

        if (!friendship.getAddresseeId().equals(req.getCurrentUserId())) {
            throw new RuntimeException("Bạn không có quyền phản hồi lời mời kết bạn này");
        }

        if (req.isAccept()) {
            friendship.setStatus(FriendshipStatus.ACCEPTED);
            friendship.setRespondedAt(Instant.now());
            Friendship saved = friendshipRepository.save(friendship);

            // Automatically create / get direct conversation so it immediately shows up for both users
            try {
                ChatConversation conv = chatService.getOrCreateDirectConversation(
                        saved.getRequesterId(), saved.getRequesterName(), saved.getRequesterAvatar(),
                        saved.getAddresseeId(), saved.getAddresseeName(), saved.getAddresseeAvatar()
                );

                // Notify requester (who sent the friend request originally)
                Map<String, Object> eventForRequester = new HashMap<>();
                eventForRequester.put("type", "FRIEND_ACCEPTED");
                eventForRequester.put("friendshipId", saved.getId());
                eventForRequester.put("friendId", saved.getAddresseeId());
                eventForRequester.put("friendName", saved.getAddresseeName());
                eventForRequester.put("friendAvatar", saved.getAddresseeAvatar());
                eventForRequester.put("conversation", conv);
                messagingTemplate.convertAndSend("/topic/user/" + saved.getRequesterId(), eventForRequester);

                // Notify addressee (who just accepted)
                Map<String, Object> eventForAddressee = new HashMap<>();
                eventForAddressee.put("type", "FRIEND_ACCEPTED");
                eventForAddressee.put("friendshipId", saved.getId());
                eventForAddressee.put("friendId", saved.getRequesterId());
                eventForAddressee.put("friendName", saved.getRequesterName());
                eventForAddressee.put("friendAvatar", saved.getRequesterAvatar());
                eventForAddressee.put("conversation", conv);
                messagingTemplate.convertAndSend("/topic/user/" + saved.getAddresseeId(), eventForAddressee);

                // Phát sự kiện Chấp nhận kết bạn sang notification-service (In-app + Mobile Push)
                notificationProducerClient.sendFriendAccepted(saved.getRequesterId(), saved.getAddresseeName());
            } catch (Exception e) {
                log.warn("Không thể tự động tạo conversation hoặc gửi WS notification: {}", e.getMessage());
            }

            return saved;
        } else {
            friendshipRepository.deleteById(req.getFriendshipId());
            return null;
        }
    }

    @Override
    public void removeFriend(Long currentUserId, Long friendId) {
        Optional<Friendship> existing = friendshipRepository.findBetweenUsers(currentUserId, friendId);
        existing.ifPresent(friendship -> friendshipRepository.deleteById(friendship.getId()));
    }
}
