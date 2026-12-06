package com.smartmess.repository;

import com.smartmess.entity.WhatsappNotification;
import com.smartmess.entity.enums.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface WhatsappNotificationRepository extends JpaRepository<WhatsappNotification, Long> {

    List<WhatsappNotification> findAllByOrderByCreatedAtDesc();

    List<WhatsappNotification> findByMonthlyBillIdOrderByCreatedAtDesc(Long monthlyBillId);

    Optional<WhatsappNotification> findTopByMonthlyBillIdOrderByCreatedAtDesc(Long monthlyBillId);

    boolean existsByMonthlyBillIdAndStatusIn(Long monthlyBillId, List<NotificationStatus> statuses);

    @Query("SELECT w FROM WhatsappNotification w JOIN FETCH w.customer JOIN FETCH w.monthlyBill " +
           "WHERE w.monthlyBill.billingYear = :year AND w.monthlyBill.billingMonth = :month " +
           "ORDER BY w.createdAt DESC")
    List<WhatsappNotification> findByBillPeriod(@Param("year") int year, @Param("month") int month);
}
