package com.ecommerce.notificationservice.event;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Data @AllArgsConstructor @NoArgsConstructor @Builder
public class OrderPlacedEvent {
    private Long orderId;
    private Long userId;
    private String userEmail;
    private BigDecimal totalAmount;
    private Integer itemCount;
    private String shippingAddress;
    private LocalDateTime orderTime;
}
