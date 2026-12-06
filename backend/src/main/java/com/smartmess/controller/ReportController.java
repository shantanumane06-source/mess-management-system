package com.smartmess.controller;

import com.smartmess.entity.enums.CustomerStatus;
import com.smartmess.service.ExcelService;
import com.smartmess.service.PdfService;
import com.smartmess.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;
    private final PdfService pdfService;
    private final ExcelService excelService;

    public ReportController(ReportService reportService, PdfService pdfService, ExcelService excelService) {
        this.reportService = reportService;
        this.pdfService = pdfService;
        this.excelService = excelService;
    }

    @GetMapping("/{type}")
    public ResponseEntity<ReportService.ReportTable> getReport(
            @PathVariable String type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) CustomerStatus status) {
        return ResponseEntity.ok(reportService.buildReport(type, date, year, month, status));
    }

    @GetMapping("/{type}/export/pdf")
    public ResponseEntity<byte[]> exportPdf(
            @PathVariable String type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) CustomerStatus status) {
        ReportService.ReportTable table = reportService.buildReport(type, date, year, month, status);
        byte[] pdf = pdfService.generateReportPdf(table.title(), table.headers(), table.rows());
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + type.toLowerCase() + ".pdf")
            .contentType(MediaType.APPLICATION_PDF)
            .body(pdf);
    }

    @GetMapping("/{type}/export/excel")
    public ResponseEntity<byte[]> exportExcel(
            @PathVariable String type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) CustomerStatus status) {
        ReportService.ReportTable table = reportService.buildReport(type, date, year, month, status);
        byte[] xlsx = excelService.generateReportExcel(type, table.headers(), table.rows());
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + type.toLowerCase() + ".xlsx")
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .body(xlsx);
    }
}
