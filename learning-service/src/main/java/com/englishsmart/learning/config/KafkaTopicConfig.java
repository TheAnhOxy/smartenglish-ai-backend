package com.englishsmart.learning.config;

import com.englishsmart.learning.constant.LearningKafkaTopics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic lessonCompletedTopic() {
        return TopicBuilder.name(LearningKafkaTopics.LESSON_COMPLETED_V1)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic srsReviewCompletedTopic() {
        return TopicBuilder.name(LearningKafkaTopics.SRS_REVIEW_COMPLETED_V1)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic lessonCompletedDltTopic() {
        return TopicBuilder.name(LearningKafkaTopics.LESSON_COMPLETED_V1_DLT)
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic srsReviewCompletedDltTopic() {
        return TopicBuilder.name(LearningKafkaTopics.SRS_REVIEW_COMPLETED_V1_DLT)
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic srsDueReminderTopic() {
        return TopicBuilder.name(LearningKafkaTopics.SRS_DUE_REMINDER_V1)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic srsDueReminderDltTopic() {
        return TopicBuilder.name(LearningKafkaTopics.SRS_DUE_REMINDER_V1_DLT)
                .partitions(1)
                .replicas(1)
                .build();
    }
}
