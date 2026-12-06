package com.smartmess.repository;

import com.smartmess.entity.Attendance;
import com.smartmess.entity.enums.AttendanceStatus;
import com.smartmess.entity.enums.MealSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByCustomerIdAndAttendanceDateAndMealSession(
        Long customerId, LocalDate attendanceDate, MealSession mealSession);

    List<Attendance> findByAttendanceDateOrderByCustomerFullNameAsc(LocalDate attendanceDate);

    List<Attendance> findByAttendanceDateAndMealSessionOrderByCustomerFullNameAsc(
        LocalDate attendanceDate, MealSession mealSession);

    List<Attendance> findByCustomerIdOrderByAttendanceDateDescMealSessionAsc(Long customerId);

    List<Attendance> findByCustomerIdAndAttendanceDateBetweenOrderByAttendanceDateDesc(
        Long customerId, LocalDate startDate, LocalDate endDate);

    List<Attendance> findByAttendanceDateBetweenOrderByAttendanceDateAscCustomerFullNameAsc(
        LocalDate startDate, LocalDate endDate);

    long countByAttendanceDateAndMealSessionAndStatus(
        LocalDate date, MealSession session, AttendanceStatus status);

    long countByCustomerIdAndAttendanceDateBetweenAndMealSessionAndStatus(
        Long customerId, LocalDate startDate, LocalDate endDate, MealSession session, AttendanceStatus status);

    @Query("SELECT COUNT(a) FROM Attendance a WHERE a.attendanceDate BETWEEN :start AND :end AND a.status = 'PRESENT'")
    long countPresentBetween(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT a.customer.id, a.mealSession, COUNT(a) FROM Attendance a " +
           "WHERE a.attendanceDate BETWEEN :start AND :end AND a.status = 'PRESENT' " +
           "GROUP BY a.customer.id, a.mealSession")
    List<Object[]> countPresentGroupedByCustomerAndSession(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT a.attendanceDate, a.mealSession, COUNT(a) FROM Attendance a " +
           "WHERE a.attendanceDate BETWEEN :start AND :end AND a.status = 'PRESENT' " +
           "GROUP BY a.attendanceDate, a.mealSession ORDER BY a.attendanceDate ASC")
    List<Object[]> countDailyPresentByDateRange(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
