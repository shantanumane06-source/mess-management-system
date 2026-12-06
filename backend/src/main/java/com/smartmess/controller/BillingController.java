package com.smartmess.controller;

import com.smartmess.dto.billing.ApplyAdvanceRequest;
import com.smartmess.dto.billing.GenerateBillsRequest;
import com.smartmess.dto.billing.MonthlyBillResponse;
import com.smartmess.entity.MonthlyBill;
import com.smartmess.service.BillingService;
import com.smartmess.service.PdfService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/bills")
public class BillingController {

    private final BillingService billingService;
    private final PdfService pdfService;

    public BillingController(BillingService billingService, PdfService pdfService) {
        this.billingService = billingService;
        this.pdfService = pdfService;
    }

    @GetMapping
    public ResponseEntity<List<MonthlyBillResponse>> getBills(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        LocalDate now = LocalDate.now();
        int y = year != null ? year : now.getYear();
        int m = month != null ? month : now.getMonthValue();
        return ResponseEntity.ok(billingService.getBillsByPeriod(y, m));
    }

    @GetMapping("/{id}")
    public ResponseEntity<MonthlyBillResponse> getBill(@PathVariable Long id) {
        return ResponseEntity.ok(billingService.getBillById(id));
    }

    @PostMapping("/generate")
    public ResponseEntity<List<MonthlyBillResponse>> generateBills(@Valid @RequestBody GenerateBillsRequest request) {
        return ResponseEntity.ok(billingService.generateMonthlyBills(request));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<MonthlyBillResponse> approveBill(@PathVariable Long id) {
        return ResponseEntity.ok(billingService.approveBill(id));
    }

    @PostMapping("/approve-all")
    public ResponseEntity<List<MonthlyBillResponse>> approveAll(
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(billingService.approveAllDrafts(year, month));
    }

    @PostMapping("/{id}/apply-advance")
    public ResponseEntity<MonthlyBillResponse> applyAdvance(
            @PathVariable Long id,
            @RequestBody(required = false) ApplyAdvanceRequest request) {
        return ResponseEntity.ok(
            billingService.applyAdvanceCredit(id, request != null ? request.getAmount() : null));
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadBillPdf(@PathVariable Long id) {
        MonthlyBill bill = billingService.findEntity(id);
        byte[] pdf = pdfService.generateMonthlyBillPdf(bill);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + bill.getBillNumber() + ".pdf")
            .contentType(MediaType.APPLICATION_PDF)
            .body(pdf);
    }
}
