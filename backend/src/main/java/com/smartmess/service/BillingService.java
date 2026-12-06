package com.smartmess.service;

import com.smartmess.dto.billing.GenerateBillsRequest;
import com.smartmess.dto.billing.MonthlyBillResponse;
import com.smartmess.entity.*;
import com.smartmess.entity.enums.*;
import com.smartmess.exception.BusinessRuleException;
import com.smartmess.exception.ResourceNotFoundException;
import com.smartmess.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.*;

@Service
public class BillingService {

    private final MonthlyBillRepository billRepository;
    private final CustomerRepository customerRepository;
    private final AttendanceRepository attendanceRepository;
    private final PaymentRepository paymentRepository;
    private final WhatsappNotificationRepository whatsappRepository;
    private final AuditLogService auditLogService;

    public BillingService(MonthlyBillRepository billRepository,
                          CustomerRepository customerRepository,
                          AttendanceRepository attendanceRepository,
                          PaymentRepository paymentRepository,
                          WhatsappNotificationRepository whatsappRepository,
                          AuditLogService auditLogService) {
        this.billRepository = billRepository;
        this.customerRepository = customerRepository;
        this.attendanceRepository = attendanceRepository;
        this.paymentRepository = paymentRepository;
        this.whatsappRepository = whatsappRepository;
        this.auditLogService = auditLogService;
    }

    public List<MonthlyBillResponse> getBillsByPeriod(int year, int month) {
        return billRepository.findDetailedByPeriod(year, month).stream()
            .map(this::toResponse)
            .toList();
    }

    public MonthlyBillResponse getBillById(Long id) {
        MonthlyBill bill = findEntity(id);
        return toResponse(bill);
    }

    @Transactional
    public List<MonthlyBillResponse> generateMonthlyBills(GenerateBillsRequest request) {
        int year = request.getYear();
        int month = request.getMonth();
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());

        List<Object[]> counts = attendanceRepository.countPresentGroupedByCustomerAndSession(start, end);
        Map<Long, int[]> customerMealCounts = new HashMap<>();
        for (Object[] row : counts) {
            Long custId = (Long) row[0];
            MealSession session = (MealSession) row[1];
            int count = ((Number) row[2]).intValue();
            int[] arr = customerMealCounts.computeIfAbsent(custId, k -> new int[2]);
            if (session == MealSession.LUNCH) {
                arr[0] = count;
            } else {
                arr[1] = count;
            }
        }

        // Bill active customers + any inactive customers who had attendance during this month
        List<Customer> allCustomers = customerRepository.findAllByOrderByIdDesc();
        List<MonthlyBillResponse> generatedOrExisting = new ArrayList<>();

        for (Customer customer : allCustomers) {
            int[] mealCounts = customerMealCounts.getOrDefault(customer.getId(), new int[]{0, 0});
            int lunchCount = mealCounts[0];
            int dinnerCount = mealCounts[1];
            boolean hasAttendance = (lunchCount + dinnerCount) > 0;

            if (customer.getStatus() != CustomerStatus.ACTIVE && !hasAttendance) {
                continue;
            }
            if (customer.getJoiningDate() != null && customer.getJoiningDate().isAfter(end) && !hasAttendance) {
                continue;
            }

            Optional<MonthlyBill> existingOpt = billRepository
                .findByCustomerIdAndBillingYearAndBillingMonth(customer.getId(), year, month);

            if (existingOpt.isPresent()) {
                MonthlyBill existing = existingOpt.get();
                if (!request.isRegenerateDrafts() || existing.getStatus() != BillStatus.DRAFT) {
                    generatedOrExisting.add(toResponse(existing));
                    continue;
                }
                // Regenerate DRAFT bill only (never alter APPROVED / PARTIALLY_PAID / PAID bills)
                populateBillCalculations(existing, customer, lunchCount, dinnerCount);
                MonthlyBill saved = billRepository.save(existing);
                if (request.isAutoApplyAdvance() && saved.getAmountDue().compareTo(BigDecimal.ZERO) > 0
                    && customer.getAdvanceBalance().compareTo(BigDecimal.ZERO) > 0) {
                    applyAdvanceInternal(saved, customer, null);
                }
                generatedOrExisting.add(toResponse(saved));
                continue;
            }

            MonthlyBill bill = new MonthlyBill();
            bill.setCustomer(customer);
            bill.setBillingYear(year);
            bill.setBillingMonth(month);
            bill.setBillNumber(String.format("BILL-%d%02d-%04d", year, month, customer.getId()));
            bill.setStatus(BillStatus.DRAFT);
            bill.setAdvanceApplied(BigDecimal.ZERO);
            bill.setOtherPayments(BigDecimal.ZERO);
            populateBillCalculations(bill, customer, lunchCount, dinnerCount);

            MonthlyBill saved = billRepository.save(bill);

            if (request.isAutoApplyAdvance() && saved.getAmountDue().compareTo(BigDecimal.ZERO) > 0
                && customer.getAdvanceBalance().compareTo(BigDecimal.ZERO) > 0) {
                applyAdvanceInternal(saved, customer, null);
            }

            auditLogService.log("MONTHLY_BILL", saved.getId(), "GENERATED", null,
                saved.getBillNumber() + " Gross: " + saved.getGrossAmount(),
                "Monthly bill generated for " + customer.getFullName());

            generatedOrExisting.add(toResponse(saved));
        }

        generatedOrExisting.sort(Comparator.comparing(MonthlyBillResponse::getCustomerName));
        return generatedOrExisting;
    }

    @Transactional
    public MonthlyBillResponse approveBill(Long billId) {
        MonthlyBill bill = findEntity(billId);
        if (bill.getStatus() != BillStatus.DRAFT) {
            return toResponse(bill);
        }
        bill.setApprovedAt(LocalDateTime.now());
        bill.setApprovedBy(auditLogService.getCurrentUsername());
        if (bill.getAmountDue().compareTo(BigDecimal.ZERO) == 0) {
            bill.setStatus(BillStatus.PAID);
        } else if (bill.getAdvanceApplied().add(bill.getOtherPayments()).compareTo(BigDecimal.ZERO) > 0) {
            bill.setStatus(BillStatus.PARTIALLY_PAID);
        } else {
            bill.setStatus(BillStatus.APPROVED);
        }
        MonthlyBill saved = billRepository.save(bill);
        auditLogService.log("MONTHLY_BILL", saved.getId(), "APPROVED", "DRAFT", saved.getStatus().name(),
            "Bill " + saved.getBillNumber() + " approved for WhatsApp reminders & collection");
        return toResponse(saved);
    }

    @Transactional
    public List<MonthlyBillResponse> approveAllDrafts(int year, int month) {
        List<MonthlyBill> bills = billRepository.findByBillingYearAndBillingMonthOrderByCustomerFullNameAsc(year, month);
        List<MonthlyBillResponse> updated = new ArrayList<>();
        for (MonthlyBill bill : bills) {
            if (bill.getStatus() == BillStatus.DRAFT) {
                updated.add(approveBill(bill.getId()));
            } else {
                updated.add(toResponse(bill));
            }
        }
        return updated;
    }

    @Transactional
    public MonthlyBillResponse applyAdvanceCredit(Long billId, BigDecimal requestedAmount) {
        MonthlyBill bill = findEntity(billId);
        Customer customer = bill.getCustomer();

        if (bill.getAmountDue().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("This bill has no remaining amount due.");
        }
        if (customer.getAdvanceBalance().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Customer has no available advance credit balance.");
        }

        applyAdvanceInternal(bill, customer, requestedAmount);
        return toResponse(bill);
    }

    private void applyAdvanceInternal(MonthlyBill bill, Customer customer, BigDecimal requestedAmount) {
        BigDecimal available = customer.getAdvanceBalance();
        BigDecimal maxApplicable = bill.getAmountDue().min(available);
        BigDecimal toApply = requestedAmount != null ? requestedAmount : maxApplicable;

        if (toApply.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Advance amount to apply must be greater than zero.");
        }
        if (toApply.compareTo(available) > 0) {
            throw new BusinessRuleException("Requested advance exceeds customer's available balance of ₹" + available);
        }
        if (toApply.compareTo(bill.getAmountDue()) > 0) {
            throw new BusinessRuleException("Requested advance exceeds bill's remaining due of ₹" + bill.getAmountDue());
        }

        customer.setAdvanceBalance(available.subtract(toApply));
        customerRepository.save(customer);

        bill.setAdvanceApplied(bill.getAdvanceApplied().add(toApply));
        bill.recalculateTotals();
        billRepository.save(bill);

        Payment advanceRecord = new Payment();
        advanceRecord.setReceiptNumber("ADV-" + LocalDate.now().toString().replace("-", "") + "-"
            + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
        advanceRecord.setCustomer(customer);
        advanceRecord.setMonthlyBill(bill);
        advanceRecord.setAmount(toApply);
        advanceRecord.setPaymentType(PaymentType.ADVANCE_APPLIED);
        advanceRecord.setPaymentMethod(PaymentMethod.ADVANCE_CREDIT);
        advanceRecord.setPaymentDate(LocalDate.now());
        advanceRecord.setNotes("Advance credit applied to bill " + bill.getBillNumber());
        advanceRecord.setRecordedBy(auditLogService.getCurrentUsername());
        paymentRepository.save(advanceRecord);

        auditLogService.log("MONTHLY_BILL", bill.getId(), "ADVANCE_APPLIED",
            "Due: " + bill.getAmountDue().add(toApply),
            "Due: " + bill.getAmountDue(),
            "Applied ₹" + toApply + " advance credit to " + bill.getBillNumber());
    }

    private void populateBillCalculations(MonthlyBill bill, Customer customer, int lunchCount, int dinnerCount) {
        bill.setTotalLunchTiffins(lunchCount);
        bill.setTotalDinnerTiffins(dinnerCount);
        bill.setPricePerTiffinSnapshot(customer.getPricePerTiffin());
        bill.recalculateTotals();

        bill.getItems().clear();
        BillItem lunchItem = new BillItem();
        lunchItem.setMonthlyBill(bill);
        lunchItem.setItemDescription("Lunch Tiffins (" + lunchCount + " meals @ ₹" + customer.getPricePerTiffin() + ")");
        lunchItem.setMealSession(MealSession.LUNCH);
        lunchItem.setQuantity(lunchCount);
        lunchItem.setUnitPrice(customer.getPricePerTiffin());
        lunchItem.setLineTotal(customer.getPricePerTiffin().multiply(BigDecimal.valueOf(lunchCount)));
        bill.getItems().add(lunchItem);

        BillItem dinnerItem = new BillItem();
        dinnerItem.setMonthlyBill(bill);
        dinnerItem.setItemDescription("Dinner Tiffins (" + dinnerCount + " meals @ ₹" + customer.getPricePerTiffin() + ")");
        dinnerItem.setMealSession(MealSession.DINNER);
        dinnerItem.setQuantity(dinnerCount);
        dinnerItem.setUnitPrice(customer.getPricePerTiffin());
        dinnerItem.setLineTotal(customer.getPricePerTiffin().multiply(BigDecimal.valueOf(dinnerCount)));
        bill.getItems().add(dinnerItem);
    }

    public MonthlyBill findEntity(Long id) {
        return billRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Monthly bill not found with ID: " + id));
    }

    public MonthlyBillResponse toResponse(MonthlyBill b) {
        MonthlyBillResponse dto = new MonthlyBillResponse();
        dto.setId(b.getId());
        dto.setBillNumber(b.getBillNumber());
        dto.setCustomerId(b.getCustomer().getId());
        dto.setCustomerCode(b.getCustomer().getCustomerCode());
        dto.setCustomerName(b.getCustomer().getFullName());
        dto.setFullMobile(b.getCustomer().getFullMobile());
        dto.setCustomerAdvanceBalance(b.getCustomer().getAdvanceBalance());
        dto.setBillingYear(b.getBillingYear());
        dto.setBillingMonth(b.getBillingMonth());
        String monthName = Month.of(b.getBillingMonth()).getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        dto.setBillingPeriodLabel(monthName + " " + b.getBillingYear());
        dto.setTotalLunchTiffins(b.getTotalLunchTiffins());
        dto.setTotalDinnerTiffins(b.getTotalDinnerTiffins());
        dto.setTotalTiffins(b.getTotalTiffins());
        dto.setPricePerTiffinSnapshot(b.getPricePerTiffinSnapshot());
        dto.setGrossAmount(b.getGrossAmount());
        dto.setAdvanceApplied(b.getAdvanceApplied());
        dto.setOtherPayments(b.getOtherPayments());
        dto.setAmountDue(b.getAmountDue());
        dto.setStatus(b.getStatus());
        dto.setApprovedAt(b.getApprovedAt());
        dto.setApprovedBy(b.getApprovedBy());
        dto.setGeneratedAt(b.getGeneratedAt());

        whatsappRepository.findTopByMonthlyBillIdOrderByCreatedAtDesc(b.getId())
            .ifPresent(w -> dto.setWhatsappStatus(w.getStatus().name()));

        dto.setItems(b.getItems().stream().map(item -> {
            MonthlyBillResponse.ItemDto itemDto = new MonthlyBillResponse.ItemDto();
            itemDto.setId(item.getId());
            itemDto.setItemDescription(item.getItemDescription());
            itemDto.setMealSession(item.getMealSession());
            itemDto.setQuantity(item.getQuantity());
            itemDto.setUnitPrice(item.getUnitPrice());
            itemDto.setLineTotal(item.getLineTotal());
            return itemDto;
        }).toList());

        return dto;
    }
}
