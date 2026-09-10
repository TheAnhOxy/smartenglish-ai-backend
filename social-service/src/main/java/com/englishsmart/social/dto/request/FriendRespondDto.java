package com.englishsmart.social.dto.request;

import lombok.Data;

@Data
public class FriendRespondDto {
    private String friendshipId;
    private Long currentUserId;
    private boolean accept;
}
