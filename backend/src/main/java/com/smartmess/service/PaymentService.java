package com.smartmess.service;

import com.smartmess.dto.payment.CustomerOutstandingDto;
import com.smartmess.dto.payment.PaymentRequest;
import com.smartmess.dto.payment.PaymentResponse;
import com.smartmess.entity.Customer;
import com.smartmess.entity.MonthlyBill;
import com.smartmess.entity.Payment;
import com.smartmess.entity.enums.BillStatus;
import com.smartmess.entity.enums.PaymentMethod;
import com.smartmess.entity.enums.PaymentType;
import com.smartmess.exception.BusinessRuleException;
import com.smartmess.exception.ResourceNotFoundException;
import com.smartmess.repository.CustomerRepository;
import com.smartmess.repository.MonthlyBillRepository;
import com.smartmess.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final CustomerRepository customerRepository;
    private final MonthlyBillRepository billRepository;
    private final AuditLogService auditLogService;

    public PaymentService(PaymentRepository paymentRepository,
                          CustomerRepository customerRepository,
                          MonthlyBillRepository billRepository,
                          AuditLogService auditLogService) {
        this.paymentRepository = paymentRepository;
        this.customerRepository = customerRepository;
        this.billRepository = billRepository;
        this.auditLogService = auditLogService;
    }

    public List<PaymentResponse> getAllPayments() {
        return paymentRepository.findAllByOrderByPaymentDateDescIdDesc().stream()
            .map(this::toResponse)
            .toList();
    }

    public PaymentResponse getPaymentById(Long id) {
        return toResponse(findEntity(id));
    }

    public Map<String, BigDecimal> getPaymentSummary() {
        Map<String, BigDecimal> summary = new LinkedHashMap<>();
        summary.put("totalReceived", paymentRepository.sumTotalCashPaymentsReceived());
        summary.put("totalPending", billRepository.sumTotalPendingAmount());
        summary.put("totalAdvanceBalance", customerRepository.sumTotalAdvanceBalance());
        return summary;
    }

    public List<CustomerOutstandingDto> getCustomerOutstandings() {
        List<Customer> customers = customerRepository.findAllByOrderByIdDesc();
        return customers.stream().map(c -> {
            BigDecimal due = billRepository.sumPendingAmountByCustomer(c.getId());
            BigDecimal adv = c.getAdvanceBalance() != null ? c.getAdvanceBalance() : BigDecimal.ZERO;
            BigDecimal net = due.subtract(adv);
            CustomerOutstandingDto dto = new CustomerOutstandingDto();
            dto.setCustomerId(c.getId());
            dto.setCustomerCode(c.getCustomerCode());
            dto.setCustomerName(c.getFullName());
            dto.setFullMobile(c.getFullMobile());
            dto.setTotalBilledDue(due);
            dto.setAdvanceBalance(adv);
            dto.setNetPayable(net.compareTo(BigDecimal.ZERO) > 0 ? net : BigDecimal.ZERO);
            return dto;
        }).toList();
    }

    @Transactional
    public PaymentResponse recordPayment(PaymentRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
            .orElseThrow(() -> new ResourceNotFoundException("Customer not found with ID: " + request.getCustomerId()));

        if (request.getPaymentType() == PaymentType.ADVANCE_APPLIED) {
            throw new BusinessRuleException("Use the Apply Advance action on a monthly bill to apply advance credit.");
        }
        if (request.getPaymentMethod() == PaymentMethod.ADVANCE_CREDIT) {
            throw new BusinessRuleException("ADVANCE_CREDIT method is reserved for advance credit adjustments.");
        }

        LocalDate paymentDate = request.getPaymentDate() != null ? request.getPaymentDate() : LocalDate.now();
        Payment payment = new Payment();
        payment.setReceiptNumber("RCP-" + paymentDate.toString().replace("-", "") + "-"
            + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
        payment.setCustomer(customer);
        payment.setAmount(request.getAmount());
        payment.setPaymentType(request.getPaymentType());
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setReferenceNumber(request.getReferenceNumber());
        payment.setPaymentDate(paymentDate);
        payment.setNotes(request.getNotes());
        payment.setRecordedBy(auditLogService.getCurrentUsername());

        if (request.getPaymentType() == PaymentType.ADVANCE_DEPOSIT) {
            customer.setAdvanceBalance(customer.getAdvanceBalance().add(request.getAmount()));
            customerRepository.save(customer);
            Payment saved = paymentRepository.save(payment);
            auditLogService.log("PAYMENT", saved.getId(), "ADVANCE_DEPOSIT", null,
                "₹" + saved.getAmount() + " via " + saved.getPaymentMethod(),
                "Advance deposit recorded for " + customer.getFullName());
            return toResponse(saved);
        }

        // BILL_PAYMENT flow
        if (request.getMonthlyBillId() == null) {
            throw new BusinessRuleException("Please select a monthly bill for bill payment.");
        }

        MonthlyBill bill = billRepository.findById(request.getMonthlyBillId())
            .orElseThrow(() -> new ResourceNotFoundException("Monthly bill not found with ID: " + request.getMonthlyBillId()));

        if (!bill.getCustomer().getId().equals(customer.getId())) {
            throw new BusinessRuleException("Selected bill does not belong to the chosen customer.");
        }
        if (bill.getAmountDue().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("This bill is already fully paid.");
        }
        if (request.getAmount().compareTo(bill.getAmountDue()) > 0) {
            throw new BusinessRuleException(
                "Payment amount ₹" + request.getAmount() + " exceeds remaining bill due ₹" + bill.getAmountDue()
                + ". Record any extra amount as an Advance Deposit.");
        }

        // Automatically approve bill on payment if still DRAFT
        if (bill.getStatus() == BillStatus.DRAFT) {
            bill.setStatus(BillStatus.APPROVED);
            bill.setApprovedAt(java.time.LocalDateTime.now());
            bill.setApprovedBy(auditLogService.getCurrentUsername());
        }

        bill.setOtherPayments(bill.getOtherPayments().add(request.getAmount()));
        bill.recalculateTotals();
        billRepository.save(bill);

        payment.setMonthlyBill(bill);
        Payment saved = paymentRepository.save(payment);

        auditLogService.log("PAYMENT", saved.getId(), "BILL_PAYMENT", null,
            "₹" + saved.getAmount() + " (" + saved.getPaymentMethod() + ") for " + bill.getBillNumber(),
            "Bill payment recorded; remaining due: ₹" + bill.getAmountDue());

        return toResponse(saved);
    }

    public Payment findEntity(Long id) {
        return paymentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Payment not found with ID: " + id));
    }

    public PaymentResponse toResponse(Payment p) {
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
}
