package com.abnamro.smartreporting.service;

import com.abnamro.smartreporting.model.AnalysisResult;
import com.abnamro.smartreporting.model.ReportRequest;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PdfService {

    private static final Color ABN_GREEN  = new Color(0, 160, 130);
    private static final Color ABN_YELLOW = new Color(255, 200, 0);
    private static final Color DARK_GREY  = new Color(60, 60, 60);
    private static final Color LIGHT_GREY = new Color(245, 245, 245);
    private static final Color Q_BLUE     = new Color(230, 240, 255);
    private static final Color A_GREEN    = new Color(230, 248, 244);

    private static final Font TITLE_FONT   = new Font(Font.HELVETICA, 22, Font.BOLD,   Color.WHITE);
    private static final Font HEADING_FONT = new Font(Font.HELVETICA, 14, Font.BOLD,   ABN_GREEN);
    private static final Font BODY_FONT    = new Font(Font.HELVETICA, 10, Font.NORMAL, DARK_GREY);
    private static final Font BODY_BOLD    = new Font(Font.HELVETICA, 10, Font.BOLD,   DARK_GREY);
    private static final Font SMALL_FONT   = new Font(Font.HELVETICA,  8, Font.NORMAL, Color.GRAY);
    private static final Font LABEL_FONT   = new Font(Font.HELVETICA,  9, Font.BOLD,   new Color(80, 80, 80));
    private static final Font AMOUNT_GREEN = new Font(Font.HELVETICA, 11, Font.BOLD,   ABN_GREEN);
    private static final Font AMOUNT_RED   = new Font(Font.HELVETICA, 11, Font.BOLD,   new Color(200, 50, 50));

    private final TransactionService transactionService;
    private final AiService aiService;

    /** Legacy GET endpoint — no session context */
    public byte[] generateReport() {
        return generateReport(null);
    }

    /** POST endpoint — includes session Q&A */
    public byte[] generateReport(ReportRequest request) {
        AnalysisResult result = transactionService.analyze();
        List<ReportRequest.ConversationItem> questions =
            (request != null && request.getQuestions() != null) ? request.getQuestions() : List.of();
        return buildPdf(result, questions);
    }

    private byte[] buildPdf(AnalysisResult result, List<ReportRequest.ConversationItem> questions) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 40, 40, 40, 60);
            PdfWriter writer = PdfWriter.getInstance(doc, baos);
            addPageEvents(writer);
            doc.open();

            addHeader(doc, result);
            doc.add(Chunk.NEWLINE);

            // Session intro — only if user asked questions
            if (!questions.isEmpty()) {
                String intro = aiService.generateSessionIntro(questions);
                if (intro != null && !intro.isBlank()) {
                    addBoxedText(doc, intro, ABN_GREEN);
                    doc.add(Chunk.NEWLINE);
                }
            }

            addFinancialSummary(doc, result);
            doc.add(Chunk.NEWLINE);
            addSpendingBreakdown(doc, result);
            doc.add(Chunk.NEWLINE);
            addAiInsights(doc, result);
            doc.add(Chunk.NEWLINE);
            addSavingsAdvice(doc, result);
            doc.add(Chunk.NEWLINE);
            addGoalProjection(doc, result);

            // Q&A section — only if user asked questions
            if (!questions.isEmpty()) {
                doc.add(Chunk.NEWLINE);
                addQandA(doc, questions);
            }

            addFooter(doc);
            doc.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF report", e);
        }
    }

    private void addHeader(Document doc, AnalysisResult result) throws DocumentException {
        PdfPTable headerTable = new PdfPTable(1);
        headerTable.setWidthPercentage(100);

        PdfPCell headerCell = new PdfPCell();
        headerCell.setBackgroundColor(ABN_GREEN);
        headerCell.setPadding(20);
        headerCell.setBorder(Rectangle.NO_BORDER);

        headerCell.addElement(new Paragraph("Smart Financial Report", TITLE_FONT));
        Font subtitleFont = new Font(Font.HELVETICA, 12, Font.NORMAL, new Color(200, 240, 235));
        headerCell.addElement(new Paragraph(result.getCustomerName() + "  |  " + result.getPeriod(), subtitleFont));

        headerTable.addCell(headerCell);
        doc.add(headerTable);
    }

    private void addFinancialSummary(Document doc, AnalysisResult result) throws DocumentException {
        doc.add(sectionHeading("Financial Overview"));
        PdfPTable table = new PdfPTable(3);
        table.setWidthPercentage(100);
        table.setSpacingBefore(8);
        addSummaryCard(table, "Total Income",   result.getTotalIncome(),   AMOUNT_GREEN);
        addSummaryCard(table, "Total Expenses", result.getTotalExpenses(), AMOUNT_RED);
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
        addTableHeader(table, "Category");
        addTableHeader(table, "Amount");
        boolean shade = false;
        for (Map.Entry<String, BigDecimal> entry : result.getSpendingByCategory().entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed()).toList()) {
            addTableRow(table, entry.getKey(), "€" + entry.getValue().setScale(2).toPlainString(),
                shade ? LIGHT_GREY : Color.WHITE);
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

    private void addQandA(Document doc, List<ReportRequest.ConversationItem> questions) throws DocumentException {
        doc.add(sectionHeading("Your Questions & Answers"));

        for (int i = 0; i < questions.size(); i++) {
            ReportRequest.ConversationItem item = questions.get(i);

            // Question row
            PdfPTable qTable = new PdfPTable(1);
            qTable.setWidthPercentage(100);
            qTable.setSpacingBefore(i == 0 ? 8 : 10);

            PdfPCell qCell = new PdfPCell();
            qCell.setBackgroundColor(Q_BLUE);
            qCell.setPadding(10);
            qCell.setBorder(Rectangle.NO_BORDER);
            qCell.addElement(new Phrase("Q" + (i + 1) + ": " + item.getQ(), LABEL_FONT));
            qTable.addCell(qCell);
            doc.add(qTable);

            // Answer row
            PdfPTable aTable = new PdfPTable(1);
            aTable.setWidthPercentage(100);

            PdfPCell aCell = new PdfPCell();
            aCell.setBackgroundColor(A_GREEN);
            aCell.setPadding(10);
            aCell.setBorder(Rectangle.NO_BORDER);
            // Strip markdown bold markers for PDF
            String cleanAnswer = item.getA().replaceAll("\\*\\*(.*?)\\*\\*", "$1");
            aCell.addElement(new Phrase(cleanAnswer, BODY_FONT));
            aTable.addCell(aCell);
            doc.add(aTable);
        }
    }

    private void addFooter(Document doc) throws DocumentException {
        doc.add(Chunk.NEWLINE);
        doc.add(new Paragraph("Generated on " +
            LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm")) +
            " by ABN AMRO Smart Reporting  |  Hackathon Demo — Not real financial advice", SMALL_FONT));
    }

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
