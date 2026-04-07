package com.flipkart.payment.repository;

import com.flipkart.payment.entity.Refund;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface RefundRepository extends JpaRepository<Refund, String> {
    List<Refund> findByOrderId(String orderId);
    List<Refund> findByPaymentId(String paymentId);
}
