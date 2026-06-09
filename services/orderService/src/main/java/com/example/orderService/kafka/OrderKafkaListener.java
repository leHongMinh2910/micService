package com.example.orderService.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.example.orderService.config.KafkaConfig;
import com.example.orderService.dto.OrderPaidMessage;
import com.example.orderService.service.OrderService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderKafkaListener {

    private final OrderService orderService;

    @KafkaListener(topics = KafkaConfig.ORDER_PAID_TOPIC, groupId = "${kafka.consumer.order-paid.group-id}", containerFactory = "orderPaidKafkaListenerContainerFactory")
    public void handleOrderPaid(OrderPaidMessage message) {
        log.info("Received order-paid event: orderId={}, ref={}", message.getOrderId(), message.getReferenceCode());
        orderService.markOrderAsCompleted(message.getOrderId());
    }
}