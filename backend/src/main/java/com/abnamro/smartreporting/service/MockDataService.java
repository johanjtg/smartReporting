package com.abnamro.smartreporting.service;

import com.abnamro.smartreporting.model.Transaction;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Generates realistic synthetic transaction data for the demo.
 * No real bank data is used.
 */
@Service
public class MockDataService {

    public String getCustomerName() {
        return "Alex van der Berg";
    }

    public List<Transaction> getTransactions() {
        return List.of(
            // --- INCOME ---
            tx("2024-11-01",  3200.00, "ABN AMRO Employer", "Income",    "Monthly salary"),
            tx("2024-10-01",  3200.00, "ABN AMRO Employer", "Income",    "Monthly salary"),
            tx("2024-09-01",  3200.00, "ABN AMRO Employer", "Income",    "Monthly salary"),

            // --- HOUSING ---
            tx("2024-11-03", -1200.00, "Huur Amsterdam",    "Housing",   "Rent November"),
            tx("2024-10-03", -1200.00, "Huur Amsterdam",    "Housing",   "Rent October"),
            tx("2024-09-03", -1200.00, "Huur Amsterdam",    "Housing",   "Rent September"),
            tx("2024-11-10",  -145.00, "Eneco Energie",     "Utilities", "Energy bill"),
            tx("2024-10-10",  -138.00, "Eneco Energie",     "Utilities", "Energy bill"),

            // --- GROCERIES ---
            tx("2024-11-04",   -62.30, "Albert Heijn",      "Groceries", "Weekly groceries"),
            tx("2024-11-11",   -55.80, "Jumbo Supermarkt",  "Groceries", "Weekly groceries"),
            tx("2024-11-18",   -71.20, "Albert Heijn",      "Groceries", "Weekly groceries"),
            tx("2024-11-25",   -68.50, "Albert Heijn",      "Groceries", "Weekly groceries"),
            tx("2024-10-05",   -59.40, "Albert Heijn",      "Groceries", "Weekly groceries"),
            tx("2024-10-12",   -63.10, "Jumbo Supermarkt",  "Groceries", "Weekly groceries"),
            tx("2024-10-19",   -57.80, "Albert Heijn",      "Groceries", "Weekly groceries"),
            tx("2024-10-26",   -61.30, "Albert Heijn",      "Groceries", "Weekly groceries"),

            // --- DINING OUT ---
            tx("2024-11-07",   -18.90, "McDonald's",        "Dining",    "Lunch"),
            tx("2024-11-14",   -42.50, "Restaurant de Kas", "Dining",    "Dinner"),
            tx("2024-11-20",   -11.50, "Starbucks",         "Dining",    "Coffee"),
            tx("2024-11-23",   -28.00, "Takeaway.com",      "Dining",    "Takeaway dinner"),
            tx("2024-10-08",   -16.40, "McDonald's",        "Dining",    "Lunch"),
            tx("2024-10-15",   -38.00, "Restaurant Bord",   "Dining",    "Dinner"),
            tx("2024-10-22",   -22.50, "Takeaway.com",      "Dining",    "Takeaway dinner"),

            // --- TRANSPORT ---
            tx("2024-11-02",   -98.00, "NS Reizen",         "Transport", "Monthly OV card"),
            tx("2024-10-02",   -98.00, "NS Reizen",         "Transport", "Monthly OV card"),
            tx("2024-11-15",   -12.80, "Uber",              "Transport", "Ride"),
            tx("2024-11-19",   -14.20, "Uber",              "Transport", "Ride"),

            // --- SUBSCRIPTIONS ---
            tx("2024-11-06",   -15.99, "Netflix",           "Subscriptions", "Monthly subscription"),
            tx("2024-11-06",   -10.99, "Spotify",           "Subscriptions", "Monthly subscription"),
            tx("2024-11-06",    -9.99, "Amazon Prime",      "Subscriptions", "Monthly subscription"),
            tx("2024-11-12",   -14.99, "Disney+",           "Subscriptions", "Monthly subscription"),
            tx("2024-10-06",   -15.99, "Netflix",           "Subscriptions", "Monthly subscription"),
            tx("2024-10-06",   -10.99, "Spotify",           "Subscriptions", "Monthly subscription"),
            tx("2024-10-06",    -9.99, "Amazon Prime",      "Subscriptions", "Monthly subscription"),

            // --- HEALTH ---
            tx("2024-11-05",   -32.50, "Gym Basic-Fit",     "Health",    "Gym membership"),
            tx("2024-10-05",   -32.50, "Gym Basic-Fit",     "Health",    "Gym membership"),
            tx("2024-11-20",   -24.80, "Etos Apotheek",     "Health",    "Pharmacy"),

            // --- SHOPPING ---
            tx("2024-11-16",   -89.00, "Zara Amsterdam",    "Shopping",  "Clothing"),
            tx("2024-10-20",   -120.00,"H&M",               "Shopping",  "Clothing"),
            tx("2024-11-28",   -45.00, "Coolblue",          "Shopping",  "Electronics"),

            // --- SAVINGS (transfer to savings account) ---
            tx("2024-11-30",  -200.00, "Own Savings Account","Savings",  "Monthly savings transfer"),
            tx("2024-10-31",  -200.00, "Own Savings Account","Savings",  "Monthly savings transfer"),
            tx("2024-09-30",  -200.00, "Own Savings Account","Savings",  "Monthly savings transfer")
        );
    }

    private Transaction tx(String date, double amount, String merchant, String category, String description) {
        return Transaction.builder()
            .id(UUID.randomUUID().toString())
            .date(LocalDate.parse(date))
            .amount(BigDecimal.valueOf(amount))
            .merchant(merchant)
            .category(category)
            .description(description)
            .build();
    }
}
