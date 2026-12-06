package com.smartmess.repository;

import com.smartmess.entity.MonthlyBill;
import com.smartmess.entity.enums.BillStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface MonthlyBillRepository extends JpaRepository<MonthlyBill, Long> {

    Optional<MonthlyBill> findByCustomerIdAndBillingYearAndBillingMonth(
        Long customerId, Integer billingYear, Integer billingMonth);

    List<MonthlyBill> findByBillingYearAndBillingMonthOrderByCustomerFullNameAsc(
        Integer billingYear, Integer billingMonth);

    List<MonthlyBill> findByCustomerIdOrderByBillingYearDescBillingMonthDesc(Long customerId);

    List<MonthlyBill> findByStatusInOrderByBillingYearDescBillingMonthDesc(List<BillStatus> statuses);

    @Query("SELECT COALESCE(SUM(b.grossAmount), 0) FROM MonthlyBill b WHERE b.billingYear = :year AND b.billingMonth = :month")
    BigDecimal sumGrossAmountByPeriod(@Param("year") int year, @Param("month") int month);

    @Query("SELECT COALESCE(SUM(b.amountDue), 0) FROM MonthlyBill b WHERE b.amountDue > 0")
    BigDecimal sumTotalPendingAmount();

    @Query("SELECT COALESCE(SUM(b.amountDue), 0) FROM MonthlyBill b WHERE b.customer.id = :customerId AND b.amountDue > 0")
    BigDecimal sumPendingAmountByCustomer(@Param("customerId") Long customerId);

    @Query("SELECT COALESCE(SUM(b.totalTiffins), 0) FROM MonthlyBill b WHERE b.billingYear = :year AND b.billingMonth = :month")
    Long sumTiffinsByPeriod(@Param("year") int year, @Param("month") int month);

    @Query("SELECT b FROM MonthlyBill b JOIN FETCH b.customer WHERE b.billingYear = :year AND b.billingMonth = :month ORDER BY b.customer.fullName ASC")
    List<MonthlyBill> findDetailedByPeriod(@Param("year") int year, @Param("month") int month);

    @Query("SELECT b FROM MonthlyBill b JOIN FETCH b.customer WHERE b.amountDue > 0 ORDER BY b.billingYear DESC, b.billingMonth DESC, b.customer.fullName ASC")
    List<MonthlyBill> findAllWithPendingBalance();
}
