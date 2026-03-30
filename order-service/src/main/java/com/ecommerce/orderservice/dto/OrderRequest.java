package com.ecommerce.orderservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;
import java.util.List;

@Data
public class OrderRequest {
    @NotNull private Long userId;
    @NotBlank private String userEmail;
    @NotBlank private String shippingAddress;
    @NotEmpty @Valid private List<OrderItemRequest> items;
}