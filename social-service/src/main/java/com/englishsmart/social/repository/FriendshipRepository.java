package com.englishsmart.social.repository;

import com.englishsmart.social.entity.Friendship;
import com.englishsmart.social.enums.FriendshipStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FriendshipRepository extends MongoRepository<Friendship, String> {
    Optional<Friendship> findByRequesterIdAndAddresseeId(Long requesterId, Long addresseeId);

    List<Friendship> findByAddresseeIdAndStatus(Long addresseeId, FriendshipStatus status);

    List<Friendship> findByRequesterIdAndStatus(Long requesterId, FriendshipStatus status);

    @Query("{ '$or': [ { 'requesterId': ?0, 'status': 'ACCEPTED' }, { 'addresseeId': ?0, 'status': 'ACCEPTED' } ] }")
    List<Friendship> findAcceptedFriends(Long userId);

    @Query("{ '$or': [ { 'requesterId': ?0, 'addresseeId': ?1 }, { 'requesterId': ?1, 'addresseeId': ?0 } ] }")
    Optional<Friendship> findBetweenUsers(Long user1, Long user2);
}
