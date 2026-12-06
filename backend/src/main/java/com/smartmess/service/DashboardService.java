package com.smartmess.service;

import com.smartmess.dto.dashboard.DashboardResponse;
import com.smartmess.entity.Customer;
import com.smartmess.entity.enums.AttendanceStatus;
import com.smartmess.entity.enums.CustomerStatus;
import com.smartmess.entity.enums.MealSession;
import com.smartmess.repository.AttendanceRepository;
import com.smartmess.repository.CustomerRepository;
import com.smartmess.repository.MonthlyBillRepository;
import com.smartmess.repository.PaymentRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class DashboardService {

    private final CustomerRepository customerRepository;
    private final AttendanceRepository attendanceRepository;
    private final MonthlyBillRepository billRepository;
    private final PaymentRepository paymentRepository;

    public DashboardService(CustomerRepository customerRepository,
                            AttendanceRepository attendanceRepository,
                            MonthlyBillRepository billRepository,
                            PaymentRepository paymentRepository) {
        this.customerRepository = customerRepository;
        this.attendanceRepository = attendanceRepository;
        this.billRepository = billRepository;
        this.paymentRepository = paymentRepository;
    }

    public DashboardResponse getDashboardMetrics(Integer year, Integer month) {
        LocalDate today = LocalDate.now();
        int targetYear = year != null ? year : today.getYear();
        int targetMonth = month != null ? month : today.getMonthValue();
        LocalDate monthStart = LocalDate.of(targetYear, targetMonth, 1);
        LocalDate monthEnd = monthStart.withDayOfMonth(monthStart.lengthOfMonth());

        DashboardResponse dto = new DashboardResponse();
        long totalCustomers = customerRepository.count();
        long activeCustomers = customerRepository.countByStatus(CustomerStatus.ACTIVE);
        dto.setTotalCustomers(totalCustomers);
        dto.setActiveCustomers(activeCustomers);
        dto.setInactiveCustomers(totalCustomers - activeCustomers);

        dto.setTodayLunchAttendance(attendanceRepository.countByAttendanceDateAndMealSessionAndStatus(
            today, MealSession.LUNCH, AttendanceStatus.PRESENT));
        dto.setTodayDinnerAttendance(attendanceRepository.countByAttendanceDateAndMealSessionAndStatus(
            today, MealSession.DINNER, AttendanceStatus.PRESENT));

        long monthlyTiffins = attendanceRepository.countPresentBetween(monthStart, monthEnd);
        dto.setMonthlyTotalTiffins(monthlyTiffins);

        // Monthly revenue uses generated bills if available, otherwise estimates from actual attendance × customer price
        BigDecimal billedGross = billRepository.sumGrossAmountByPeriod(targetYear, targetMonth);
        if (billedGross.compareTo(BigDecimal.ZERO) > 0) {
            dto.setMonthlyRevenue(billedGross);
        } else {
            dto.setMonthlyRevenue(estimateRevenueFromAttendance(monthStart, monthEnd));
        }

        dto.setMonthlyCollectedPayments(paymentRepository.sumCashPaymentsReceivedBetween(monthStart, monthEnd));
        dto.setPendingCustomerPayments(billRepository.sumTotalPendingAmount());
        dto.setAdvancePaymentsBalance(customerRepository.sumTotalAdvanceBalance());

        dto.setDailyAttendanceChart(buildDailyAttendanceSeries(monthStart, monthEnd));
        dto.setMonthlyRevenueChart(buildMonthlyRevenueSeries(YearMonth.of(targetYear, targetMonth)));

        return dto;
    }

    private BigDecimal estimateRevenueFromAttendance(LocalDate start, LocalDate end) {
        List<Object[]> grouped = attendanceRepository.countPresentGroupedByCustomerAndSession(start, end);
        Map<Long, BigDecimal> prices = new HashMap<>();
        for (Customer c : customerRepository.findAll()) {
            prices.put(c.getId(), c.getPricePerTiffin());
        }
        BigDecimal total = BigDecimal.ZERO;
        for (Object[] row : grouped) {
            Long custId = (Long) row[0];
            long count = ((Number) row[2]).longValue();
            BigDecimal price = prices.getOrDefault(custId, BigDecimal.ZERO);
            total = total.add(price.multiply(BigDecimal.valueOf(count)));
        }
        return total;
    }

    private List<DashboardResponse.DailyAttendancePoint> buildDailyAttendanceSeries(LocalDate start, LocalDate end) {
        List<Object[]> raw = attendanceRepository.countDailyPresentByDateRange(start, end);
        Map<LocalDate, long[]> byDate = new TreeMap<>();
        for (Object[] row : raw) {
            LocalDate d = (LocalDate) row[0];
            MealSession s = (MealSession) row[1];
            long count = ((Number) row[2]).longValue();
            long[] arr = byDate.computeIfAbsent(d, k -> new long[2]);
            if (s == MealSession.LUNCH) arr[0] = count;
            else arr[1] = count;
        }
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM");
        List<DashboardResponse.DailyAttendancePoint> points = new ArrayList<>();
        for (Map.Entry<LocalDate, long[]> entry : byDate.entrySet()) {
            points.add(new DashboardResponse.DailyAttendancePoint(
                entry.getKey().format(fmt), entry.getValue()[0], entry.getValue()[1]));
        }
        return points;
    }

    private List<DashboardResponse.MonthlyRevenuePoint> buildMonthlyRevenueSeries(YearMonth endMonth) {
        List<DashboardResponse.MonthlyRevenuePoint> points = new ArrayList<>();
        DateTimeFormatter labelFmt = DateTimeFormatter.ofPattern("MMM yy");
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = endMonth.minusMonths(i);
            LocalDate s = ym.atDay(1);
            LocalDate e = ym.atEndOfMonth();
            BigDecimal billed = billRepository.sumGrossAmountByPeriod(ym.getYear(), ym.getMonthValue());
            if (billed.compareTo(BigDecimal.ZERO) == 0) {
                billed = estimateRevenueFromAttendance(s, e);
            }
            BigDecimal collected = paymentRepository.sumCashPaymentsReceivedBetween(s, e);
            long tiffins = attendanceRepository.countPresentBetween(s, e);
            points.add(new DashboardResponse.MonthlyRevenuePoint(ym.format(labelFmt), billed, collected, tiffins));
        }
        return points;
    }
}
