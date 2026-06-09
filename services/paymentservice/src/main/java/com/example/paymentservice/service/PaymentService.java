package com.example.paymentservice.service;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.example.paymentservice.dto.OrderPaidEvent;
import com.example.paymentservice.dto.SepayWebhookDTO;
import com.example.paymentservice.kafka.KafkaConfig;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PaymentService {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final Pattern ORDER_PATTERN = Pattern.compile("webbongda(\\d+)webbongda");

    public PaymentService(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void handleWebhook(SepayWebhookDTO dto) {

        // chỉ xử lý tiền vào
        if (!"in".equalsIgnoreCase(dto.getTransferType())) {
            return;
        }

        Long orderId = extractOrderId(dto.getContent());

        if (orderId == null) {
            System.out.println("❌ Không tìm thấy orderId");
            return;
        }

        System.out.println("✅ Thanh toán thành công orderId = " + orderId);

        // tạo event
        OrderPaidEvent event = new OrderPaidEvent();
        event.setOrderId(orderId);
        event.setAmount(dto.getTransferAmount());
        event.setReferenceCode(dto.getReferenceCode());
        event.setStatus("PAID");

        // 🔥 KEY = orderId (cực quan trọng)
        kafkaTemplate.send(KafkaConfig.ORDER_PAID_TOPIC, String.valueOf(orderId), event);
    }

    private Long extractOrderId(String content) {
        if (content == null)
            return null;

        Matcher matcher = ORDER_PATTERN.matcher(content);

        if (matcher.find()) {
            return Long.parseLong(matcher.group(1));
        }

        return null;
    }
}
