package com.flipkart.common.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class NotificationEvent {
    private String eventId;
    private String userId;
    private String email;
    private String phoneNumber;
    private String type;       // EMAIL, SMS, PUSH
    private String template;   // ORDER_CONFIRMED, PAYMENT_SUCCESS, etc.
    private Object payload;    // Template variables
    private LocalDateTime createdAt;
}
