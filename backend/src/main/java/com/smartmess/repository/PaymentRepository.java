package com.smartmess.repository;

import com.smartmess.entity.Payment;
import com.smartmess.entity.enums.PaymentType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findAllByOrderByPaymentDateDescIdDesc();

    List<Payment> findByCustomerIdOrderByPaymentDateDescIdDesc(Long customerId);

    List<Payment> findByMonthlyBillIdOrderByPaymentDateDescIdDesc(Long monthlyBillId);

    List<Payment> findByPaymentDateBetweenOrderByPaymentDateDescIdDesc(LocalDate start, LocalDate end);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.paymentType <> 'ADVANCE_APPLIED'")
    BigDecimal sumTotalCashPaymentsReceived();

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.paymentType <> 'ADVANCE_APPLIED' AND p.paymentDate BETWEEN :start AND :end")
    BigDecimal sumCashPaymentsReceivedBetween(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.paymentType = :type AND p.paymentDate BETWEEN :start AND :end")
    BigDecimal sumByTypeBetween(@Param("type") PaymentType type, @Param("start") LocalDate start, @Param("end") LocalDate end);
}
