package com.example.paymentservice.dto;

import lombok.Data;

@Data
public class OrderPaidEvent {

    private Long orderId;
    private Double amount;
    private String referenceCode;
    private String status; // PAID
}
