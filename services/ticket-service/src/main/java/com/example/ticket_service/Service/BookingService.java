// package com.example.ticket_service.Service;

// import lombok.RequiredArgsConstructor;
// import org.springframework.stereotype.Service;

// import com.example.ticket_service.DTO.RequestOrderDTO;
// import com.example.ticket_service.kafka.BookingProducer;

// import java.util.UUID;

// @Service
// @RequiredArgsConstructor
// public class BookingService {

// private final BookingProducer bookingProducer;

// public void createBookingRequest(RequestOrderDTO dto) {
// dto.setRequestId(UUID.randomUUID().toString());
// dto.setCorrelationId(dto.getRequestId());

// bookingProducer.sendBooking(dto);
// }
// }