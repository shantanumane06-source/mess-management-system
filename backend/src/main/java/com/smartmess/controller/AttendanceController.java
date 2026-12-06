package com.smartmess.controller;

import com.smartmess.dto.attendance.AttendanceBatchRequest;
import com.smartmess.dto.attendance.AttendanceDailySheetResponse;
import com.smartmess.dto.attendance.AttendanceMarkRequest;
import com.smartmess.dto.attendance.AttendanceRecordDto;
import com.smartmess.entity.AuditLog;
import com.smartmess.service.AttendanceService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping("/daily")
    public ResponseEntity<AttendanceDailySheetResponse> getDailySheet(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(attendanceService.getDailySheet(date));
    }

    @PostMapping("/mark")
    public ResponseEntity<AttendanceRecordDto> markSingle(@Valid @RequestBody AttendanceMarkRequest request) {
        return ResponseEntity.ok(attendanceService.markSingle(request));
    }

    @PostMapping("/mark-batch")
    public ResponseEntity<List<AttendanceRecordDto>> markBatch(@Valid @RequestBody AttendanceBatchRequest request) {
        return ResponseEntity.ok(attendanceService.markBatch(request));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<List<AuditLog>> getAuditLogs() {
        return ResponseEntity.ok(attendanceService.getAuditHistory());
    }
}
