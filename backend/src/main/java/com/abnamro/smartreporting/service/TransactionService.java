package com.abnamro.smartreporting.service;

import com.abnamro.smartreporting.model.AnalysisResult;
import com.abnamro.smartreporting.model.Transaction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final MockDataService mockDataService;
    private final AiService aiService;

    public List<Transaction> getTransactions() {
        return mockDataService.getTransactions();
    }

    public AnalysisResult analyze() {
        List<Transaction> transactions = mockDataService.getTransactions();

        BigDecimal totalIncome = transactions.stream()
            .filter(t -> t.getAmount().compareTo(BigDecimal.ZERO) > 0)
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalExpenses = transactions.stream()
            .filter(t -> t.getAmount().compareTo(BigDecimal.ZERO) < 0
                      && !"Savings".equals(t.getCategory()))
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .abs();

        BigDecimal netSavings = totalIncome.subtract(totalExpenses);

        // Spending by category (expenses only, excluding savings transfers)
        Map<String, BigDecimal> spendingByCategory = transactions.stream()
            .filter(t -> t.getAmount().compareTo(BigDecimal.ZERO) < 0
                      && !"Savings".equals(t.getCategory())
                      && !"Income".equals(t.getCategory()))
            .collect(Collectors.groupingBy(
                Transaction::getCategory,
                Collectors.reducing(BigDecimal.ZERO,
                    t -> t.getAmount().abs(),
                    BigDecimal::add)
            ));

        String topCategory = spendingByCategory.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("N/A");

        String insights     = aiService.generateInsights(transactions, totalIncome, totalExpenses, netSavings, spendingByCategory);
        String savingsAdvice = aiService.generateSavingsAdvice(transactions, spendingByCategory, netSavings);
        String goalProjection = aiService.generateGoalProjection(netSavings);

        return AnalysisResult.builder()
            .customerName(mockDataService.getCustomerName())
            .period("September – November 2024")
            .totalIncome(totalIncome.setScale(2, RoundingMode.HALF_UP))
            .totalExpenses(totalExpenses.setScale(2, RoundingMode.HALF_UP))
            .netSavings(netSavings.setScale(2, RoundingMode.HALF_UP))
            .spendingByCategory(spendingByCategory)
            .topSpendingCategory(topCategory)
            .aiInsights(insights)
            .savingsAdvice(savingsAdvice)
            .goalProjection(goalProjection)
            .build();
    }
}
