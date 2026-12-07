package com.abnamro.smartreporting.service;

import com.abnamro.smartreporting.model.AnalysisResult;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PdfService {

    // ABN AMRO brand colours
    private static final Color ABN_GREEN  = new Color(0, 160, 130);
    private static final Color ABN_YELLOW = new Color(255, 200, 0);
    private static final Color DARK_GREY  = new Color(60, 60, 60);
    private static final Color LIGHT_GREY = new Color(245, 245, 245);

    private static final Font TITLE_FONT    = new Font(Font.HELVETICA, 22, Font.BOLD,   Color.WHITE);
    private static final Font HEADING_FONT  = new Font(Font.HELVETICA, 14, Font.BOLD,   ABN_GREEN);
    private static final Font BODY_FONT     = new Font(Font.HELVETICA, 10, Font.NORMAL, DARK_GREY);
    private static final Font BODY_BOLD     = new Font(Font.HELVETICA, 10, Font.BOLD,   DARK_GREY);
    private static final Font SMALL_FONT    = new Font(Font.HELVETICA,  8, Font.NORMAL, Color.GRAY);
    private static final Font AMOUNT_GREEN  = new Font(Font.HELVETICA, 11, Font.BOLD,   ABN_GREEN);
    private static final Font AMOUNT_RED    = new Font(Font.HELVETICA, 11, Font.BOLD,   new Color(200, 50, 50));

    private final TransactionService transactionService;

    public byte[] generateReport() {
        AnalysisResult result = transactionService.analyze();
        return buildPdf(result);
    }

    private byte[] buildPdf(AnalysisResult result) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 40, 40, 40, 60);
            PdfWriter writer = PdfWriter.getInstance(doc, baos);
            addPageEvents(writer);
            doc.open();

            addHeader(doc, result);
            doc.add(Chunk.NEWLINE);
            addFinancialSummary(doc, result);
            doc.add(Chunk.NEWLINE);
            addSpendingBreakdown(doc, result);
            doc.add(Chunk.NEWLINE);
            addAiInsights(doc, result);
            doc.add(Chunk.NEWLINE);
            addSavingsAdvice(doc, result);
            doc.add(Chunk.NEWLINE);
            addGoalProjection(doc, result);
            addFooter(doc);

            doc.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF report", e);
        }
    }

    private void addHeader(Document doc, AnalysisResult result) throws DocumentException {
        // Green header banner
        PdfPTable headerTable = new PdfPTable(1);
        headerTable.setWidthPercentage(100);

        PdfPCell headerCell = new PdfPCell();
        headerCell.setBackgroundColor(ABN_GREEN);
        headerCell.setPadding(20);
        headerCell.setBorder(Rectangle.NO_BORDER);

        Paragraph title = new Paragraph("Smart Financial Report", TITLE_FONT);
        title.setAlignment(Element.ALIGN_LEFT);

        Font subtitleFont = new Font(Font.HELVETICA, 12, Font.NORMAL, new Color(200, 240, 235));
        Paragraph subtitle = new Paragraph(
            result.getCustomerName() + "  |  " + result.getPeriod(), subtitleFont);

        headerCell.addElement(title);
        headerCell.addElement(subtitle);
        headerTable.addCell(headerCell);
        doc.add(headerTable);
    }

    private void addFinancialSummary(Document doc, AnalysisResult result) throws DocumentException {
        doc.add(sectionHeading("Financial Overview"));

        PdfPTable table = new PdfPTable(3);
        table.setWidthPercentage(100);
        table.setSpacingBefore(8);

        addSummaryCard(table, "Total Income",   result.getTotalIncome(),   AMOUNT_GREEN);
        addSummaryCard(table, "Total Expenses", result.getTotalExpenses(),  AMOUNT_RED);
        addSummaryCard(table, "Net Savings",    result.getNetSavings(),
            result.getNetSavings().compareTo(BigDecimal.ZERO) >= 0 ? AMOUNT_GREEN : AMOUNT_RED);

        doc.add(table);
    }

    private void addSummaryCard(PdfPTable table, String label, BigDecimal amount, Font amountFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(LIGHT_GREY);
        cell.setPadding(12);
        cell.setBorderColor(new Color(220, 220, 220));

        cell.addElement(new Phrase(label, SMALL_FONT));
        cell.addElement(new Phrase("€" + amount.toPlainString(), amountFont));
        table.addCell(cell);
    }

    private void addSpendingBreakdown(Document doc, AnalysisResult result) throws DocumentException {
        doc.add(sectionHeading("Spending by Category"));

        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(70);
        table.setHorizontalAlignment(Element.ALIGN_LEFT);
        table.setSpacingBefore(8);

        // Header row
        addTableHeader(table, "Category");
        addTableHeader(table, "Amount");

        boolean shade = false;
        for (Map.Entry<String, BigDecimal> entry : result.getSpendingByCategory()
                .entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .toList()) {
            Color bg = shade ? LIGHT_GREY : Color.WHITE;
            addTableRow(table, entry.getKey(), "€" + entry.getValue().setScale(2).toPlainString(), bg);
            shade = !shade;
        }

        doc.add(table);
    }

    private void addAiInsights(Document doc, AnalysisResult result) throws DocumentException {
        doc.add(sectionHeading("AI Insights"));
        addBoxedText(doc, result.getAiInsights(), ABN_GREEN);
    }

    private void addSavingsAdvice(Document doc, AnalysisResult result) throws DocumentException {
        doc.add(sectionHeading("Savings Recommendations"));
        addBoxedText(doc, result.getSavingsAdvice(), ABN_YELLOW);
    }

    private void addGoalProjection(Document doc, AnalysisResult result) throws DocumentException {
        doc.add(sectionHeading("Home Purchase Goal"));
        addBoxedText(doc, result.getGoalProjection(), new Color(100, 149, 237));
    }

    private void addFooter(Document doc) throws DocumentException {
        doc.add(Chunk.NEWLINE);
        String generated = "Generated on " +
            LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm")) +
            " by ABN AMRO Smart Reporting  |  Hackathon Demo — Not real financial advice";
        doc.add(new Paragraph(generated, SMALL_FONT));
    }

    // --- layout helpers ---

    private Paragraph sectionHeading(String text) {
        Paragraph p = new Paragraph(text, HEADING_FONT);
        p.setSpacingBefore(10);
        p.setSpacingAfter(4);
        return p;
    }

    private void addBoxedText(Document doc, String text, Color borderColor) throws DocumentException {
        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(100);
        PdfPCell cell = new PdfPCell(new Phrase(text, BODY_FONT));
        cell.setPadding(12);
        cell.setBorderColor(borderColor);
        cell.setBorderWidth(2);
        cell.setBackgroundColor(LIGHT_GREY);
        table.addCell(cell);
        doc.add(table);
    }

    private void addTableHeader(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, BODY_BOLD));
        cell.setBackgroundColor(ABN_GREEN);
        cell.setPadding(8);
        cell.getPhrase().getFont().setColor(Color.WHITE);
        table.addCell(cell);
    }

    private void addTableRow(PdfPTable table, String col1, String col2, Color bg) {
        for (String val : new String[]{col1, col2}) {
            PdfPCell cell = new PdfPCell(new Phrase(val, BODY_FONT));
            cell.setBackgroundColor(bg);
            cell.setPadding(7);
            table.addCell(cell);
        }
    }

    private void addPageEvents(PdfWriter writer) {
        writer.setPageEvent(new PdfPageEventHelper() {
            @Override
            public void onEndPage(PdfWriter w, Document d) {
                PdfContentByte cb = w.getDirectContent();
                cb.setColorFill(ABN_GREEN);
                cb.rectangle(40, 30, d.getPageSize().getWidth() - 80, 3);
                cb.fill();
            }
        });
    }
}
