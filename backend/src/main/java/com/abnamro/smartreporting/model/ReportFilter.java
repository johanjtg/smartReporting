package com.abnamro.smartreporting.model;

import lombok.Data;

/**
 * Optional filter extracted from session questions.
 * null fields mean "no filter on that dimension".
 */
@Data
public class ReportFilter {
    private String category;   // e.g. "Groceries"
    private Integer month;     // 1-12, e.g. 11 for November
    private Integer year;      // e.g. 2024
}
