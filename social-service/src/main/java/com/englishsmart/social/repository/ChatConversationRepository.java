package com.englishsmart.social.repository;

import com.englishsmart.social.entity.ChatConversation;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChatConversationRepository extends MongoRepository<ChatConversation, String> {
    List<ChatConversation> findByMemberIdsContainingOrderByUpdatedAtDesc(Long userId);

    @Query("{ 'type': 'DIRECT', 'memberIds': { '$all': [?0, ?1] } }")
    Optional<ChatConversation> findDirectConversation(Long user1, Long user2);
}
