package com.smartmess.controller;

import com.smartmess.dto.payment.CustomerOutstandingDto;
import com.smartmess.dto.payment.PaymentRequest;
import com.smartmess.dto.payment.PaymentResponse;
import com.smartmess.entity.Payment;
import com.smartmess.service.PaymentService;
import com.smartmess.service.PdfService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final PdfService pdfService;

    public PaymentController(PaymentService paymentService, PdfService pdfService) {
        this.paymentService = paymentService;
        this.pdfService = pdfService;
    }

    @GetMapping
    public ResponseEntity<List<PaymentResponse>> listPayments() {
        return ResponseEntity.ok(paymentService.getAllPayments());
    }

    @GetMapping("/summary")
    public ResponseEntity<Map<String, BigDecimal>> getSummary() {
        return ResponseEntity.ok(paymentService.getPaymentSummary());
    }

    @GetMapping("/outstandings")
    public ResponseEntity<List<CustomerOutstandingDto>> getOutstandings() {
        return ResponseEntity.ok(paymentService.getCustomerOutstandings());
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> recordPayment(@Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.recordPayment(request));
    }

    @GetMapping("/{id}/receipt-pdf")
    public ResponseEntity<byte[]> downloadReceiptPdf(@PathVariable Long id) {
        Payment payment = paymentService.findEntity(id);
        byte[] pdf = pdfService.generatePaymentReceiptPdf(payment);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + payment.getReceiptNumber() + ".pdf")
            .contentType(MediaType.APPLICATION_PDF)
            .body(pdf);
    }
}
