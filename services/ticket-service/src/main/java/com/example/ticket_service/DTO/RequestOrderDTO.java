package com.example.ticket_service.DTO;

import lombok.Data;

@Data
public class RequestOrderDTO {
    private int ticketId;
    private int matchId;
    private int quantity;
    private long userId;
}