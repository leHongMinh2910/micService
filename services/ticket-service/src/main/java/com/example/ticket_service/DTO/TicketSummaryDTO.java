package com.example.ticket_service.DTO;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TicketSummaryDTO {
    private int id;
    private String standsDetail;
    private double price;
    private int quantity;
    private int matchId;
    private String matchName;
}