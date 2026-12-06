package com.smartmess.dto.attendance;

import com.smartmess.entity.enums.AttendanceStatus;
import com.smartmess.entity.enums.MealSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public class AttendanceBatchRequest {
    @NotNull(message = "Attendance date is required")
    private LocalDate attendanceDate;

    @NotNull(message = "Meal session is required")
    private MealSession mealSession;

    @NotEmpty(message = "At least one attendance entry is required")
    @Valid
    private List<Entry> entries;

    public static class Entry {
        @NotNull
        private Long customerId;
        @NotNull
        private AttendanceStatus status;
        private String remarks;

        public Long getCustomerId() { return customerId; }
        public void setCustomerId(Long customerId) { this.customerId = customerId; }

        public AttendanceStatus getStatus() { return status; }
        public void setStatus(AttendanceStatus status) { this.status = status; }

        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }
    }

    public LocalDate getAttendanceDate() { return attendanceDate; }
    public void setAttendanceDate(LocalDate attendanceDate) { this.attendanceDate = attendanceDate; }

    public MealSession getMealSession() { return mealSession; }
    public void setMealSession(MealSession mealSession) { this.mealSession = mealSession; }

    public List<Entry> getEntries() { return entries; }
    public void setEntries(List<Entry> entries) { this.entries = entries; }
}
