package com.smartmess.dto.dashboard;

import java.math.BigDecimal;
import java.util.List;

public class DashboardResponse {
    private long totalCustomers;
    private long activeCustomers;
    private long inactiveCustomers;
    private long todayLunchAttendance;
    private long todayDinnerAttendance;
    private long monthlyTotalTiffins;
    private BigDecimal monthlyRevenue;
    private BigDecimal monthlyCollectedPayments;
    private BigDecimal pendingCustomerPayments;
    private BigDecimal advancePaymentsBalance;
    private List<DailyAttendancePoint> dailyAttendanceChart;
    private List<MonthlyRevenuePoint> monthlyRevenueChart;

    public static class DailyAttendancePoint {
        private String date;
        private long lunchCount;
        private long dinnerCount;

        public DailyAttendancePoint(String date, long lunchCount, long dinnerCount) {
            this.date = date;
            this.lunchCount = lunchCount;
            this.dinnerCount = dinnerCount;
        }

        public String getDate() { return date; }
        public long getLunchCount() { return lunchCount; }
        public long getDinnerCount() { return dinnerCount; }
    }

    public static class MonthlyRevenuePoint {
        private String monthLabel;
        private BigDecimal billedRevenue;
        private BigDecimal collectedAmount;
        private long totalTiffins;

        public MonthlyRevenuePoint(String monthLabel, BigDecimal billedRevenue, BigDecimal collectedAmount, long totalTiffins) {
            this.monthLabel = monthLabel;
            this.billedRevenue = billedRevenue;
            this.collectedAmount = collectedAmount;
            this.totalTiffins = totalTiffins;
        }

        public String getMonthLabel() { return monthLabel; }
        public BigDecimal getBilledRevenue() { return billedRevenue; }
        public BigDecimal getCollectedAmount() { return collectedAmount; }
        public long getTotalTiffins() { return totalTiffins; }
    }

    public long getTotalCustomers() { return totalCustomers; }
    public void setTotalCustomers(long totalCustomers) { this.totalCustomers = totalCustomers; }

    public long getActiveCustomers() { return activeCustomers; }
    public void setActiveCustomers(long activeCustomers) { this.activeCustomers = activeCustomers; }

    public long getInactiveCustomers() { return inactiveCustomers; }
    public void setInactiveCustomers(long inactiveCustomers) { this.inactiveCustomers = inactiveCustomers; }

    public long getTodayLunchAttendance() { return todayLunchAttendance; }
    public void setTodayLunchAttendance(long todayLunchAttendance) { this.todayLunchAttendance = todayLunchAttendance; }

    public long getTodayDinnerAttendance() { return todayDinnerAttendance; }
    public void setTodayDinnerAttendance(long todayDinnerAttendance) { this.todayDinnerAttendance = todayDinnerAttendance; }

    public long getMonthlyTotalTiffins() { return monthlyTotalTiffins; }
    public void setMonthlyTotalTiffins(long monthlyTotalTiffins) { this.monthlyTotalTiffins = monthlyTotalTiffins; }

    public BigDecimal getMonthlyRevenue() { return monthlyRevenue; }
    public void setMonthlyRevenue(BigDecimal monthlyRevenue) { this.monthlyRevenue = monthlyRevenue; }

    public BigDecimal getMonthlyCollectedPayments() { return monthlyCollectedPayments; }
    public void setMonthlyCollectedPayments(BigDecimal monthlyCollectedPayments) { this.monthlyCollectedPayments = monthlyCollectedPayments; }

    public BigDecimal getPendingCustomerPayments() { return pendingCustomerPayments; }
    public void setPendingCustomerPayments(BigDecimal pendingCustomerPayments) { this.pendingCustomerPayments = pendingCustomerPayments; }

    public BigDecimal getAdvancePaymentsBalance() { return advancePaymentsBalance; }
    public void setAdvancePaymentsBalance(BigDecimal advancePaymentsBalance) { this.advancePaymentsBalance = advancePaymentsBalance; }

    public List<DailyAttendancePoint> getDailyAttendanceChart() { return dailyAttendanceChart; }
    public void setDailyAttendanceChart(List<DailyAttendancePoint> dailyAttendanceChart) { this.dailyAttendanceChart = dailyAttendanceChart; }

    public List<MonthlyRevenuePoint> getMonthlyRevenueChart() { return monthlyRevenueChart; }
    public void setMonthlyRevenueChart(List<MonthlyRevenuePoint> monthlyRevenueChart) { this.monthlyRevenueChart = monthlyRevenueChart; }
}
