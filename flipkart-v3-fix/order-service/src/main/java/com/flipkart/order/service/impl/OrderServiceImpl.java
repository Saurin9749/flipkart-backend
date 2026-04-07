package com.flipkart.order.service.impl;

import com.flipkart.common.constant.KafkaTopics;
import com.flipkart.common.dto.PagedResponse;
import com.flipkart.common.enums.OrderStatus;
import com.flipkart.common.enums.PaymentStatus;
import com.flipkart.common.event.*;
import com.flipkart.common.exception.BusinessException;
import com.flipkart.common.exception.ResourceNotFoundException;
import com.flipkart.order.dto.request.CreateOrderRequest;
import com.flipkart.order.dto.response.OrderItemResponse;
import com.flipkart.order.dto.response.OrderResponse;
import com.flipkart.order.entity.*;
import com.flipkart.order.repository.OrderRepository;
import com.flipkart.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Override
    @Transactional
    public OrderResponse createOrder(String userId, String userEmail, String userName, CreateOrderRequest request) {

        log.info("CREATE ORDER START");

        BigDecimal subtotal = request.getItems().stream()
                .map(i -> i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal shipping = subtotal.compareTo(new BigDecimal("499")) >= 0 ? BigDecimal.ZERO : new BigDecimal("49");
        BigDecimal tax = subtotal.multiply(new BigDecimal("0.18")).setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(shipping).add(tax);

        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .userId(userId)
                .userEmail(userEmail)
                .userName(userName)
                .subtotal(subtotal)
                .shippingCharge(shipping)
                .taxAmount(tax)
                .totalAmount(total)
                .paymentMethod(request.getPaymentMethod())
                .couponCode(request.getCouponCode())
                .shippingAddressLine1("Address ID: " + request.getAddressId())
                .build();

        List<OrderItem> items = request.getItems().stream().map(i -> {
            OrderItem item = OrderItem.builder()
                    .productId(i.getProductId())
                    .productName(i.getProductName())
                    .productImageUrl(i.getProductImageUrl())
                    .brand(i.getBrand())
                    .sellerId(i.getSellerId())
                    .sellerName(i.getSellerName())
                    .quantity(i.getQuantity())
                    .unitPrice(i.getUnitPrice())
                    .totalPrice(i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                    .gstPercentage(i.getGstPercentage())
                    .build();

            item.setOrder(order);   // 🔥 CRITICAL FIX
            return item;
        }).toList();

        order.setItems(items);

        // 🔥 FORCE DB WRITE (no lazy surprises later)
        Order saved = orderRepository.saveAndFlush(order);

        log.info("ORDER SAVED: {}", saved.getId());

        // Build item events for inventory reservation
        List<OrderItemEvent> itemEvents = items.stream().map(i ->
                OrderItemEvent.builder()
                        .productId(i.getProductId())
                        .productName(i.getProductName())
                        .quantity(i.getQuantity())
                        .price(i.getUnitPrice())
                        .unitPrice(i.getUnitPrice())
                        .sellerId(i.getSellerId())
                        .build()
        ).toList();

        try {
            kafkaTemplate.send(KafkaTopics.ORDER_CREATED, saved.getId(),
                    OrderCreatedEvent.builder()
                            .eventId(UUID.randomUUID().toString())
                            .orderId(saved.getId())
                            .userId(userId)
                            .userEmail(userEmail)
                            .userName(userName)
                            .totalAmount(total)
                            .items(itemEvents)
                            .createdAt(LocalDateTime.now())
                            .build());
        } catch (Exception e) {
            log.error("Kafka failed ORDER_CREATED", e);
        }

        // 🔥 BUILD RESPONSE WITHOUT TRIGGERING LAZY LOAD AGAIN
        List<OrderItemResponse> itemResponses = items.stream().map(i ->
                OrderItemResponse.builder()
                        .id(i.getId())
                        .productId(i.getProductId())
                        .productName(i.getProductName())
                        .productImageUrl(i.getProductImageUrl())
                        .brand(i.getBrand())
                        .sellerId(i.getSellerId())
                        .sellerName(i.getSellerName())
                        .quantity(i.getQuantity())
                        .unitPrice(i.getUnitPrice())
                        .totalPrice(i.getTotalPrice())
                        .gstPercentage(i.getGstPercentage())
                        .status(i.getStatus())
                        .returnRequested(i.getReturnRequested())
                        .build()
        ).toList();

        log.info("CREATE ORDER COMPLETE");

        return OrderResponse.builder()
                .id(saved.getId())
                .orderNumber(saved.getOrderNumber())
                .userId(saved.getUserId())
                .status(saved.getStatus())
                .subtotal(saved.getSubtotal())
                .shippingCharge(saved.getShippingCharge())
                .taxAmount(saved.getTaxAmount())
                .discountAmount(saved.getDiscountAmount())
                .totalAmount(saved.getTotalAmount())
                .currency(saved.getCurrency())
                .paymentMethod(saved.getPaymentMethod())
                .paymentStatus(saved.getPaymentStatus())
                .items(itemResponses)
                .createdAt(saved.getCreatedAt())
                .build();
    }

    @Override
    public OrderResponse getOrderById(String orderId, String userId) {
        return mapToResponse(orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId)));
    }

    @Override
    public OrderResponse getOrderByNumber(String orderNumber) {
        return mapToResponse(orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "orderNumber", orderNumber)));
    }

    @Override
    public PagedResponse<OrderResponse> getUserOrders(String userId, Pageable pageable) {
        return toPaged(orderRepository.findByUserId(userId, pageable));
    }

    @Override
    public PagedResponse<OrderResponse> getUserOrdersByStatus(String userId, OrderStatus status, Pageable pageable) {
        return toPaged(orderRepository.findByUserIdAndStatus(userId, status, pageable));
    }

    @Override
    public PagedResponse<OrderResponse> getAllOrders(Pageable pageable) {
        return toPaged(orderRepository.findAll(pageable));
    }

    @Override
    public PagedResponse<OrderResponse> getOrdersByStatus(OrderStatus status, Pageable pageable) {
        return toPaged(orderRepository.findByStatus(status, pageable));
    }

    @Override
    public PagedResponse<OrderResponse> getSellerOrders(String sellerId, Pageable pageable) {
        return toPaged(orderRepository.findOrdersBySellerId(sellerId, pageable));
    }

    // SAGA Step 2: inventory-service responds with reservation result
    @KafkaListener(topics = KafkaTopics.INVENTORY_RESERVED, groupId = "order-service-group")
    @Transactional
    public void handleInventoryReserved(InventoryReservedEvent event) {
        log.info("Order: received InventoryReserved orderId={} status={}", event.getOrderId(), event.getStatus());
        Order order = orderRepository.findById(event.getOrderId()).orElse(null);
        if (order == null) {
            log.warn("Order not found for orderId={}", event.getOrderId());
            return;
        }
        if ("RESERVED".equals(event.getStatus())) {
            order.setStatus(OrderStatus.CONFIRMED);
            order.setConfirmedAt(LocalDateTime.now());
            orderRepository.save(order);
            kafkaTemplate.send(KafkaTopics.PAYMENT_INITIATED, order.getId(),
                    PaymentInitiatedEvent.builder()
                            .eventId(UUID.randomUUID().toString())
                            .orderId(order.getId())
                            .userId(order.getUserId())
                            .userEmail(order.getUserEmail())
                            .amount(order.getTotalAmount())
                            .currency(order.getCurrency())
                            .paymentMethod(order.getPaymentMethod())
                            .initiatedAt(LocalDateTime.now())
                            .build());
            log.info("Order {} CONFIRMED, PaymentInitiated published", order.getId());
        } else {
            order.setStatus(OrderStatus.CANCELLED);
            order.setCancellationReason(event.getReason());
            order.setCancelledAt(LocalDateTime.now());
            orderRepository.save(order);
            log.info("Order {} CANCELLED due to inventory failure: {}", order.getId(), event.getReason());
        }
    }

    // SAGA Step 4: payment-service responds with payment result
    @KafkaListener(topics = KafkaTopics.PAYMENT_PROCESSED, groupId = "order-service-group")
    @Transactional
    public void handlePaymentProcessed(PaymentProcessedEvent event) {
        log.info("Order: received PaymentProcessed orderId={} status={}", event.getOrderId(), event.getStatus());
        Order order = orderRepository.findById(event.getOrderId()).orElse(null);
        if (order == null) {
            log.warn("Order not found for orderId={}", event.getOrderId());
            return;
        }
        if ("SUCCESS".equals(event.getStatus())) {
            order.setStatus(OrderStatus.PROCESSING);
            order.setPaymentId(event.getPaymentId());
            order.setPaymentStatus(PaymentStatus.SUCCESS);
            orderRepository.save(order);
            kafkaTemplate.send(KafkaTopics.NOTIFICATION_EMAIL, order.getId(),
                    NotificationEvent.builder()
                            .eventId(UUID.randomUUID().toString())
                            .userId(order.getUserId())
                            .email(order.getUserEmail())
                            .type("EMAIL")
                            .template("PAYMENT_SUCCESS")
                            .payload(Map.of("orderId", order.getId(), "orderNumber", order.getOrderNumber(),
                                    "amount", event.getAmount()))
                            .createdAt(LocalDateTime.now())
                            .build());
            log.info("Order {} moved to PROCESSING after payment success", order.getId());
        } else {
            order.setStatus(OrderStatus.PAYMENT_FAILED);
            order.setPaymentStatus(PaymentStatus.FAILED);
            orderRepository.save(order);
            // Compensation: release inventory
            kafkaTemplate.send(KafkaTopics.INVENTORY_RELEASE, order.getId(),
                    InventoryReleaseEvent.builder()
                            .eventId(UUID.randomUUID().toString())
                            .orderId(order.getId())
                            .reason("Payment failed: " + event.getFailureReason())
                            .releasedAt(LocalDateTime.now())
                            .build());
            kafkaTemplate.send(KafkaTopics.NOTIFICATION_EMAIL, order.getId(),
                    NotificationEvent.builder()
                            .eventId(UUID.randomUUID().toString())
                            .userId(order.getUserId())
                            .email(order.getUserEmail())
                            .type("EMAIL")
                            .template("PAYMENT_FAILED")
                            .payload(Map.of("orderId", order.getId(), "reason",
                                    event.getFailureReason() != null ? event.getFailureReason() : ""))
                            .createdAt(LocalDateTime.now())
                            .build());
            log.info("Order {} PAYMENT_FAILED, inventory release published", order.getId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderResponse cancelOrder(String orderId, String userId, String reason) {

        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancellationReason(reason);
        order.setCancelledAt(LocalDateTime.now());
        orderRepository.save(order);

        // Compensation: release reserved inventory
        kafkaTemplate.send(KafkaTopics.INVENTORY_RELEASE, orderId,
                InventoryReleaseEvent.builder()
                        .eventId(UUID.randomUUID().toString())
                        .orderId(orderId)
                        .reason("Order cancelled by user: " + reason)
                        .releasedAt(LocalDateTime.now())
                        .build());

        return mapToResponse(order);
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(String orderId, OrderStatus status, String trackingNumber, String logisticsProvider) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        order.setStatus(status);

        if (status == OrderStatus.SHIPPED) {
            order.setTrackingNumber(trackingNumber);
            order.setLogisticsProvider(logisticsProvider);
            order.setShippedAt(LocalDateTime.now());
        }

        if (status == OrderStatus.DELIVERED) {
            order.setDeliveredAt(LocalDateTime.now());
        }

        return mapToResponse(orderRepository.save(order));
    }

    @Override
    public void requestReturn(String orderId, String itemId, String userId, String reason) {

        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        order.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .ifPresent(i -> {
                    i.setReturnRequested(true);
                    i.setReturnReason(reason);
                });

        orderRepository.save(order);
    }

    @Override
    public Object getOrderStats() {
        return Map.of("totalOrders", orderRepository.count());
    }

    private String generateOrderNumber() {
        return "FK-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private OrderResponse mapToResponse(Order o) {
        return OrderResponse.builder()
                .id(o.getId())
                .orderNumber(o.getOrderNumber())
                .userId(o.getUserId())
                .status(o.getStatus())
                .subtotal(o.getSubtotal())
                .shippingCharge(o.getShippingCharge())
                .taxAmount(o.getTaxAmount())
                .discountAmount(o.getDiscountAmount())
                .totalAmount(o.getTotalAmount())
                .currency(o.getCurrency())
                .shippingFullName(o.getShippingFullName())
                .shippingPhone(o.getShippingPhone())
                .shippingAddressLine1(o.getShippingAddressLine1())
                .shippingCity(o.getShippingCity())
                .shippingState(o.getShippingState())
                .shippingPincode(o.getShippingPincode())
                .paymentId(o.getPaymentId())
                .paymentMethod(o.getPaymentMethod())
                .paymentStatus(o.getPaymentStatus())
                .couponCode(o.getCouponCode())
                .trackingNumber(o.getTrackingNumber())
                .logisticsProvider(o.getLogisticsProvider())
                .trackingUrl(o.getTrackingUrl())
                .confirmedAt(o.getConfirmedAt())
                .shippedAt(o.getShippedAt())
                .deliveredAt(o.getDeliveredAt())
                .cancelledAt(o.getCancelledAt())
                .items(o.getItems().stream().map(this::mapItem).toList())
                .createdAt(o.getCreatedAt())
                .build();
    }

    private OrderItemResponse mapItem(OrderItem i) {
        return OrderItemResponse.builder()
                .id(i.getId())
                .productId(i.getProductId())
                .productName(i.getProductName())
                .productImageUrl(i.getProductImageUrl())
                .brand(i.getBrand())
                .sellerId(i.getSellerId())
                .sellerName(i.getSellerName())
                .quantity(i.getQuantity())
                .unitPrice(i.getUnitPrice())
                .totalPrice(i.getTotalPrice())
                .gstPercentage(i.getGstPercentage())
                .status(i.getStatus())
                .returnRequested(i.getReturnRequested())
                .build();
    }

    private PagedResponse<OrderResponse> toPaged(Page<Order> page) {
        return PagedResponse.<OrderResponse>builder()
                .content(page.getContent().stream().map(this::mapToResponse).toList())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .first(page.isFirst())
                .build();
    }
}