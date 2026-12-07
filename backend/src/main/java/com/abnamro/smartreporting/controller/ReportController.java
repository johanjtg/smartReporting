package com.abnamro.smartreporting.controller;

import com.abnamro.smartreporting.model.AnalysisResult;
import com.abnamro.smartreporting.service.PdfService;
import com.abnamro.smartreporting.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReportController {

    private final PdfService pdfService;
    private final TransactionService transactionService;

    @GetMapping("/report")
    public ResponseEntity<byte[]> downloadReport() {
        byte[] pdf = pdfService.generateReport();
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"smart-report.pdf\"")
            .contentType(MediaType.APPLICATION_PDF)
            .body(pdf);
    }

    @GetMapping("/analyze")
    public ResponseEntity<AnalysisResult> analyze() {
        return ResponseEntity.ok(transactionService.analyze());
    }

    @GetMapping("/transactions")
    public ResponseEntity<List<?>> transactions() {
        return ResponseEntity.ok(transactionService.getTransactions());
    }
}
