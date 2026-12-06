package com.smartmess;

import com.smartmess.dto.attendance.AttendanceMarkRequest;
import com.smartmess.dto.billing.GenerateBillsRequest;
import com.smartmess.dto.billing.MonthlyBillResponse;
import com.smartmess.dto.customer.CustomerRequest;
import com.smartmess.dto.customer.CustomerResponse;
import com.smartmess.dto.payment.PaymentRequest;
import com.smartmess.entity.enums.*;
import com.smartmess.exception.BusinessRuleException;
import com.smartmess.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SmartMessApplicationTests {

    @Autowired private CustomerService customerService;
    @Autowired private AttendanceService attendanceService;
    @Autowired private BillingService billingService;
    @Autowired private PaymentService paymentService;
    @Autowired private WhatsappService whatsappService;
    @Autowired private PdfService pdfService;
    @Autowired private ExcelService excelService;
    @Autowired private ReportService reportService;

    @Test
    void fullMessLifecycleEndToEnd() {
        // 1. Register customer with ₹500 advance and ₹80/tiffin
        CustomerRequest custReq = new CustomerRequest();
        custReq.setFullName("Test Customer");
        custReq.setGender(Gender.MALE);
        custReq.setCountryCode("+91");
        custReq.setMobileNumber("9999888877");
        custReq.setPricePerTiffin(new BigDecimal("80.00"));
        custReq.setAdvanceBalance(new BigDecimal("500.00"));
        custReq.setJoiningDate(LocalDate.of(2026, 3, 1));
        custReq.setStatus(CustomerStatus.ACTIVE);
        CustomerResponse customer = customerService.createCustomer(custReq);

        assertNotNull(customer.getId());
        assertTrue(customer.getCustomerCode().startsWith("MESS-"));
        assertEquals(new BigDecimal("500.00"), customer.getAdvanceBalance());

        // 2. Mark lunch & dinner attendance (3 lunch + 2 dinner = 5 tiffins)
        for (int d = 1; d <= 3; d++) {
            AttendanceMarkRequest lunch = new AttendanceMarkRequest();
            lunch.setCustomerId(customer.getId());
            lunch.setAttendanceDate(LocalDate.of(2026, 3, d));
            lunch.setMealSession(MealSession.LUNCH);
            lunch.setStatus(AttendanceStatus.PRESENT);
            attendanceService.markSingle(lunch);
        }
        for (int d = 1; d <= 2; d++) {
            AttendanceMarkRequest dinner = new AttendanceMarkRequest();
            dinner.setCustomerId(customer.getId());
            dinner.setAttendanceDate(LocalDate.of(2026, 3, d));
            dinner.setMealSession(MealSession.DINNER);
            dinner.setStatus(AttendanceStatus.PRESENT);
            attendanceService.markSingle(dinner);
        }

        // Correct day 3 lunch to ABSENT -> should log audit and reduce lunch count to 2 (total 4)
        AttendanceMarkRequest correction = new AttendanceMarkRequest();
        correction.setCustomerId(customer.getId());
        correction.setAttendanceDate(LocalDate.of(2026, 3, 3));
        correction.setMealSession(MealSession.LUNCH);
        correction.setStatus(AttendanceStatus.ABSENT);
        correction.setRemarks("Customer travelled");
        attendanceService.markSingle(correction);
        assertFalse(attendanceService.getAuditHistory().isEmpty());

        // 3. Generate March 2026 bill: 4 tiffins * 80 = 320.00
        GenerateBillsRequest genReq = new GenerateBillsRequest();
        genReq.setYear(2026);
        genReq.setMonth(3);
        List<MonthlyBillResponse> bills = billingService.generateMonthlyBills(genReq);
        MonthlyBillResponse bill = bills.stream()
            .filter(b -> b.getCustomerId().equals(customer.getId()))
            .findFirst().orElseThrow();

        assertEquals(2, bill.getTotalLunchTiffins());
        assertEquals(2, bill.getTotalDinnerTiffins());
        assertEquals(4, bill.getTotalTiffins());
        assertEquals(0, new BigDecimal("320.00").compareTo(bill.getGrossAmount()));
        assertEquals(BillStatus.DRAFT, bill.getStatus());

        // 4. WhatsApp reminder must fail before approval
        assertThrows(BusinessRuleException.class, () -> whatsappService.sendReminderForBill(bill.getId()));

        // 5. Apply ₹200 advance credit -> due becomes 120, customer advance becomes 300
        MonthlyBillResponse afterAdv = billingService.applyAdvanceCredit(bill.getId(), new BigDecimal("200.00"));
        assertEquals(0, new BigDecimal("120.00").compareTo(afterAdv.getAmountDue()));
        assertEquals(0, new BigDecimal("300.00").compareTo(customerService.getCustomer(customer.getId()).getAdvanceBalance()));

        // 6. Approve bill and send WhatsApp reminder (then verify duplicate reminder is blocked)
        MonthlyBillResponse approved = billingService.approveBill(bill.getId());
        assertEquals(BillStatus.PARTIALLY_PAID, approved.getStatus());

        var wa = whatsappService.sendReminderForBill(bill.getId());
        assertEquals(NotificationStatus.DELIVERED, wa.getStatus());
        assertThrows(BusinessRuleException.class, () -> whatsappService.sendReminderForBill(bill.getId()));

        // 7. Record partial/final cash payment of ₹120 -> bill becomes PAID
        PaymentRequest payReq = new PaymentRequest();
        payReq.setCustomerId(customer.getId());
        payReq.setMonthlyBillId(bill.getId());
        payReq.setAmount(new BigDecimal("120.00"));
        payReq.setPaymentType(PaymentType.BILL_PAYMENT);
        payReq.setPaymentMethod(PaymentMethod.UPI);
        paymentService.recordPayment(payReq);

        MonthlyBillResponse paidBill = billingService.getBillById(bill.getId());
        assertEquals(BillStatus.PAID, paidBill.getStatus());
        assertEquals(0, BigDecimal.ZERO.compareTo(paidBill.getAmountDue()));

        // 8. Updating customer's current tiffin price must NOT alter the existing historical bill
        custReq.setPricePerTiffin(new BigDecimal("100.00"));
        customerService.updateCustomer(customer.getId(), custReq);
        MonthlyBillResponse historicalBill = billingService.getBillById(bill.getId());
        assertEquals(0, new BigDecimal("80.00").compareTo(historicalBill.getPricePerTiffinSnapshot()));
        assertEquals(0, new BigDecimal("320.00").compareTo(historicalBill.getGrossAmount()));

        // 9. Verify PDF & Excel exports produce valid non-empty documents
        byte[] billPdf = pdfService.generateMonthlyBillPdf(billingService.findEntity(bill.getId()));
        assertTrue(billPdf.length > 500);

        var table = reportService.buildReport("CUSTOMER_TIFFIN", LocalDate.of(2026, 3, 15), 2026, 3, null);
        byte[] reportPdf = pdfService.generateReportPdf(table.title(), table.headers(), table.rows());
        byte[] reportExcel = excelService.generateReportExcel("Report", table.headers(), table.rows());
        assertTrue(reportPdf.length > 500);
        assertTrue(reportExcel.length > 500);
    }
}
