package com.englishsmart.social.entity;

import com.englishsmart.social.enums.FriendshipStatus;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "friendships")
@CompoundIndexes({
    @CompoundIndex(name = "unique_friendship", def = "{'requesterId': 1, 'addresseeId': 1}", unique = true)
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Friendship {
    @Id
    private String id;

    @Indexed
    private Long requesterId;
    private String requesterName;
    private String requesterAvatar;

    @Indexed
    private Long addresseeId;
    private String addresseeName;
    private String addresseeAvatar;

    @Builder.Default
    private FriendshipStatus status = FriendshipStatus.PENDING;

    @Builder.Default
    private Instant createdAt = Instant.now();

    private Instant respondedAt;
}
