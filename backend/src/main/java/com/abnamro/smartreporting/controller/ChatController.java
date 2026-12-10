package com.abnamro.smartreporting.controller;

import com.abnamro.smartreporting.model.ChatRequest;
import com.abnamro.smartreporting.model.ChatResponse;
import com.abnamro.smartreporting.service.AiService;
import com.abnamro.smartreporting.service.MockDataService;
import com.abnamro.smartreporting.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ChatController {

    private final AiService aiService;
    private final MockDataService mockDataService;
    private final TransactionService transactionService;

    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        ChatResponse response = aiService.chat(
            request.getQuestion(),
            request.getGoal(),
            mockDataService.getTransactions()
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/insights")
    public ResponseEntity<String> proactiveInsights(@RequestParam(required = false) String goal) {
        var result = transactionService.analyze();
        String insights = aiService.generateProactiveInsights(
            mockDataService.getTransactions(),
            result.getTotalIncome(),
            result.getTotalExpenses(),
            result.getNetSavings(),
            result.getSpendingByCategory(),
            goal
        );
        return ResponseEntity.ok(insights);
    }
}
