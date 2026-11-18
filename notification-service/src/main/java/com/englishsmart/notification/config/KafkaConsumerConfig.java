package com.englishsmart.notification.config;

import com.englishsmart.notification.event.LearningKafkaTopics;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.*;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.util.backoff.ExponentialBackOff;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Configuration
public class KafkaConsumerConfig {

    @Value("${spring.kafka.bootstrap-servers:localhost:9092}")
    private String bootstrapServers;

    @Value("${spring.kafka.consumer.group-id:smartenglish-notification-group}")
    private String defaultGroupId;

    @Value("${spring.kafka.listener.auto-startup:true}")
    private boolean autoStartup;

    @Bean
    public ProducerFactory<String, Object> notificationProducerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
        props.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, 2000);
        return new DefaultKafkaProducerFactory<>(props);
    }

    @Bean
    public KafkaTemplate<String, Object> notificationKafkaTemplate() {
        return new KafkaTemplate<>(notificationProducerFactory());
    }

    @Bean
    public ConsumerFactory<String, String> notificationConsumerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, defaultGroupId);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        return new DefaultKafkaConsumerFactory<>(props);
    }

    @Bean
    public CommonErrorHandler commonErrorHandler(KafkaTemplate<String, Object> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (record, ex) -> {
                    String dltTopic = record.topic() + ".DLT";
                    log.error("Routing failed message to DLT: originalTopic={}, targetDlt={}, partition={}, offset={}, cause={}",
                            record.topic(), dltTopic, record.partition(), record.offset(), ex.getMessage());
                    return new TopicPartition(dltTopic, 0);
                }
        );

        // Limited retries (3 attempts total) with exponential backoff: 1000ms, 2000ms
        ExponentialBackOff backOff = new ExponentialBackOff(1000L, 2.0);
        backOff.setMaxElapsedTime(10000L);

        return new DefaultErrorHandler(recoverer, backOff);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
            ConsumerFactory<String, String> notificationConsumerFactory,
            CommonErrorHandler commonErrorHandler) {
        ConcurrentKafkaListenerContainerFactory<String, String> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(notificationConsumerFactory);
        factory.setCommonErrorHandler(commonErrorHandler);
        factory.setAutoStartup(autoStartup);
        return factory;
    }

    // Pre-declare topics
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

    @Bean
    public NewTopic srsReviewCompletedDltTopic() {
        return TopicBuilder.name(LearningKafkaTopics.SRS_REVIEW_COMPLETED_V1_DLT)
                .partitions(1)
                .replicas(1)
                .build();
    }
}
