package com.flipkart.common.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryReleaseEvent {
    private String eventId;
    private String orderId;
    private String reason;
    private LocalDateTime releasedAt;
}
