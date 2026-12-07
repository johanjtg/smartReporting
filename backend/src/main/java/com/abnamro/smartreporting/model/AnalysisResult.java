package com.abnamro.smartreporting.model;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
public class AnalysisResult {
    private String customerName;
    private String period;

    private BigDecimal totalIncome;
    private BigDecimal totalExpenses;
    private BigDecimal netSavings;

    private Map<String, BigDecimal> spendingByCategory;  // "Food" -> 387.50
    private String topSpendingCategory;

    private String aiInsights;        // narrative from GPT
    private String savingsAdvice;     // personalised savings tip
    private String goalProjection;    // e.g. "home in 4.2 years"
}
