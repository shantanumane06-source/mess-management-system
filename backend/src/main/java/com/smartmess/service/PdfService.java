package com.smartmess.service;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.smartmess.entity.MonthlyBill;
import com.smartmess.entity.Payment;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

@Service
public class PdfService {

    private final SettingService settingService;

    private static final Color PRIMARY_COLOR = new Color(30, 64, 175);
    private static final Color HEADER_BG = new Color(241, 245, 249);
    private static final Color BORDER_COLOR = new Color(203, 213, 225);

    public PdfService(SettingService settingService) {
        this.settingService = settingService;
    }

    public byte[] generateMonthlyBillPdf(MonthlyBill bill) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            addMessHeader(doc, "MONTHLY TIFFIN BILL / INVOICE");

            String monthLabel = Month.of(bill.getBillingMonth()).getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                + " " + bill.getBillingYear();

            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setSpacingBefore(10);
            infoTable.setSpacingAfter(14);

            addInfoCell(infoTable, "Bill Number: " + bill.getBillNumber());
            addInfoCell(infoTable, "Billing Period: " + monthLabel);
            addInfoCell(infoTable, "Customer Name: " + bill.getCustomer().getFullName()
                + " (" + bill.getCustomer().getCustomerCode() + ")");
            addInfoCell(infoTable, "Mobile Number: " + bill.getCustomer().getFullMobile());
            addInfoCell(infoTable, "Bill Status: " + bill.getStatus().name());
            addInfoCell(infoTable, "Generated On: " + bill.getGeneratedAt().toLocalDate());
            doc.add(infoTable);

            PdfPTable itemsTable = new PdfPTable(new float[]{4f, 1.5f, 1.5f, 2f});
            itemsTable.setWidthPercentage(100);
            addTableHeader(itemsTable, List.of("Description", "Tiffins", "Rate (Rs.)", "Total (Rs.)"));

            addBodyCell(itemsTable, "Lunch Tiffins", Element.ALIGN_LEFT);
            addBodyCell(itemsTable, String.valueOf(bill.getTotalLunchTiffins()), Element.ALIGN_RIGHT);
            addBodyCell(itemsTable, bill.getPricePerTiffinSnapshot().toPlainString(), Element.ALIGN_RIGHT);
            addBodyCell(itemsTable, bill.getPricePerTiffinSnapshot()
                .multiply(java.math.BigDecimal.valueOf(bill.getTotalLunchTiffins())).toPlainString(), Element.ALIGN_RIGHT);

            addBodyCell(itemsTable, "Dinner Tiffins", Element.ALIGN_LEFT);
            addBodyCell(itemsTable, String.valueOf(bill.getTotalDinnerTiffins()), Element.ALIGN_RIGHT);
            addBodyCell(itemsTable, bill.getPricePerTiffinSnapshot().toPlainString(), Element.ALIGN_RIGHT);
            addBodyCell(itemsTable, bill.getPricePerTiffinSnapshot()
                .multiply(java.math.BigDecimal.valueOf(bill.getTotalDinnerTiffins())).toPlainString(), Element.ALIGN_RIGHT);

            doc.add(itemsTable);

            PdfPTable summaryTable = new PdfPTable(new float[]{3f, 1.5f});
            summaryTable.setWidthPercentage(60);
            summaryTable.setHorizontalAlignment(Element.ALIGN_RIGHT);
            summaryTable.setSpacingBefore(14);

            addSummaryRow(summaryTable, "Total Tiffins Served", String.valueOf(bill.getTotalTiffins()), false);
            addSummaryRow(summaryTable, "Gross Monthly Charges", "Rs. " + bill.getGrossAmount().toPlainString(), false);
            addSummaryRow(summaryTable, "Advance Amount Applied", "- Rs. " + bill.getAdvanceApplied().toPlainString(), false);
            addSummaryRow(summaryTable, "Other Payments Received", "- Rs. " + bill.getOtherPayments().toPlainString(), false);
            addSummaryRow(summaryTable, "Remaining Amount Due", "Rs. " + bill.getAmountDue().toPlainString(), true);

            doc.add(summaryTable);

            Paragraph footer = new Paragraph(
                "\nThank you for dining with us! Please pay before the 5th of the next month.",
                FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 9, Color.DARK_GRAY));
            footer.setAlignment(Element.ALIGN_CENTER);
            footer.setSpacingBefore(25);
            doc.add(footer);

            doc.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            throw new RuntimeException("Failed to generate bill PDF: " + ex.getMessage(), ex);
        }
    }

    public byte[] generatePaymentReceiptPdf(Payment payment) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            addMessHeader(doc, "PAYMENT RECEIPT");

            PdfPTable table = new PdfPTable(new float[]{2.2f, 3.5f});
            table.setWidthPercentage(100);
            table.setSpacingBefore(12);

            addSummaryRow(table, "Receipt Number", payment.getReceiptNumber(), false);
            addSummaryRow(table, "Payment Date", String.valueOf(payment.getPaymentDate()), false);
            addSummaryRow(table, "Customer", payment.getCustomer().getFullName() + " (" + payment.getCustomer().getCustomerCode() + ")", false);
            addSummaryRow(table, "Mobile", payment.getCustomer().getFullMobile(), false);
            addSummaryRow(table, "Payment Type", payment.getPaymentType().name().replace('_', ' '), false);
            addSummaryRow(table, "Payment Method", payment.getPaymentMethod().name().replace('_', ' '), false);
            if (payment.getMonthlyBill() != null) {
                addSummaryRow(table, "Bill Number", payment.getMonthlyBill().getBillNumber(), false);
            }
            if (payment.getReferenceNumber() != null && !payment.getReferenceNumber().isBlank()) {
                addSummaryRow(table, "Reference Number", payment.getReferenceNumber(), false);
            }
            addSummaryRow(table, "Amount Paid", "Rs. " + payment.getAmount().toPlainString(), true);
            if (payment.getNotes() != null && !payment.getNotes().isBlank()) {
                addSummaryRow(table, "Notes", payment.getNotes(), false);
            }

            doc.add(table);
            doc.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            throw new RuntimeException("Failed to generate receipt PDF: " + ex.getMessage(), ex);
        }
    }

    public byte[] generateReportPdf(String reportTitle, List<String> headers, List<List<String>> rows) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(headers.size() > 6 ? PageSize.A4.rotate() : PageSize.A4, 24, 24, 28, 28);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            addMessHeader(doc, reportTitle);

            PdfPTable table = new PdfPTable(headers.size());
            table.setWidthPercentage(100);
            table.setSpacingBefore(10);
            addTableHeader(table, headers);

            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, Color.BLACK);
            for (List<String> row : rows) {
                for (String val : row) {
                    PdfPCell cell = new PdfPCell(new Phrase(val != null ? val : "", bodyFont));
                    cell.setPadding(5);
                    cell.setBorderColor(BORDER_COLOR);
                    table.addCell(cell);
                }
            }
            doc.add(table);
            doc.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            throw new RuntimeException("Failed to generate report PDF: " + ex.getMessage(), ex);
        }
    }

    private void addMessHeader(Document doc, String subtitle) throws DocumentException {
        String messName = settingService.getValue("mess.name", "Annapurna Smart Mess");
        String messAddress = settingService.getValue("mess.address", "");
        String messPhone = settingService.getValue("mess.phone", "");

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 17, PRIMARY_COLOR);
        Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, Color.DARK_GRAY);
        Font docTitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.BLACK);

        Paragraph title = new Paragraph(messName, titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        doc.add(title);

        if (!messAddress.isBlank() || !messPhone.isBlank()) {
            Paragraph meta = new Paragraph(messAddress + (messPhone.isBlank() ? "" : " | Phone: " + messPhone), subFont);
            meta.setAlignment(Element.ALIGN_CENTER);
            doc.add(meta);
        }

        Paragraph sub = new Paragraph(subtitle, docTitleFont);
        sub.setAlignment(Element.ALIGN_CENTER);
        sub.setSpacingBefore(8);
        sub.setSpacingAfter(6);
        doc.add(sub);
    }

    private void addInfoCell(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, FontFactory.getFont(FontFactory.HELVETICA, 9.5f)));
        cell.setPadding(6);
        cell.setBackgroundColor(HEADER_BG);
        cell.setBorderColor(BORDER_COLOR);
        table.addCell(cell);
    }

    private void addTableHeader(PdfPTable table, List<String> headers) {
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, headerFont));
            cell.setBackgroundColor(PRIMARY_COLOR);
            cell.setPadding(6);
            cell.setBorderColor(PRIMARY_COLOR);
            table.addCell(cell);
        }
    }

    private void addBodyCell(PdfPTable table, String text, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, FontFactory.getFont(FontFactory.HELVETICA, 9.5f)));
        cell.setPadding(6);
        cell.setHorizontalAlignment(align);
        cell.setBorderColor(BORDER_COLOR);
        table.addCell(cell);
    }

    private void addSummaryRow(PdfPTable table, String label, String value, boolean highlight) {
        Font font = FontFactory.getFont(highlight ? FontFactory.HELVETICA_BOLD : FontFactory.HELVETICA, 10,
            highlight ? PRIMARY_COLOR : Color.BLACK);
        PdfPCell c1 = new PdfPCell(new Phrase(label, font));
        c1.setPadding(6);
        c1.setBorderColor(BORDER_COLOR);
        if (highlight) c1.setBackgroundColor(HEADER_BG);

        PdfPCell c2 = new PdfPCell(new Phrase(value, font));
        c2.setPadding(6);
        c2.setHorizontalAlignment(Element.ALIGN_RIGHT);
        c2.setBorderColor(BORDER_COLOR);
        if (highlight) c2.setBackgroundColor(HEADER_BG);

        table.addCell(c1);
        table.addCell(c2);
    }
}
