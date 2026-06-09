package com.example.orderService.service;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.example.orderService.config.KafkaConfig;
import com.example.orderService.dto.OrderCreatedMessage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationEventProducer {

    private final KafkaTemplate<String, Object> notificationKafkaTemplate;

    public void publishOrderUpdate(OrderCreatedMessage payload) {
        String key = String.valueOf(payload.getUserId());
        notificationKafkaTemplate.send(KafkaConfig.ORDER_NOTIFICATION_TOPIC, key, payload)
                .whenComplete((result, exception) -> {
                    if (exception != null) {
                        log.error("Failed to publish order notification for orderId={}", payload.getOrderId(), exception);
                    } else {
                        log.info("Published order notification for orderId={} eventType={}",
                                payload.getOrderId(),
                                payload.getEventType());
                    }
                });
    }
}
