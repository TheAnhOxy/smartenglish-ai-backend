package com.englishsmart.social.repository;

import com.englishsmart.social.entity.CommunityPost;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommunityPostRepository extends MongoRepository<CommunityPost, String> {
    List<CommunityPost> findByIsHiddenFalseOrderByCreatedAtDesc();
    List<CommunityPost> findByIsHiddenFalseOrderByCreatedAtDesc(Pageable pageable);

    List<CommunityPost> findByTagsContainingAndIsHiddenFalseOrderByCreatedAtDesc(String tag);
    List<CommunityPost> findByTagsContainingAndIsHiddenFalseOrderByCreatedAtDesc(String tag, Pageable pageable);

    List<CommunityPost> findByAuthorIdOrderByCreatedAtDesc(Long authorId);

    @Query("{ 'isHidden': false, '$or': [ { 'content': { '$regex': ?0, '$options': 'i' } }, { 'authorName': { '$regex': ?0, '$options': 'i' } } ] }")
    List<CommunityPost> searchPosts(String keyword);

    @Query("{ 'isHidden': false, '$or': [ { 'content': { '$regex': ?0, '$options': 'i' } }, { 'authorName': { '$regex': ?0, '$options': 'i' } } ] }")
    List<CommunityPost> searchPosts(String keyword, Pageable pageable);
}
