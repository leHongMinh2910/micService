package com.example.paymentservice.dto;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Getter
@Setter
public class SepayWebhookDTO {

    private Double transferAmount; // số tiền
    private String content; // nội dung CK
    private String transferType; // in / out
    private String accountNumber;
    private String referenceCode;

    // getter setter
}