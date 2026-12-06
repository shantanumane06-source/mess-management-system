package com.smartmess.service;

import com.smartmess.dto.attendance.AttendanceBatchRequest;
import com.smartmess.dto.attendance.AttendanceDailySheetResponse;
import com.smartmess.dto.attendance.AttendanceMarkRequest;
import com.smartmess.dto.attendance.AttendanceRecordDto;
import com.smartmess.entity.Attendance;
import com.smartmess.entity.AuditLog;
import com.smartmess.entity.Customer;
import com.smartmess.entity.enums.AttendanceStatus;
import com.smartmess.entity.enums.CustomerStatus;
import com.smartmess.entity.enums.MealSession;
import com.smartmess.exception.BusinessRuleException;
import com.smartmess.exception.ResourceNotFoundException;
import com.smartmess.repository.AttendanceRepository;
import com.smartmess.repository.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final CustomerRepository customerRepository;
    private final AuditLogService auditLogService;

    public AttendanceService(AttendanceRepository attendanceRepository,
                             CustomerRepository customerRepository,
                             AuditLogService auditLogService) {
        this.attendanceRepository = attendanceRepository;
        this.customerRepository = customerRepository;
        this.auditLogService = auditLogService;
    }

    public AttendanceDailySheetResponse getDailySheet(LocalDate date) {
        LocalDate targetDate = date != null ? date : LocalDate.now();
        List<Customer> activeCustomers = customerRepository.findByStatusOrderByFullNameAsc(CustomerStatus.ACTIVE);
        List<Attendance> dayRecords = attendanceRepository.findByAttendanceDateOrderByCustomerFullNameAsc(targetDate);

        Map<Long, Attendance> lunchMap = new HashMap<>();
        Map<Long, Attendance> dinnerMap = new HashMap<>();
        for (Attendance a : dayRecords) {
            if (a.getMealSession() == MealSession.LUNCH) {
                lunchMap.put(a.getCustomer().getId(), a);
            } else {
                dinnerMap.put(a.getCustomer().getId(), a);
            }
        }

        LocalDate monthStart = targetDate.withDayOfMonth(1);
        LocalDate monthEnd = targetDate.withDayOfMonth(targetDate.lengthOfMonth());
        List<Object[]> monthlyCounts = attendanceRepository.countPresentGroupedByCustomerAndSession(monthStart, monthEnd);
        Map<Long, long[]> monthlyByCustomer = new HashMap<>();
        for (Object[] row : monthlyCounts) {
            Long custId = (Long) row[0];
            MealSession session = (MealSession) row[1];
            long count = ((Number) row[2]).longValue();
            long[] arr = monthlyByCustomer.computeIfAbsent(custId, k -> new long[2]);
            if (session == MealSession.LUNCH) {
                arr[0] = count;
            } else {
                arr[1] = count;
            }
        }

        List<AttendanceDailySheetResponse.CustomerSheetRow> rows = new ArrayList<>();
        for (Customer c : activeCustomers) {
            // Only show customers whose joining date is on or before the selected date
            if (c.getJoiningDate() != null && c.getJoiningDate().isAfter(targetDate)) {
                continue;
            }
            AttendanceDailySheetResponse.CustomerSheetRow row = new AttendanceDailySheetResponse.CustomerSheetRow();
            row.setCustomerId(c.getId());
            row.setCustomerCode(c.getCustomerCode());
            row.setCustomerName(c.getFullName());
            row.setFullMobile(c.getFullMobile());

            Attendance lunch = lunchMap.get(c.getId());
            if (lunch != null) {
                row.setLunchRecordId(lunch.getId());
                row.setLunchStatus(lunch.getStatus());
                row.setLunchRemarks(lunch.getRemarks());
            }

            Attendance dinner = dinnerMap.get(c.getId());
            if (dinner != null) {
                row.setDinnerRecordId(dinner.getId());
                row.setDinnerStatus(dinner.getStatus());
                row.setDinnerRemarks(dinner.getRemarks());
            }

            long[] counts = monthlyByCustomer.getOrDefault(c.getId(), new long[]{0L, 0L});
            row.setMonthlyLunchTiffins(counts[0]);
            row.setMonthlyDinnerTiffins(counts[1]);
            row.setMonthlyTotalTiffins(counts[0] + counts[1]);
            rows.add(row);
        }

        AttendanceDailySheetResponse response = new AttendanceDailySheetResponse();
        response.setDate(targetDate);
        response.setLunchPresentCount(attendanceRepository.countByAttendanceDateAndMealSessionAndStatus(
            targetDate, MealSession.LUNCH, AttendanceStatus.PRESENT));
        response.setDinnerPresentCount(attendanceRepository.countByAttendanceDateAndMealSessionAndStatus(
            targetDate, MealSession.DINNER, AttendanceStatus.PRESENT));
        response.setRows(rows);
        return response;
    }

    @Transactional
    public AttendanceRecordDto markSingle(AttendanceMarkRequest request) {
        Attendance saved = upsertAttendance(
            request.getCustomerId(),
            request.getAttendanceDate(),
            request.getMealSession(),
            request.getStatus(),
            request.getRemarks()
        );
        return toDto(saved);
    }

    @Transactional
    public List<AttendanceRecordDto> markBatch(AttendanceBatchRequest request) {
        List<AttendanceRecordDto> results = new ArrayList<>();
        for (AttendanceBatchRequest.Entry entry : request.getEntries()) {
            Attendance saved = upsertAttendance(
                entry.getCustomerId(),
                request.getAttendanceDate(),
                request.getMealSession(),
                entry.getStatus(),
                entry.getRemarks()
            );
            results.add(toDto(saved));
        }
        return results;
    }

    public List<AuditLog> getAuditHistory() {
        return auditLogService.getAttendanceAuditLogs();
    }

    private Attendance upsertAttendance(Long customerId, LocalDate date, MealSession session,
                                        AttendanceStatus newStatus, String remarks) {
        Customer customer = customerRepository.findById(customerId)
            .orElseThrow(() -> new ResourceNotFoundException("Customer not found with ID: " + customerId));

        Optional<Attendance> existingOpt = attendanceRepository
            .findByCustomerIdAndAttendanceDateAndMealSession(customerId, date, session);

        String username = auditLogService.getCurrentUsername();

        if (existingOpt.isPresent()) {
            Attendance existing = existingOpt.get();
            AttendanceStatus oldStatus = existing.getStatus();
            if (oldStatus != newStatus || (remarks != null && !remarks.equals(existing.getRemarks()))) {
                existing.setStatus(newStatus);
                existing.setRemarks(remarks);
                existing.setMarkedBy(username);
                Attendance updated = attendanceRepository.save(existing);

                auditLogService.log(
                    "ATTENDANCE",
                    updated.getId(),
                    "ATTENDANCE_CORRECTION",
                    oldStatus.name(),
                    newStatus.name(),
                    String.format("%s (%s) on %s [%s]%s",
                        customer.getFullName(), customer.getCustomerCode(), date, session,
                        remarks != null && !remarks.isBlank() ? " - Reason: " + remarks : "")
                );
                return updated;
            }
            return existing;
        } else {
            if (customer.getStatus() != CustomerStatus.ACTIVE) {
                throw new BusinessRuleException(
                    "Cannot mark attendance for inactive customer: " + customer.getFullName());
            }
            Attendance attendance = new Attendance();
            attendance.setCustomer(customer);
            attendance.setAttendanceDate(date);
            attendance.setMealSession(session);
            attendance.setStatus(newStatus);
            attendance.setMarkedBy(username);
            attendance.setRemarks(remarks);
            Attendance created = attendanceRepository.save(attendance);

            auditLogService.log(
                "ATTENDANCE",
                created.getId(),
                "ATTENDANCE_MARKED",
                null,
                newStatus.name(),
                String.format("%s (%s) on %s [%s]",
                    customer.getFullName(), customer.getCustomerCode(), date, session)
            );
            return created;
        }
    }

    private AttendanceRecordDto toDto(Attendance a) {
        AttendanceRecordDto dto = new AttendanceRecordDto();
        dto.setId(a.getId());
        dto.setCustomerId(a.getCustomer().getId());
        dto.setCustomerCode(a.getCustomer().getCustomerCode());
        dto.setCustomerName(a.getCustomer().getFullName());
        dto.setFullMobile(a.getCustomer().getFullMobile());
        dto.setAttendanceDate(a.getAttendanceDate());
        dto.setMealSession(a.getMealSession());
        dto.setStatus(a.getStatus());
        dto.setMarkedBy(a.getMarkedBy());
        dto.setRemarks(a.getRemarks());
        dto.setUpdatedAt(a.getUpdatedAt());
        return dto;
    }
}
