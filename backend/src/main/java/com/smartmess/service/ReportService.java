package com.smartmess.service;

import com.smartmess.entity.Attendance;
import com.smartmess.entity.Customer;
import com.smartmess.entity.MonthlyBill;
import com.smartmess.entity.enums.CustomerStatus;
import com.smartmess.entity.enums.MealSession;
import com.smartmess.repository.AttendanceRepository;
import com.smartmess.repository.CustomerRepository;
import com.smartmess.repository.MonthlyBillRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.*;

@Service
public class ReportService {

    private final AttendanceRepository attendanceRepository;
    private final CustomerRepository customerRepository;
    private final MonthlyBillRepository billRepository;

    public ReportService(AttendanceRepository attendanceRepository,
                         CustomerRepository customerRepository,
                         MonthlyBillRepository billRepository) {
        this.attendanceRepository = attendanceRepository;
        this.customerRepository = customerRepository;
        this.billRepository = billRepository;
    }

    public record ReportTable(String title, List<String> headers, List<List<String>> rows) {}

    public ReportTable buildReport(String type, LocalDate date, Integer year, Integer month, CustomerStatus status) {
        LocalDate targetDate = date != null ? date : LocalDate.now();
        int targetYear = year != null ? year : targetDate.getYear();
        int targetMonth = month != null ? month : targetDate.getMonthValue();
        String monthLabel = Month.of(targetMonth).getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + targetYear;

        return switch (type.toUpperCase()) {
            case "DAILY_ATTENDANCE" -> dailyAttendanceReport(targetDate);
            case "MONTHLY_ATTENDANCE" -> monthlyAttendanceReport(targetYear, targetMonth, monthLabel);
            case "CUSTOMER_TIFFIN" -> customerTiffinReport(targetYear, targetMonth, monthLabel);
            case "MONTHLY_REVENUE" -> monthlyRevenueReport(targetYear, targetMonth, monthLabel);
            case "PENDING_PAYMENTS" -> pendingPaymentsReport();
            case "ADVANCE_PAYMENTS" -> advancePaymentsReport();
            case "CUSTOMERS_STATUS" -> customersStatusReport(status);
            default -> throw new IllegalArgumentException("Unsupported report type: " + type);
        };
    }

    private ReportTable dailyAttendanceReport(LocalDate date) {
        List<Attendance> records = attendanceRepository.findByAttendanceDateOrderByCustomerFullNameAsc(date);
        List<String> headers = List.of("Date", "Customer Code", "Customer Name", "Mobile", "Session", "Status", "Marked By", "Remarks");
        List<List<String>> rows = records.stream().map(a -> List.of(
            a.getAttendanceDate().toString(),
            a.getCustomer().getCustomerCode(),
            a.getCustomer().getFullName(),
            a.getCustomer().getFullMobile(),
            a.getMealSession().name(),
            a.getStatus().name(),
            a.getMarkedBy(),
            a.getRemarks() != null ? a.getRemarks() : ""
        )).toList();
        return new ReportTable("Daily Attendance Report - " + date, headers, rows);
    }

    private ReportTable monthlyAttendanceReport(int year, int month, String monthLabel) {
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        List<Attendance> records = attendanceRepository.findByAttendanceDateBetweenOrderByAttendanceDateAscCustomerFullNameAsc(start, end);
        List<String> headers = List.of("Date", "Customer Code", "Customer Name", "Session", "Status", "Marked By");
        List<List<String>> rows = records.stream().map(a -> List.of(
            a.getAttendanceDate().toString(),
            a.getCustomer().getCustomerCode(),
            a.getCustomer().getFullName(),
            a.getMealSession().name(),
            a.getStatus().name(),
            a.getMarkedBy()
        )).toList();
        return new ReportTable("Monthly Attendance Log - " + monthLabel, headers, rows);
    }

    private ReportTable customerTiffinReport(int year, int month, String monthLabel) {
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        List<Object[]> counts = attendanceRepository.countPresentGroupedByCustomerAndSession(start, end);
        Map<Long, int[]> countMap = new HashMap<>();
        for (Object[] row : counts) {
            Long custId = (Long) row[0];
            MealSession session = (MealSession) row[1];
            int c = ((Number) row[2]).intValue();
            int[] arr = countMap.computeIfAbsent(custId, k -> new int[2]);
            if (session == MealSession.LUNCH) arr[0] = c;
            else arr[1] = c;
        }
        List<Customer> customers = customerRepository.findAllByOrderByIdDesc();
        List<String> headers = List.of("Customer ID", "Name", "Status", "Lunch Tiffins", "Dinner Tiffins", "Total Tiffins", "Rate (Rs.)", "Estimated Charges (Rs.)");
        List<List<String>> rows = customers.stream().map(c -> {
            int[] arr = countMap.getOrDefault(c.getId(), new int[]{0, 0});
            int total = arr[0] + arr[1];
            BigDecimal est = c.getPricePerTiffin().multiply(BigDecimal.valueOf(total));
            return List.of(
                c.getCustomerCode(),
                c.getFullName(),
                c.getStatus().name(),
                String.valueOf(arr[0]),
                String.valueOf(arr[1]),
                String.valueOf(total),
                c.getPricePerTiffin().toPlainString(),
                est.toPlainString()
            );
        }).toList();
        return new ReportTable("Customer-wise Tiffin Report - " + monthLabel, headers, rows);
    }

    private ReportTable monthlyRevenueReport(int year, int month, String monthLabel) {
        List<MonthlyBill> bills = billRepository.findDetailedByPeriod(year, month);
        List<String> headers = List.of("Bill No", "Customer", "Total Tiffins", "Rate (Rs.)", "Gross (Rs.)", "Advance Applied (Rs.)", "Other Paid (Rs.)", "Due (Rs.)", "Status");
        List<List<String>> rows = bills.stream().map(b -> List.of(
            b.getBillNumber(),
            b.getCustomer().getFullName(),
            String.valueOf(b.getTotalTiffins()),
            b.getPricePerTiffinSnapshot().toPlainString(),
            b.getGrossAmount().toPlainString(),
            b.getAdvanceApplied().toPlainString(),
            b.getOtherPayments().toPlainString(),
            b.getAmountDue().toPlainString(),
            b.getStatus().name()
        )).toList();
        return new ReportTable("Monthly Revenue Report - " + monthLabel, headers, rows);
    }

    private ReportTable pendingPaymentsReport() {
        List<MonthlyBill> pending = billRepository.findAllWithPendingBalance();
        List<String> headers = List.of("Bill No", "Period", "Customer ID", "Customer Name", "Mobile", "Gross (Rs.)", "Paid/Adv (Rs.)", "Amount Due (Rs.)", "Status");
        List<List<String>> rows = pending.stream().map(b -> List.of(
            b.getBillNumber(),
            Month.of(b.getBillingMonth()).getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + b.getBillingYear(),
            b.getCustomer().getCustomerCode(),
            b.getCustomer().getFullName(),
            b.getCustomer().getFullMobile(),
            b.getGrossAmount().toPlainString(),
            b.getAdvanceApplied().add(b.getOtherPayments()).toPlainString(),
            b.getAmountDue().toPlainString(),
            b.getStatus().name()
        )).toList();
        return new ReportTable("Pending Payments Report", headers, rows);
    }

    private ReportTable advancePaymentsReport() {
        List<Customer> customers = customerRepository.findAllByOrderByIdDesc();
        List<String> headers = List.of("Customer ID", "Name", "Mobile", "Status", "Remaining Advance Balance (Rs.)");
        List<List<String>> rows = customers.stream().map(c -> List.of(
            c.getCustomerCode(),
            c.getFullName(),
            c.getFullMobile(),
            c.getStatus().name(),
            c.getAdvanceBalance().toPlainString()
        )).toList();
        return new ReportTable("Advance Payment Balances Report", headers, rows);
    }

    private ReportTable customersStatusReport(CustomerStatus status) {
        List<Customer> customers = status != null
            ? customerRepository.findByStatusOrderByFullNameAsc(status)
            : customerRepository.findAllByOrderByIdDesc();
        List<String> headers = List.of("Customer ID", "Name", "Gender", "Mobile", "Joining Date", "Price/Tiffin (Rs.)", "Advance (Rs.)", "Status");
        List<List<String>> rows = customers.stream().map(c -> List.of(
            c.getCustomerCode(),
            c.getFullName(),
            c.getGender().name(),
            c.getFullMobile(),
            c.getJoiningDate().toString(),
            c.getPricePerTiffin().toPlainString(),
            c.getAdvanceBalance().toPlainString(),
            c.getStatus().name()
        )).toList();
        String label = status != null ? status.name() + " Customers Report" : "All Customers (Active & Inactive) Report";
        return new ReportTable(label, headers, rows);
    }
}
