package com.example.notificationService.config;

import java.util.HashMap;
import java.util.Map;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import com.example.notificationService.dto.OrderNotificationMessage;
import com.example.notificationService.dto.SoldOutNotificationMessage;

@Configuration
public class KafkaConfig {

    public static final String ORDER_NOTIFICATION_TOPIC = "order-notification-topic";
    public static final String SOLD_OUT_TOPIC = "notification-topic";

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${kafka.consumer.order-notification.group-id}")
    private String orderNotificationGroupId;

    @Value("${kafka.consumer.sold-out.group-id}")
    private String soldOutGroupId;

    @Bean
    public NewTopic orderNotificationTopic() {
        return TopicBuilder.name(ORDER_NOTIFICATION_TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic soldOutTopic() {
        return TopicBuilder.name(SOLD_OUT_TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public ConsumerFactory<String, OrderNotificationMessage> orderNotificationConsumerFactory() {
        Map<String, Object> props = baseConsumerProps(orderNotificationGroupId);
        props.put(JsonDeserializer.TRUSTED_PACKAGES, "com.example.notificationService.dto");
        props.put(JsonDeserializer.VALUE_DEFAULT_TYPE, OrderNotificationMessage.class.getName());
        props.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        return new DefaultKafkaConsumerFactory<>(props);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, OrderNotificationMessage> orderNotificationKafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, OrderNotificationMessage> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(orderNotificationConsumerFactory());
        factory.setConcurrency(3);
        return factory;
    }

    @Bean
    public ConsumerFactory<String, SoldOutNotificationMessage> soldOutConsumerFactory() {
        Map<String, Object> props = baseConsumerProps(soldOutGroupId);
        props.put(JsonDeserializer.TRUSTED_PACKAGES, "com.example.notificationService.dto");
        props.put(JsonDeserializer.VALUE_DEFAULT_TYPE, SoldOutNotificationMessage.class.getName());
        props.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        return new DefaultKafkaConsumerFactory<>(props);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, SoldOutNotificationMessage> soldOutKafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, SoldOutNotificationMessage> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(soldOutConsumerFactory());
        factory.setConcurrency(3);
        return factory;
    }

    private Map<String, Object> baseConsumerProps(String groupId) {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        props.put(ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS, JsonDeserializer.class.getName());
        return props;
    }
}
