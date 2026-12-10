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
        You are a friendly and insightful personal finance advisor for ABN AMRO bank.
        You help retail customers understand their spending habits and reach their financial goals.
        Be concise, warm, and use specific numbers from the data.
        Always respond in English. Use € for amounts.
        Never end with generic phrases like "Let me know if you need help".
        """;

    /**
     * Answer a question and return 3 follow-up suggestions.
     */
    public ChatResponse chat(String question, List<Transaction> transactions) {
        String txSummary = buildTransactionSummary(transactions);

        String userContent = """
            Transaction history:
            %s

            Question: %s

            Respond in this exact JSON (no markdown, no code block):
            {
              "answer": "your answer here",
              "followUps": ["follow-up 1", "follow-up 2", "follow-up 3"]
            }
            Follow-ups must be short (max 8 words) and specific to the answer.
            """.formatted(txSummary, question);

        String raw = callModel(userContent);
        try {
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
     * Generate a narrative summary of spending insights.
     */
    public String generateInsights(List<Transaction> transactions,
                                   BigDecimal totalIncome,
                                   BigDecimal totalExpenses,
                                   BigDecimal netSavings,
                                   Map<String, BigDecimal> spendingByCategory) {

        String categoryBreakdown = spendingByCategory.entrySet().stream()
            .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
            .map(e -> "- %s: €%.2f".formatted(e.getKey(), e.getValue()))
            .collect(Collectors.joining("\n"));

        String prompt = """
            Analyse the following financial summary and write 3-4 sentences of key insights.
            Focus on spending patterns, unusual items, and positive behaviours.

            Period: September – November 2024
            Total income: €%.2f
            Total expenses: €%.2f
            Net savings: €%.2f

            Spending by category:
            %s
            """.formatted(totalIncome, totalExpenses, netSavings, categoryBreakdown);

        return callModel(prompt);
    }

    /**
     * Generate personalised savings advice.
     */
    public String generateSavingsAdvice(List<Transaction> transactions,
                                        Map<String, BigDecimal> spendingByCategory,
                                        BigDecimal netSavings) {
        String categoryBreakdown = spendingByCategory.entrySet().stream()
            .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
            .map(e -> "- %s: €%.2f".formatted(e.getKey(), e.getValue()))
            .collect(Collectors.joining("\n"));

        String prompt = """
            Based on this customer's spending, give 2-3 specific, actionable savings tips.
            Be friendly and constructive. Mention specific amounts they could save.

            Current net savings per month: €%.2f

            Spending by category (3 months total):
            %s
            """.formatted(netSavings.divide(BigDecimal.valueOf(3), 2, java.math.RoundingMode.HALF_UP), categoryBreakdown);

        return callModel(prompt);
    }

    /**
     * Project how long until the customer can reach a home purchase goal.
     */
    public String generateGoalProjection(BigDecimal netSavings) {
        BigDecimal monthlySavings = netSavings.divide(BigDecimal.valueOf(3), 2, java.math.RoundingMode.HALF_UP);

        String prompt = """
            A customer saves approximately €%.2f per month.
            Assume they need €25,000 for a house down payment in Amsterdam.

            Calculate and explain in 2-3 sentences:
            1. How long until they reach €25,000 at current rate
            2. What monthly savings amount would reach it in 3 years
            3. One specific change that could help them get there faster
            """.formatted(monthlySavings);

        return callModel(prompt);
    }

    /**
     * Generate a short session intro (2 sentences max) based on what the user asked.
     */
    public String generateSessionIntro(List<com.abnamro.smartreporting.model.ReportRequest.ConversationItem> questions) {
        if (questions == null || questions.isEmpty()) return null;

        String topics = questions.stream()
            .map(item -> "- " + item.getQ())
            .collect(Collectors.joining("\n"));

        return callModel("""
            A customer asked these questions during their financial review session:
            %s

            Write exactly 2 sentences summarising what they focused on.
            Be specific, use plain language, no fluff.
            """.formatted(topics));
    }

    // --- helpers ---

    private String buildTransactionSummary(List<Transaction> transactions) {
        return transactions.stream()
            .map(t -> "[%s] %s %s€%.2f (%s)".formatted(
                t.getDate(),
                t.getMerchant(),
                t.getAmount().compareTo(BigDecimal.ZERO) > 0 ? "+" : "",
                t.getAmount(),
                t.getCategory()))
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
