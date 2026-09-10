package com.englishsmart.social.dto.request;

import lombok.Data;

@Data
public class FriendRequestDto {
    private Long requesterId;
    private String requesterName;
    private String requesterAvatar;
    private Long addresseeId;
    private String addresseeName;
    private String addresseeAvatar;
}
