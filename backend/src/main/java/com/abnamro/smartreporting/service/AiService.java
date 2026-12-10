package com.abnamro.smartreporting.service;

import com.abnamro.smartreporting.model.ChatResponse;
import com.abnamro.smartreporting.model.Transaction;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.azure.openai.AzureOpenAiChatModel;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiService {

    private final AzureOpenAiChatModel chatModel;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String SYSTEM_PROMPT = """
        You are a proactive personal finance coach for ABN AMRO bank.
        You help retail customers understand their finances and reach their goals.
        Be concise, warm, and use specific numbers. Always respond in English. Use € for amounts.
        Never end your answer with generic phrases like "Let me know if you need help".
        """;

    /**
     * Answer a question, goal-aware, and return follow-up suggestions.
     */
    public ChatResponse chat(String question, String goal, List<Transaction> transactions) {
        String txSummary  = buildTransactionSummary(transactions);
        String goalClause = (goal != null && !goal.isBlank())
            ? "The customer's financial goal is: " + goal + ".\n" : "";

        String userContent = """
            %s
            Transaction history:
            %s

            Question: %s

            Respond in this exact JSON format (no markdown, no code block):
            {
              "answer": "your answer here",
              "followUps": ["follow-up question 1", "follow-up question 2", "follow-up question 3"]
            }

            Follow-up questions must be short (max 8 words), specific to the answer, and relevant to the goal if set.
            """.formatted(goalClause, txSummary, question);

        String raw = callModel(userContent);

        try {
            // strip accidental markdown fences
            String json = raw.replaceAll("```json|```", "").trim();
            var node = objectMapper.readTree(json);
            String answer = node.get("answer").asText();
            List<String> followUps = objectMapper.convertValue(
                node.get("followUps"),
                objectMapper.getTypeFactory().constructCollectionType(List.class, String.class)
            );
            return ChatResponse.builder().answer(answer).followUps(followUps).build();
        } catch (Exception e) {
            log.warn("Could not parse structured response, returning raw text");
            return ChatResponse.builder().answer(raw).followUps(List.of()).build();
        }
    }

    /**
     * Generate proactive insights — not asked for, surfaced automatically.
     */
    public String generateProactiveInsights(List<Transaction> transactions,
                                            BigDecimal totalIncome,
                                            BigDecimal totalExpenses,
                                            BigDecimal netSavings,
                                            Map<String, BigDecimal> spendingByCategory,
                                            String goal) {
        String categoryBreakdown = spendingByCategory.entrySet().stream()
            .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
            .map(e -> "- %s: €%.2f".formatted(e.getKey(), e.getValue()))
            .collect(Collectors.joining("\n"));

        String goalClause = (goal != null && !goal.isBlank())
            ? "Customer goal: " + goal + "\n" : "";

        String prompt = """
            %s
            Period: September – November 2024
            Monthly income: €%.2f | Monthly expenses: €%.2f | Net savings: €%.2f

            Spending by category (3 months total):
            %s

            Give exactly 3 short proactive insights the customer did NOT ask for.
            Each insight must be 1 sentence, start with an emoji, mention a specific number,
            and be relevant to the customer's goal if set.
            Format as JSON array: ["insight 1", "insight 2", "insight 3"]
            No markdown, no code block.
            """.formatted(goalClause, totalIncome, totalExpenses, netSavings, categoryBreakdown);

        String raw = callModel(prompt);
        try {
            String json = raw.replaceAll("```json|```", "").trim();
            return json; // returned as-is, frontend parses it
        } catch (Exception e) {
            return "[]";
        }
    }

    public String generateInsights(List<Transaction> transactions,
                                   BigDecimal totalIncome,
                                   BigDecimal totalExpenses,
                                   BigDecimal netSavings,
                                   Map<String, BigDecimal> spendingByCategory) {
        return generateProactiveInsights(transactions, totalIncome, totalExpenses,
            netSavings, spendingByCategory, null);
    }

    public String generateSavingsAdvice(List<Transaction> transactions,
                                        Map<String, BigDecimal> spendingByCategory,
                                        BigDecimal netSavings) {
        String categoryBreakdown = spendingByCategory.entrySet().stream()
            .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
            .map(e -> "- %s: €%.2f".formatted(e.getKey(), e.getValue()))
            .collect(Collectors.joining("\n"));

        return callModel("""
            Based on this spending, give 2-3 specific actionable savings tips with exact amounts.
            Monthly net savings: €%.2f
            Spending (3 months total):
            %s
            """.formatted(
                netSavings.divide(BigDecimal.valueOf(3), 2, java.math.RoundingMode.HALF_UP),
                categoryBreakdown));
    }

    public String generateGoalProjection(BigDecimal netSavings) {
        BigDecimal monthly = netSavings.divide(BigDecimal.valueOf(3), 2, java.math.RoundingMode.HALF_UP);
        return callModel("""
            Customer saves €%.2f/month. They need €25,000 for a house down payment in Amsterdam.
            In 2-3 sentences: how long to reach it, what monthly amount hits it in 3 years,
            and one specific change to get there faster.
            """.formatted(monthly));
    }

    // --- helpers ---

    private String buildTransactionSummary(List<Transaction> transactions) {
        return transactions.stream()
            .map(t -> "[%s] %s %s€%.2f (%s)".formatted(
                t.getDate(), t.getMerchant(),
                t.getAmount().compareTo(BigDecimal.ZERO) > 0 ? "+" : "",
                t.getAmount(), t.getCategory()))
            .collect(Collectors.joining("\n"));
    }

    private String callModel(String userContent) {
        Prompt prompt = new Prompt(List.of(
            new SystemMessage(SYSTEM_PROMPT),
            new UserMessage(userContent)
        ));
        return chatModel.call(prompt).getResult().getOutput().getText();
    }
}
