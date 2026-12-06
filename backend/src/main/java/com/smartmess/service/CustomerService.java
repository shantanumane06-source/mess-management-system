package com.smartmess.service;

import com.smartmess.dto.attendance.AttendanceRecordDto;
import com.smartmess.dto.billing.MonthlyBillResponse;
import com.smartmess.dto.customer.CustomerDetailResponse;
import com.smartmess.dto.customer.CustomerRequest;
import com.smartmess.dto.customer.CustomerResponse;
import com.smartmess.dto.payment.PaymentResponse;
import com.smartmess.entity.Attendance;
import com.smartmess.entity.Customer;
import com.smartmess.entity.MonthlyBill;
import com.smartmess.entity.Payment;
import com.smartmess.entity.enums.*;
import com.smartmess.exception.BusinessRuleException;
import com.smartmess.exception.DuplicateResourceException;
import com.smartmess.exception.ResourceNotFoundException;
import com.smartmess.repository.AttendanceRepository;
import com.smartmess.repository.CustomerRepository;
import com.smartmess.repository.MonthlyBillRepository;
import com.smartmess.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final AttendanceRepository attendanceRepository;
    private final PaymentRepository paymentRepository;
    private final MonthlyBillRepository monthlyBillRepository;
    private final AuditLogService auditLogService;

    public CustomerService(CustomerRepository customerRepository,
                           AttendanceRepository attendanceRepository,
                           PaymentRepository paymentRepository,
                           MonthlyBillRepository monthlyBillRepository,
                           AuditLogService auditLogService) {
        this.customerRepository = customerRepository;
        this.attendanceRepository = attendanceRepository;
        this.paymentRepository = paymentRepository;
        this.monthlyBillRepository = monthlyBillRepository;
        this.auditLogService = auditLogService;
    }

    public List<CustomerResponse> searchCustomers(String query, CustomerStatus status) {
        return customerRepository.searchCustomers(query, status).stream()
            .map(this::toResponse)
            .toList();
    }

    public CustomerResponse getCustomer(Long id) {
        Customer customer = findEntity(id);
        return toResponse(customer);
    }

    public CustomerDetailResponse getCustomerDetail(Long id) {
        Customer customer = findEntity(id);
        CustomerDetailResponse detail = new CustomerDetailResponse();
        detail.setCustomer(toResponse(customer));

        List<AttendanceRecordDto> attendanceHistory = attendanceRepository
            .findByCustomerIdOrderByAttendanceDateDescMealSessionAsc(id)
            .stream()
            .map(this::toAttendanceDto)
            .toList();
        detail.setAttendanceHistory(attendanceHistory);

        List<PaymentResponse> paymentHistory = paymentRepository
            .findByCustomerIdOrderByPaymentDateDescIdDesc(id)
            .stream()
            .map(this::toPaymentDto)
            .toList();
        detail.setPaymentHistory(paymentHistory);

        List<MonthlyBillResponse> bills = monthlyBillRepository
            .findByCustomerIdOrderByBillingYearDescBillingMonthDesc(id)
            .stream()
            .map(this::toBillSummaryDto)
            .toList();
        detail.setMonthlyBills(bills);

        LocalDate now = LocalDate.now();
        LocalDate monthStart = now.withDayOfMonth(1);
        LocalDate monthEnd = now.withDayOfMonth(now.lengthOfMonth());
        detail.setCurrentMonthLunchCount(attendanceRepository.countByCustomerIdAndAttendanceDateBetweenAndMealSessionAndStatus(
            id, monthStart, monthEnd, MealSession.LUNCH, AttendanceStatus.PRESENT));
        detail.setCurrentMonthDinnerCount(attendanceRepository.countByCustomerIdAndAttendanceDateBetweenAndMealSessionAndStatus(
            id, monthStart, monthEnd, MealSession.DINNER, AttendanceStatus.PRESENT));

        return detail;
    }

    @Transactional
    public CustomerResponse createCustomer(CustomerRequest request) {
        Customer customer = new Customer();
        applyRequestFields(customer, request, true);
        customer.syncFullMobile();

        if (customerRepository.existsByFullMobile(customer.getFullMobile())) {
            throw new DuplicateResourceException("A customer with mobile number " + customer.getFullMobile() + " already exists.");
        }

        customer.setCustomerCode(generateCustomerCode());
        BigDecimal initialAdvance = request.getAdvanceBalance() != null ? request.getAdvanceBalance() : BigDecimal.ZERO;
        customer.setAdvanceBalance(initialAdvance);

        Customer saved = customerRepository.save(customer);

        if (initialAdvance.compareTo(BigDecimal.ZERO) > 0) {
            Payment advancePayment = new Payment();
            advancePayment.setReceiptNumber("RCP-" + LocalDate.now().toString().replace("-", "") + "-"
                + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
            advancePayment.setCustomer(saved);
            advancePayment.setAmount(initialAdvance);
            advancePayment.setPaymentType(PaymentType.ADVANCE_DEPOSIT);
            advancePayment.setPaymentMethod(PaymentMethod.CASH);
            advancePayment.setPaymentDate(saved.getJoiningDate());
            advancePayment.setNotes("Initial advance payment at registration");
            advancePayment.setRecordedBy(auditLogService.getCurrentUsername());
            paymentRepository.save(advancePayment);
        }

        auditLogService.log("CUSTOMER", saved.getId(), "CREATED", null, saved.getCustomerCode() + " - " + saved.getFullName(),
            "Customer registered with tiffin price " + saved.getPricePerTiffin());

        return toResponse(saved);
    }

    @Transactional
    public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
        Customer customer = findEntity(id);
        String oldSummary = customer.getFullName() + " | ₹" + customer.getPricePerTiffin() + " | " + customer.getStatus();

        applyRequestFields(customer, request, false);
        customer.syncFullMobile();

        if (customerRepository.existsByFullMobileAndIdNot(customer.getFullMobile(), id)) {
            throw new DuplicateResourceException("Another customer already uses mobile number " + customer.getFullMobile());
        }

        Customer saved = customerRepository.save(customer);
        String newSummary = saved.getFullName() + " | ₹" + saved.getPricePerTiffin() + " | " + saved.getStatus();
        auditLogService.log("CUSTOMER", saved.getId(), "UPDATED", oldSummary, newSummary, "Customer profile updated");

        return toResponse(saved);
    }

    @Transactional
    public CustomerResponse deactivateCustomer(Long id) {
        Customer customer = findEntity(id);
        CustomerStatus prev = customer.getStatus();
        customer.setStatus(CustomerStatus.INACTIVE);
        Customer saved = customerRepository.save(customer);
        auditLogService.log("CUSTOMER", saved.getId(), "DEACTIVATED", prev.name(), CustomerStatus.INACTIVE.name(),
            "Customer deactivated");
        return toResponse(saved);
    }

    @Transactional
    public CustomerResponse activateCustomer(Long id) {
        Customer customer = findEntity(id);
        CustomerStatus prev = customer.getStatus();
        customer.setStatus(CustomerStatus.ACTIVE);
        Customer saved = customerRepository.save(customer);
        auditLogService.log("CUSTOMER", saved.getId(), "ACTIVATED", prev.name(), CustomerStatus.ACTIVE.name(),
            "Customer activated");
        return toResponse(saved);
    }

    @Transactional
    public void deleteCustomer(Long id) {
        Customer customer = findEntity(id);
        boolean hasBills = !monthlyBillRepository.findByCustomerIdOrderByBillingYearDescBillingMonthDesc(id).isEmpty();
        boolean hasPayments = !paymentRepository.findByCustomerIdOrderByPaymentDateDescIdDesc(id).isEmpty();
        if (hasBills || hasPayments) {
            throw new BusinessRuleException(
                "Cannot permanently delete customer with existing bills or payment records. Please deactivate the customer instead.");
        }
        customerRepository.delete(customer);
        auditLogService.log("CUSTOMER", id, "DELETED", customer.getCustomerCode() + " - " + customer.getFullName(),
            null, "Customer permanently deleted");
    }

    public Customer findEntity(Long id) {
        return customerRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Customer not found with ID: " + id));
    }

    private void applyRequestFields(Customer customer, CustomerRequest request, boolean isNew) {
        customer.setFullName(request.getFullName().trim());
        customer.setGender(request.getGender());
        customer.setCountryCode(request.getCountryCode().trim());
        customer.setMobileNumber(request.getMobileNumber().trim());
        customer.setPricePerTiffin(request.getPricePerTiffin());
        customer.setJoiningDate(request.getJoiningDate());
        customer.setStatus(request.getStatus());
        customer.setAddress(request.getAddress() != null ? request.getAddress().trim() : null);
        if (!isNew && request.getAdvanceBalance() != null) {
            // Preserve existing advance balance unless explicitly managed via PaymentService
            customer.setAdvanceBalance(customer.getAdvanceBalance());
        }
    }

    private String generateCustomerCode() {
        long nextNum = customerRepository.findMaxId() + 1;
        String candidate = String.format("MESS-%04d", nextNum);
        while (customerRepository.findByCustomerCode(candidate).isPresent()) {
            nextNum++;
            candidate = String.format("MESS-%04d", nextNum);
        }
        return candidate;
    }

    public CustomerResponse toResponse(Customer c) {
        CustomerResponse dto = new CustomerResponse();
        dto.setId(c.getId());
        dto.setCustomerCode(c.getCustomerCode());
        dto.setFullName(c.getFullName());
        dto.setGender(c.getGender());
        dto.setCountryCode(c.getCountryCode());
        dto.setMobileNumber(c.getMobileNumber());
        dto.setFullMobile(c.getFullMobile());
        dto.setPricePerTiffin(c.getPricePerTiffin());
        dto.setAdvanceBalance(c.getAdvanceBalance());
        dto.setPendingDue(monthlyBillRepository.sumPendingAmountByCustomer(c.getId()));
        dto.setJoiningDate(c.getJoiningDate());
        dto.setStatus(c.getStatus());
        dto.setAddress(c.getAddress());
        dto.setCreatedAt(c.getCreatedAt());
        return dto;
    }

    private AttendanceRecordDto toAttendanceDto(Attendance a) {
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

    private PaymentResponse toPaymentDto(Payment p) {
        PaymentResponse dto = new PaymentResponse();
        dto.setId(p.getId());
        dto.setReceiptNumber(p.getReceiptNumber());
        dto.setCustomerId(p.getCustomer().getId());
        dto.setCustomerCode(p.getCustomer().getCustomerCode());
        dto.setCustomerName(p.getCustomer().getFullName());
        dto.setFullMobile(p.getCustomer().getFullMobile());
        if (p.getMonthlyBill() != null) {
            dto.setMonthlyBillId(p.getMonthlyBill().getId());
            dto.setBillNumber(p.getMonthlyBill().getBillNumber());
        }
        dto.setAmount(p.getAmount());
        dto.setPaymentType(p.getPaymentType());
        dto.setPaymentMethod(p.getPaymentMethod());
        dto.setReferenceNumber(p.getReferenceNumber());
        dto.setPaymentDate(p.getPaymentDate());
        dto.setNotes(p.getNotes());
        dto.setRecordedBy(p.getRecordedBy());
        dto.setCreatedAt(p.getCreatedAt());
        return dto;
    }

    private MonthlyBillResponse toBillSummaryDto(MonthlyBill b) {
        MonthlyBillResponse dto = new MonthlyBillResponse();
        dto.setId(b.getId());
        dto.setBillNumber(b.getBillNumber());
        dto.setCustomerId(b.getCustomer().getId());
        dto.setCustomerCode(b.getCustomer().getCustomerCode());
        dto.setCustomerName(b.getCustomer().getFullName());
        dto.setFullMobile(b.getCustomer().getFullMobile());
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
        return dto;
    }
}
