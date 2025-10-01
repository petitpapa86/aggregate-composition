package com.servicecomposer.bounded_contexts.finance.infrastructure;

import com.servicecomposer.bounded_contexts.finance.domain.models.Payment;
import com.servicecomposer.bounded_contexts.finance.domain.models.PaymentId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Payment repository for persistence operations.
 */
@Repository
public interface PaymentRepository extends JpaRepository<Payment, String> {

    /**
     * Find payment by order ID.
     */
    @Query("SELECT p FROM Payment p WHERE p.orderId = :orderId")
    Optional<Payment> findByOrderId(@Param("orderId") String orderId);

    /**
     * Find payment by payment ID.
     */
    Optional<Payment> findById(String paymentId);

    /**
     * Check if payment exists for order ID.
     */
    boolean existsByOrderId(String orderId);
}