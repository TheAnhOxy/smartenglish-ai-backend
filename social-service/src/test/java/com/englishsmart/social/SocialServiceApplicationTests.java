package com.englishsmart.social;

import com.englishsmart.social.repository.ChatConversationRepository;
import com.englishsmart.social.repository.ChatMessageRepository;
import com.englishsmart.social.repository.CommunityPostRepository;
import com.englishsmart.social.repository.FriendshipRepository;
import com.englishsmart.social.repository.PostCommentRepository;
import com.englishsmart.social.repository.ViolationReportRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.mongodb.core.MongoTemplate;

@SpringBootTest(properties = {
        "MONGODB_URI=mongodb://localhost:27017/test",
        "JWT_SECRET=testjwtsecretkeywith32charactersminimumlength!",
        "INTERNAL_SECRET=testinternalsecret12345678901234567890",
        "spring.autoconfigure.exclude=" +
                "org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration," +
                "org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration," +
                "org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration," +
                "org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration," +
                "org.springframework.boot.autoconfigure.data.redis.RedisReactiveAutoConfiguration," +
                "org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration"
})
class SocialServiceApplicationTests {

    @MockBean
    private MongoTemplate mongoTemplate;

    @MockBean
    private ChatConversationRepository chatConversationRepository;

    @MockBean
    private ChatMessageRepository chatMessageRepository;

    @MockBean
    private FriendshipRepository friendshipRepository;

    @MockBean
    private PostCommentRepository postCommentRepository;

    @MockBean
    private CommunityPostRepository postRepository;

    @MockBean
    private ViolationReportRepository violationReportRepository;

    @MockBean
    private org.springframework.data.redis.connection.RedisConnectionFactory redisConnectionFactory;

    @Test
    void contextLoads() {
    }

}
