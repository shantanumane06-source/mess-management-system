package com.smartmess.dto.customer;

import com.smartmess.dto.attendance.AttendanceRecordDto;
import com.smartmess.dto.billing.MonthlyBillResponse;
import com.smartmess.dto.payment.PaymentResponse;
import java.util.List;

public class CustomerDetailResponse {
    private CustomerResponse customer;
    private List<AttendanceRecordDto> attendanceHistory;
    private List<PaymentResponse> paymentHistory;
    private List<MonthlyBillResponse> monthlyBills;
    private long currentMonthLunchCount;
    private long currentMonthDinnerCount;

    public CustomerResponse getCustomer() { return customer; }
    public void setCustomer(CustomerResponse customer) { this.customer = customer; }

    public List<AttendanceRecordDto> getAttendanceHistory() { return attendanceHistory; }
    public void setAttendanceHistory(List<AttendanceRecordDto> attendanceHistory) { this.attendanceHistory = attendanceHistory; }

    public List<PaymentResponse> getPaymentHistory() { return paymentHistory; }
    public void setPaymentHistory(List<PaymentResponse> paymentHistory) { this.paymentHistory = paymentHistory; }

    public List<MonthlyBillResponse> getMonthlyBills() { return monthlyBills; }
    public void setMonthlyBills(List<MonthlyBillResponse> monthlyBills) { this.monthlyBills = monthlyBills; }

    public long getCurrentMonthLunchCount() { return currentMonthLunchCount; }
    public void setCurrentMonthLunchCount(long currentMonthLunchCount) { this.currentMonthLunchCount = currentMonthLunchCount; }

    public long getCurrentMonthDinnerCount() { return currentMonthDinnerCount; }
    public void setCurrentMonthDinnerCount(long currentMonthDinnerCount) { this.currentMonthDinnerCount = currentMonthDinnerCount; }
}
