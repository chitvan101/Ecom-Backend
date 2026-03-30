package com.ecommerce.notificationservice.kafka;

import com.ecommerce.notificationservice.event.OrderPlacedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderEventConsumer {

    private final JavaMailSender mailSender;

    @KafkaListener(topics = "order-placed", groupId = "notification-group")
    public void handleOrderPlaced(OrderPlacedEvent event) {
        log.info("Received order event: orderId={}, email={}", event.getOrderId(), event.getUserEmail());
        try {
            sendConfirmationEmail(event);
            log.info("Confirmation email sent for orderId: {}", event.getOrderId());
        } catch (Exception e) {
            log.error("Failed to send email for orderId {}: {}", event.getOrderId(), e.getMessage());
        }
    }

    private void sendConfirmationEmail(OrderPlacedEvent event) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(event.getUserEmail());
        message.setSubject("Order Confirmed - Order #" + event.getOrderId());
        message.setText(buildEmailBody(event));
        mailSender.send(message);
    }

    private String buildEmailBody(OrderPlacedEvent event) {
        return """
                Dear Customer,

                Your order has been placed successfully!

                Order Details:
                ─────────────────────────────
                Order ID     : #%d
                Items        : %d item(s)
                Total Amount : ₹%.2f
                Delivery To  : %s

                Your order is being processed and will be shipped soon.

                Thank you for shopping with us!

                Best regards,
                ECommerce Team
                """.formatted(
                event.getOrderId(),
                event.getItemCount(),
                event.getTotalAmount(),
                event.getShippingAddress()
        );
    }
}
