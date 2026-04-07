package com.flipkart.inventory.service.impl;

import com.flipkart.common.constant.KafkaTopics;
import com.flipkart.common.dto.PagedResponse;
import com.flipkart.common.event.*;
import com.flipkart.common.exception.BusinessException;
import com.flipkart.common.exception.ResourceNotFoundException;
import com.flipkart.inventory.dto.request.CreateInventoryRequest;
import com.flipkart.inventory.dto.response.InventoryResponse;
import com.flipkart.inventory.entity.Inventory;
import com.flipkart.inventory.entity.OrderReservation;
import com.flipkart.inventory.repository.InventoryRepository;
import com.flipkart.inventory.repository.OrderReservationRepository;
import com.flipkart.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final InventoryRepository inventoryRepository;
    private final OrderReservationRepository orderReservationRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    // SAGA Step 1: Listen to OrderCreated, reserve stock and persist reservation records
    @KafkaListener(topics = KafkaTopics.ORDER_CREATED, groupId = "inventory-service-group")
    @Transactional
    public void handleOrderCreated(OrderCreatedEvent event) {
        log.info("Inventory: Received OrderCreated for order: {}", event.getOrderId());

        boolean allReserved = true;
        String failReason = null;
        List<OrderItemEvent> itemsProcessed = new java.util.ArrayList<>();

        for (OrderItemEvent item : event.getItems()) {
            int updated = inventoryRepository.reserveStock(item.getProductId(), item.getQuantity());
            if (updated == 0) {
                allReserved = false;
                failReason = "Insufficient stock for product: " + item.getProductName();
                log.warn("Failed to reserve stock for product: {} qty: {}", item.getProductId(), item.getQuantity());
                // Rollback previously reserved items
                for (OrderItemEvent prev : itemsProcessed) {
                    inventoryRepository.releaseReservation(prev.getProductId(), prev.getQuantity());
                }
                break;
            }
            itemsProcessed.add(item);
        }

        if (allReserved) {
            // Persist reservation records so we can release them on cancellation/payment failure
            for (OrderItemEvent item : event.getItems()) {
                OrderReservation reservation = OrderReservation.builder()
                        .orderId(event.getOrderId())
                        .productId(item.getProductId())
                        .quantity(item.getQuantity())
                        .build();
                orderReservationRepository.save(reservation);
            }
        }

        InventoryReservedEvent reservedEvent = InventoryReservedEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .orderId(event.getOrderId())
                .status(allReserved ? "RESERVED" : "FAILED")
                .reason(failReason)
                .reservedAt(LocalDateTime.now())
                .build();

        kafkaTemplate.send(KafkaTopics.INVENTORY_RESERVED, event.getOrderId(), reservedEvent);
        log.info("Inventory reservation {} for order: {}", reservedEvent.getStatus(), event.getOrderId());
    }

    // SAGA Compensation: Release reserved inventory when order is cancelled or payment fails
    @KafkaListener(topics = KafkaTopics.INVENTORY_RELEASE, groupId = "inventory-service-group")
    @Transactional
    public void handleInventoryRelease(InventoryReleaseEvent event) {
        log.info("Inventory: Releasing reservation for order: {} reason: {}", event.getOrderId(), event.getReason());

        List<OrderReservation> reservations = orderReservationRepository.findByOrderIdAndReleasedFalse(event.getOrderId());
        if (reservations.isEmpty()) {
            log.warn("No active reservations found for order: {}", event.getOrderId());
            return;
        }

        for (OrderReservation reservation : reservations) {
            inventoryRepository.releaseReservation(reservation.getProductId(), reservation.getQuantity());
            log.debug("Released {} units of product {} for order {}",
                    reservation.getQuantity(), reservation.getProductId(), event.getOrderId());
        }

        orderReservationRepository.markAllReleasedForOrder(event.getOrderId());
        log.info("Released {} product reservations for order: {}", reservations.size(), event.getOrderId());
    }

    // SAGA Step 3: Confirm sale when payment succeeds
    @KafkaListener(topics = KafkaTopics.PAYMENT_PROCESSED, groupId = "inventory-service-group")
    @Transactional
    public void handlePaymentProcessed(PaymentProcessedEvent event) {
        if ("SUCCESS".equals(event.getStatus())) {
            log.info("Inventory: Confirming sale for order: {}", event.getOrderId());

            List<OrderReservation> reservations =
                    orderReservationRepository.findByOrderIdAndReleasedFalse(event.getOrderId());

            for (OrderReservation reservation : reservations) {
                inventoryRepository.confirmSale(reservation.getProductId(), reservation.getQuantity());
                log.debug("Confirmed sale of {} units of product {} for order {}",
                        reservation.getQuantity(), reservation.getProductId(), event.getOrderId());
            }

            orderReservationRepository.markAllReleasedForOrder(event.getOrderId());
            log.info("Inventory sale confirmed for {} items in order: {}", reservations.size(), event.getOrderId());
        }
    }

    // ─── CRUD APIs ────────────────────────────────────────────────────────

    @Override
    @Transactional
    public InventoryResponse createInventory(String sellerId, CreateInventoryRequest request) {
        if (inventoryRepository.findByProductId(request.getProductId()).isPresent()) {
            throw new BusinessException("INVENTORY_EXISTS", "Inventory already exists for product: " + request.getProductId());
        }
        Inventory inventory = Inventory.builder()
                .productId(request.getProductId())
                .sellerId(sellerId)
                .productName(request.getProductName())
                .sku(request.getSku())
                .totalQuantity(request.getQuantity())
                .reorderLevel(request.getReorderLevel() != null ? request.getReorderLevel() : 10)
                .warehouseLocation(request.getWarehouseLocation())
                .build();
        return mapToResponse(inventoryRepository.save(inventory));
    }

    @Override
    @Transactional
    public InventoryResponse updateStock(String productId, int quantity, String operation) {
        Inventory inv = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory", "productId", productId));
        switch (operation.toUpperCase()) {
            case "ADD" -> inv.setTotalQuantity(inv.getTotalQuantity() + quantity);
            case "SET" -> {
                if (quantity < inv.getReservedQuantity()) {
                    throw new BusinessException("STOCK_BELOW_RESERVED", "Cannot set stock below reserved quantity");
                }
                inv.setTotalQuantity(quantity);
            }
            default -> throw new BusinessException("INVALID_OPERATION", "Operation must be ADD or SET");
        }
        return mapToResponse(inventoryRepository.save(inv));
    }

    @Override
    public InventoryResponse getInventoryByProductId(String productId) {
        return mapToResponse(inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory", "productId", productId)));
    }

    @Override
    public PagedResponse<InventoryResponse> getSellerInventory(String sellerId, Pageable pageable) {
        return toPagedResponse(inventoryRepository.findBySellerId(sellerId, pageable));
    }

    @Override
    public List<InventoryResponse> getLowStockItems(String sellerId) {
        return inventoryRepository.findLowStockItems().stream()
                .filter(i -> i.getSellerId().equals(sellerId))
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private InventoryResponse mapToResponse(Inventory i) {
        return InventoryResponse.builder()
                .id(i.getId())
                .productId(i.getProductId())
                .sellerId(i.getSellerId())
                .productName(i.getProductName())
                .sku(i.getSku())
                .totalQuantity(i.getTotalQuantity())
                .reservedQuantity(i.getReservedQuantity())
                .availableQuantity(i.getAvailableQuantity())
                .soldQuantity(i.getSoldQuantity())
                .reorderLevel(i.getReorderLevel())
                .warehouseLocation(i.getWarehouseLocation())
                .lowStock(i.getAvailableQuantity() <= i.getReorderLevel())
                .updatedAt(i.getUpdatedAt())
                .build();
    }

    private PagedResponse<InventoryResponse> toPagedResponse(Page<Inventory> page) {
        return PagedResponse.<InventoryResponse>builder()
                .content(page.getContent().stream().map(this::mapToResponse).collect(Collectors.toList()))
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .first(page.isFirst())
                .build();
    }
}
