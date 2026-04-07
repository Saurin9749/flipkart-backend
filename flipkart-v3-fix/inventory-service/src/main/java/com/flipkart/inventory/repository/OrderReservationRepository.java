package com.flipkart.inventory.repository;

import com.flipkart.inventory.entity.OrderReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface OrderReservationRepository extends JpaRepository<OrderReservation, String> {

    List<OrderReservation> findByOrderIdAndReleasedFalse(String orderId);

    @Modifying
    @Transactional
    @Query("UPDATE OrderReservation r SET r.released = true WHERE r.orderId = :orderId")
    void markAllReleasedForOrder(@Param("orderId") String orderId);
}
