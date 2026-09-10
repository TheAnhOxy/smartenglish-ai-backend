package com.englishsmart.social.service;

import com.englishsmart.social.dto.request.FriendRequestDto;
import com.englishsmart.social.dto.request.FriendRespondDto;
import com.englishsmart.social.entity.Friendship;

import java.util.List;

public interface FriendshipService {
    List<Friendship> getFriends(Long userId);
    List<Friendship> getPendingRequests(Long userId);
    List<Friendship> getSentRequests(Long userId);
    Friendship sendFriendRequest(FriendRequestDto req);
    Friendship respondFriendRequest(FriendRespondDto req);
    void removeFriend(Long currentUserId, Long friendId);
}
