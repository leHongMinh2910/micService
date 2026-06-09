package com.example.ticket_service.kafka;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.example.ticket_service.Config.KafkaConfig;
import com.example.ticket_service.DTO.RequestOrderDTO;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void sendBooking(RequestOrderDTO dto) {
        String key = dto.getMatchId() + "-" + dto.getTicketId();
        System.out.println("Producer dang gui booking request: " + dto);
        kafkaTemplate.send(KafkaConfig.BOOKING_TOPIC, key, dto)
                .whenComplete((metadata, ex) -> {
                    if (ex != null) {
                        log.error("Failed to send booking requestId: {}");
                    } else {
                        log.info("Booking request sent successfully - requestId: {}");
                    }
                });
    }
}
