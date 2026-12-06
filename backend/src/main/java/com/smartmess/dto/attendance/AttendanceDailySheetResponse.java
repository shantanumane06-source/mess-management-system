package com.smartmess.dto.attendance;

import com.smartmess.entity.enums.AttendanceStatus;
import java.time.LocalDate;
import java.util.List;

public class AttendanceDailySheetResponse {
    private LocalDate date;
    private long lunchPresentCount;
    private long dinnerPresentCount;
    private List<CustomerSheetRow> rows;

    public static class CustomerSheetRow {
        private Long customerId;
        private String customerCode;
        private String customerName;
        private String fullMobile;
        private Long lunchRecordId;
        private AttendanceStatus lunchStatus;
        private String lunchRemarks;
        private Long dinnerRecordId;
        private AttendanceStatus dinnerStatus;
        private String dinnerRemarks;
        private long monthlyLunchTiffins;
        private long monthlyDinnerTiffins;
        private long monthlyTotalTiffins;

        public Long getCustomerId() { return customerId; }
        public void setCustomerId(Long customerId) { this.customerId = customerId; }

        public String getCustomerCode() { return customerCode; }
        public void setCustomerCode(String customerCode) { this.customerCode = customerCode; }

        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }

        public String getFullMobile() { return fullMobile; }
        public void setFullMobile(String fullMobile) { this.fullMobile = fullMobile; }

        public Long getLunchRecordId() { return lunchRecordId; }
        public void setLunchRecordId(Long lunchRecordId) { this.lunchRecordId = lunchRecordId; }

        public AttendanceStatus getLunchStatus() { return lunchStatus; }
        public void setLunchStatus(AttendanceStatus lunchStatus) { this.lunchStatus = lunchStatus; }

        public String getLunchRemarks() { return lunchRemarks; }
        public void setLunchRemarks(String lunchRemarks) { this.lunchRemarks = lunchRemarks; }

        public Long getDinnerRecordId() { return dinnerRecordId; }
        public void setDinnerRecordId(Long dinnerRecordId) { this.dinnerRecordId = dinnerRecordId; }

        public AttendanceStatus getDinnerStatus() { return dinnerStatus; }
        public void setDinnerStatus(AttendanceStatus dinnerStatus) { this.dinnerStatus = dinnerStatus; }

        public String getDinnerRemarks() { return dinnerRemarks; }
        public void setDinnerRemarks(String dinnerRemarks) { this.dinnerRemarks = dinnerRemarks; }

        public long getMonthlyLunchTiffins() { return monthlyLunchTiffins; }
        public void setMonthlyLunchTiffins(long monthlyLunchTiffins) { this.monthlyLunchTiffins = monthlyLunchTiffins; }

        public long getMonthlyDinnerTiffins() { return monthlyDinnerTiffins; }
        public void setMonthlyDinnerTiffins(long monthlyDinnerTiffins) { this.monthlyDinnerTiffins = monthlyDinnerTiffins; }

        public long getMonthlyTotalTiffins() { return monthlyTotalTiffins; }
        public void setMonthlyTotalTiffins(long monthlyTotalTiffins) { this.monthlyTotalTiffins = monthlyTotalTiffins; }
    }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public long getLunchPresentCount() { return lunchPresentCount; }
    public void setLunchPresentCount(long lunchPresentCount) { this.lunchPresentCount = lunchPresentCount; }

    public long getDinnerPresentCount() { return dinnerPresentCount; }
    public void setDinnerPresentCount(long dinnerPresentCount) { this.dinnerPresentCount = dinnerPresentCount; }

    public List<CustomerSheetRow> getRows() { return rows; }
    public void setRows(List<CustomerSheetRow> rows) { this.rows = rows; }
}
