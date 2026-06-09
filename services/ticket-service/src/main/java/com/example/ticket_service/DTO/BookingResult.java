package com.example.ticket_service.DTO;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor

public class BookingResult {
    private String status; // RESERVED hoặc SOLD_OUT
    private String paymentRef;
    private String payload; // userId, ticketId, quantity, totalAmount
}