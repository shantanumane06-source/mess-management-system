package com.smartmess.dto.attendance;

import com.smartmess.entity.enums.AttendanceStatus;
import com.smartmess.entity.enums.MealSession;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class AttendanceRecordDto {
    private Long id;
    private Long customerId;
    private String customerCode;
    private String customerName;
    private String fullMobile;
    private LocalDate attendanceDate;
    private MealSession mealSession;
    private AttendanceStatus status;
    private String markedBy;
    private String remarks;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public String getCustomerCode() { return customerCode; }
    public void setCustomerCode(String customerCode) { this.customerCode = customerCode; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getFullMobile() { return fullMobile; }
    public void setFullMobile(String fullMobile) { this.fullMobile = fullMobile; }

    public LocalDate getAttendanceDate() { return attendanceDate; }
    public void setAttendanceDate(LocalDate attendanceDate) { this.attendanceDate = attendanceDate; }

    public MealSession getMealSession() { return mealSession; }
    public void setMealSession(MealSession mealSession) { this.mealSession = mealSession; }

    public AttendanceStatus getStatus() { return status; }
    public void setStatus(AttendanceStatus status) { this.status = status; }

    public String getMarkedBy() { return markedBy; }
    public void setMarkedBy(String markedBy) { this.markedBy = markedBy; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
