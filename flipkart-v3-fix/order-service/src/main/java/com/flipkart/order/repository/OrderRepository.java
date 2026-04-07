package com.flipkart.order.repository;

import com.flipkart.common.enums.OrderStatus;
import com.flipkart.order.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, String> {

    // ================= SINGLE FETCH =================

    @Query("SELECT o FROM Order o LEFT JOIN FETCH o.items WHERE o.orderNumber = :orderNumber")
    Optional<Order> findByOrderNumber(@Param("orderNumber") String orderNumber);

    @Query("SELECT o FROM Order o LEFT JOIN FETCH o.items WHERE o.id = :id AND o.userId = :userId")
    Optional<Order> findByIdAndUserId(@Param("id") String id,
                                      @Param("userId") String userId);

    // ================= PAGINATION (WITH COUNT QUERY) =================

    @Query(
            value = "SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items WHERE o.userId = :userId",
            countQuery = "SELECT COUNT(o) FROM Order o WHERE o.userId = :userId"
    )
    Page<Order> findByUserId(@Param("userId") String userId, Pageable pageable);

    @Query(
            value = "SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items WHERE o.userId = :userId AND o.status = :status",
            countQuery = "SELECT COUNT(o) FROM Order o WHERE o.userId = :userId AND o.status = :status"
    )
    Page<Order> findByUserIdAndStatus(@Param("userId") String userId,
                                      @Param("status") OrderStatus status,
                                      Pageable pageable);

    @Query(
            value = "SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items WHERE o.status = :status",
            countQuery = "SELECT COUNT(o) FROM Order o WHERE o.status = :status"
    )
    Page<Order> findByStatus(@Param("status") OrderStatus status, Pageable pageable);

    @Query(
            value = "SELECT DISTINCT o FROM Order o JOIN o.items i WHERE i.sellerId = :sellerId",
            countQuery = "SELECT COUNT(DISTINCT o) FROM Order o JOIN o.items i WHERE i.sellerId = :sellerId"
    )
    Page<Order> findOrdersBySellerId(@Param("sellerId") String sellerId, Pageable pageable);

    // ================= NON-PAGED =================

    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items WHERE o.userId = :userId AND o.status IN :statuses")
    List<Order> findByUserIdAndStatusIn(@Param("userId") String userId,
                                        @Param("statuses") List<OrderStatus> statuses);

    // ================= ANALYTICS =================

    long countByStatus(OrderStatus status);

    long countByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.status = 'DELIVERED' AND o.createdAt BETWEEN :start AND :end")
    java.math.BigDecimal sumRevenueByDateRange(@Param("start") LocalDateTime start,
                                               @Param("end") LocalDateTime end);

    // ================= UTILITY =================

    boolean existsByOrderNumber(String orderNumber);
}