package com.ecommerce.orderservice;

import com.ecommerce.orderservice.client.ProductClient;
import com.ecommerce.orderservice.dto.OrderItemRequest;
import com.ecommerce.orderservice.dto.OrderRequest;
import com.ecommerce.orderservice.entity.Order;
import com.ecommerce.orderservice.entity.OrderItem;
import com.ecommerce.orderservice.event.OrderPlacedEvent;
import com.ecommerce.orderservice.exception.OrderNotFoundException;
import com.ecommerce.orderservice.kafka.OrderEventProducer;
import com.ecommerce.orderservice.repository.OrderRepository;
import com.ecommerce.orderservice.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService Unit Tests")
class OrderServiceTest {

    @Mock private OrderRepository orderRepository;
    @Mock private ProductClient productClient;
    @Mock private OrderEventProducer eventProducer;
    @InjectMocks private OrderService orderService;

    private Order sampleOrder;
    private OrderRequest orderRequest;
    private ProductClient.ProductResponse productResponse;

    @BeforeEach
    void setUp() {
        productResponse = new ProductClient.ProductResponse();
        productResponse.setId(1L);
        productResponse.setName("iPhone 15");
        productResponse.setPrice(new BigDecimal("79999.00"));
        productResponse.setStockQuantity(50);

        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setProductId(1L);
        itemRequest.setQuantity(2);

        orderRequest = new OrderRequest();
        orderRequest.setUserId(1L);
        orderRequest.setUserEmail("rahul@example.com");
        orderRequest.setShippingAddress("123 Main St, Mumbai");
        orderRequest.setItems(List.of(itemRequest));

        OrderItem orderItem = OrderItem.builder()
                .id(1L)
                .productId(1L)
                .productName("iPhone 15")
                .quantity(2)
                .unitPrice(new BigDecimal("79999.00"))
                .subtotal(new BigDecimal("159998.00"))
                .build();

        sampleOrder = Order.builder()
                .id(1L)
                .userId(1L)
                .userEmail("rahul@example.com")
                .shippingAddress("123 Main St, Mumbai")
                .status(Order.OrderStatus.CONFIRMED)
                .totalAmount(new BigDecimal("159998.00"))
                .items(List.of(orderItem))
                .createdAt(LocalDateTime.now())
                .build();
    }

    // ───── placeOrder() ─────

    @Test
    @DisplayName("Should place order successfully and publish Kafka event")
    void placeOrder_Success_PublishesEvent() {
        when(productClient.getProduct(1L)).thenReturn(productResponse);
        when(orderRepository.save(any(Order.class))).thenReturn(sampleOrder);
        doNothing().when(productClient).reduceStock(anyLong(), anyInt());
        doNothing().when(eventProducer).publishOrderPlacedEvent(any(OrderPlacedEvent.class));

        Order result = orderService.placeOrder(orderRequest);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getStatus()).isEqualTo(Order.OrderStatus.CONFIRMED);
        verify(productClient).reduceStock(1L, 2);
        verify(eventProducer).publishOrderPlacedEvent(any(OrderPlacedEvent.class));
    }

    @Test
    @DisplayName("Should throw exception when product has insufficient stock")
    void placeOrder_InsufficientStock_ThrowsException() {
        productResponse.setStockQuantity(1);
        when(productClient.getProduct(1L)).thenReturn(productResponse);

        assertThatThrownBy(() -> orderService.placeOrder(orderRequest))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Insufficient stock");

        verify(orderRepository, never()).save(any());
        verify(eventProducer, never()).publishOrderPlacedEvent(any());
    }

    @Test
    @DisplayName("Should calculate correct total amount")
    void placeOrder_CalculatesCorrectTotal() {
        when(productClient.getProduct(1L)).thenReturn(productResponse);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(1L);
            o.setCreatedAt(LocalDateTime.now());
            return o;
        });
        doNothing().when(productClient).reduceStock(anyLong(), anyInt());
        doNothing().when(eventProducer).publishOrderPlacedEvent(any());

        Order result = orderService.placeOrder(orderRequest);

        // 79999 * 2 = 159998
        assertThat(result.getTotalAmount()).isEqualByComparingTo("159998.00");
    }

    @Test
    @DisplayName("Should set order status to CONFIRMED on placement")
    void placeOrder_SetsConfirmedStatus() {
        when(productClient.getProduct(1L)).thenReturn(productResponse);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(1L);
            o.setCreatedAt(LocalDateTime.now());
            return o;
        });
        doNothing().when(productClient).reduceStock(anyLong(), anyInt());
        doNothing().when(eventProducer).publishOrderPlacedEvent(any());

        Order result = orderService.placeOrder(orderRequest);

        assertThat(result.getStatus()).isEqualTo(Order.OrderStatus.CONFIRMED);
    }

    // ───── getById() ─────

    @Test
    @DisplayName("Should return order when id exists")
    void getById_Found() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(sampleOrder));

        Order result = orderService.getById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getUserEmail()).isEqualTo("rahul@example.com");
    }

    @Test
    @DisplayName("Should throw OrderNotFoundException when id missing")
    void getById_NotFound_ThrowsException() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.getById(99L))
                .isInstanceOf(OrderNotFoundException.class)
                .hasMessageContaining("99");
    }

    // ───── getOrdersByUser() ─────

    @Test
    @DisplayName("Should return all orders for a given user")
    void getOrdersByUser_ReturnsList() {
        when(orderRepository.findByUserId(1L)).thenReturn(List.of(sampleOrder));

        List<Order> result = orderService.getOrdersByUser(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getUserId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Should return empty list when user has no orders")
    void getOrdersByUser_Empty() {
        when(orderRepository.findByUserId(99L)).thenReturn(Collections.emptyList());

        List<Order> result = orderService.getOrdersByUser(99L);

        assertThat(result).isEmpty();
    }

    // ───── updateStatus() ─────

    @Test
    @DisplayName("Should update order status correctly")
    void updateStatus_Success() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(sampleOrder));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.updateStatus(1L, Order.OrderStatus.SHIPPED);

        assertThat(result.getStatus()).isEqualTo(Order.OrderStatus.SHIPPED);
    }

    // ───── cancelOrder() ─────

    @Test
    @DisplayName("Should cancel order by setting status to CANCELLED")
    void cancelOrder_Success() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(sampleOrder));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.cancelOrder(1L);

        assertThat(result.getStatus()).isEqualTo(Order.OrderStatus.CANCELLED);
    }
}
