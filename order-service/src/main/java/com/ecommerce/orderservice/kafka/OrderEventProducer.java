package com.ecommerce.orderservice.kafka;

import com.ecommerce.orderservice.event.OrderPlacedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderEventProducer {

    private final KafkaTemplate<String, OrderPlacedEvent> kafkaTemplate;
    public static final String ORDER_TOPIC = "order-placed";

    public void publishOrderPlacedEvent(OrderPlacedEvent event) {
        log.info("Publishing order event: orderId={}, user={}", event.getOrderId(), event.getUserEmail());
        kafkaTemplate.send(ORDER_TOPIC, String.valueOf(event.getOrderId()), event);
        log.info("Event published successfully to topic: {}", ORDER_TOPIC);
    }
}
