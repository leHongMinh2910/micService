package com.example.ticket_service.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import com.example.ticket_service.Config.KafkaConfig;
import com.example.ticket_service.DTO.OrderFailedMessage;
import com.example.ticket_service.DTO.RequestOrderDTO;
import com.example.ticket_service.Service.TicketService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class TicketConsumer {

    private final TicketService ticketService;

    @KafkaListener(topics = KafkaConfig.BOOKING_TOPIC, groupId = "ticket-booking-group", containerFactory = "kafkaListenerContainerFactory")
    public void consume(RequestOrderDTO dto) {
        log.info("Received booking request for ticketId={}, quantity={}", dto.getTicketId(), dto.getQuantity());
        ticketService.processBooking(dto);
    }

    @KafkaListener(topics = KafkaConfig.ORDER_FAIL_TOPIC, groupId = "${kafka.consumer.order-fail.group-id}", containerFactory = "orderFailKafkaListenerContainerFactory")
    public void consumeOrderFailed(OrderFailedMessage message) {
        log.info("Received order-fail event for orderId={}, ticketId={}", message.getOrderId(), message.getTicketId());
        ticketService.restoreInventory(message);
    }
}
