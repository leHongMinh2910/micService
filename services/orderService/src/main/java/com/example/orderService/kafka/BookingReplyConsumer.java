package com.example.orderService.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import com.example.orderService.config.KafkaConfig;
import com.example.orderService.dto.BookingResultMessage;
import com.example.orderService.service.OrderService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingReplyConsumer {

    private final OrderService orderService;

    @KafkaListener(topics = KafkaConfig.REPLY_TOPIC, groupId = "order-booking-reply-group", containerFactory = "kafkaListenerContainerFactory")
    public void consume(BookingResultMessage bookingResult) {
        log.info("Received booking reply status={}, paymentRef={}", bookingResult.getStatus(), bookingResult.getPaymentRef());
        orderService.handleBookingReply(bookingResult);
    }
}