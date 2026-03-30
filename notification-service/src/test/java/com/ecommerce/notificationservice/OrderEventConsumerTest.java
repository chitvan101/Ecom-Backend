package com.ecommerce.notificationservice;

import com.ecommerce.notificationservice.event.OrderPlacedEvent;
import com.ecommerce.notificationservice.kafka.OrderEventConsumer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderEventConsumer Unit Tests")
class OrderEventConsumerTest {

    @Mock private JavaMailSender mailSender;
    @InjectMocks private OrderEventConsumer consumer;

    private OrderPlacedEvent sampleEvent;

    @BeforeEach
    void setUp() {
        sampleEvent = OrderPlacedEvent.builder()
                .orderId(1L)
                .userId(1L)
                .userEmail("rahul@example.com")
                .totalAmount(new BigDecimal("159998.00"))
                .itemCount(2)
                .shippingAddress("123 Main St, Mumbai")
                .orderTime(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("Should send email when order event is received")
    void handleOrderPlaced_SendsEmail() {
        doNothing().when(mailSender).send(any(SimpleMailMessage.class));

        consumer.handleOrderPlaced(sampleEvent);

        verify(mailSender, times(1)).send(any(SimpleMailMessage.class));
    }

    @Test
    @DisplayName("Should send email to correct recipient")
    void handleOrderPlaced_CorrectRecipient() {
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        doNothing().when(mailSender).send(captor.capture());

        consumer.handleOrderPlaced(sampleEvent);

        SimpleMailMessage sent = captor.getValue();
        assertThat(sent.getTo()).isNotNull().contains("rahul@example.com");
    }

    @Test
    @DisplayName("Should include order ID in email subject")
    void handleOrderPlaced_SubjectContainsOrderId() {
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        doNothing().when(mailSender).send(captor.capture());

        consumer.handleOrderPlaced(sampleEvent);

        SimpleMailMessage sent = captor.getValue();
        assertThat(sent.getSubject()).isNotNull().contains("1");
    }

    @Test
    @DisplayName("Should include total amount in email body")
    void handleOrderPlaced_BodyContainsTotal() {
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        doNothing().when(mailSender).send(captor.capture());

        consumer.handleOrderPlaced(sampleEvent);

        SimpleMailMessage sent = captor.getValue();
        assertThat(sent.getText()).isNotNull().contains("159998");
    }

    @Test
    @DisplayName("Should not throw when mail sender fails — logs error instead")
    void handleOrderPlaced_MailFailure_DoesNotPropagate() {
        doThrow(new RuntimeException("SMTP connection failed"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        assertThatCode(() -> consumer.handleOrderPlaced(sampleEvent))
                .doesNotThrowAnyException();
    }
}
