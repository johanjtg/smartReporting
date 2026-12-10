package com.abnamro.smartreporting.service;

import com.abnamro.smartreporting.model.PaymentAlert;
import com.abnamro.smartreporting.model.Transaction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PaymentAlertsService {

    private final MockDataService mockDataService;

    public List<PaymentAlert> getAlerts() {
        List<Transaction> transactions = mockDataService.getTransactions();
        List<PaymentAlert> alerts = new ArrayList<>();

        alerts.addAll(detectDuplicates(transactions));
        alerts.addAll(detectUnusedSubscriptions(transactions));
        alerts.addAll(detectRecurring(transactions));

        return alerts;
    }

    /** Same merchant, same amount, same month → likely duplicate */
    private List<PaymentAlert> detectDuplicates(List<Transaction> txs) {
        List<PaymentAlert> alerts = new ArrayList<>();

        Map<String, List<Transaction>> grouped = txs.stream()
            .filter(t -> t.getAmount().compareTo(BigDecimal.ZERO) < 0)
            .collect(Collectors.groupingBy(t ->
                t.getMerchant() + "|" + t.getAmount() + "|" + t.getDate().getMonthValue()));

        grouped.forEach((key, list) -> {
            if (list.size() > 1) {
                Transaction t = list.get(0);
                alerts.add(PaymentAlert.builder()
                    .type(PaymentAlert.Type.DUPLICATE)
                    .icon("⚠️")
                    .title("Possible duplicate payment")
                    .description("%s charged %dx in %s".formatted(
                        t.getMerchant(), list.size(),
                        t.getDate().getMonth().toString().charAt(0)
                            + t.getDate().getMonth().toString().substring(1).toLowerCase()))
                    .amount("€%.2f each".formatted(t.getAmount().abs()))
                    .build());
            }
        });
        return alerts;
    }

    /** Subscriptions active but low-variety (single merchant appearing every month) */
    private List<PaymentAlert> detectUnusedSubscriptions(List<Transaction> txs) {
        List<PaymentAlert> alerts = new ArrayList<>();

        // Subscriptions that appear in all 3 months
        Map<String, Integer> subMonths = txs.stream()
            .filter(t -> "Subscriptions".equals(t.getCategory()))
            .collect(Collectors.groupingBy(
                t -> t.getMerchant() + "|" + t.getAmount(),
                Collectors.collectingAndThen(
                    Collectors.mapping(t -> t.getDate().getMonthValue(), Collectors.toSet()),
                    Set::size)
            ));

        // Flag Disney+ and Amazon as "worth reviewing" (demo insight)
        subMonths.forEach((key, months) -> {
            String merchant = key.split("\\|")[0];
            BigDecimal amount = new BigDecimal(key.split("\\|")[1]).abs();
            if (months >= 2 && (merchant.contains("Disney") || merchant.contains("Amazon"))) { //NOSONAR
                alerts.add(PaymentAlert.builder()
                    .type(PaymentAlert.Type.UNUSED_SUBSCRIPTION)
                    .icon("💡")
                    .title("Subscription worth reviewing")
                    .description("%s — do you still use it?".formatted(merchant))
                    .amount("€%.2f/mo".formatted(amount))
                    .build());
            }
        });
        return alerts;
    }

    /** Recurring payments — same merchant every month */
    private List<PaymentAlert> detectRecurring(List<Transaction> txs) {
        Map<String, List<Transaction>> byMerchant = txs.stream()
            .filter(t -> t.getAmount().compareTo(BigDecimal.ZERO) < 0)
            .collect(Collectors.groupingBy(Transaction::getMerchant));

        List<Transaction> recurring = byMerchant.values().stream()
            .filter(list -> {
                long distinctMonths = list.stream()
                    .map(t -> t.getDate().getMonthValue())
                    .distinct().count();
                return distinctMonths >= 2;
            })
            .map(list -> list.get(0))
            .sorted(Comparator.comparing(t -> t.getAmount().abs(), Comparator.reverseOrder()))
            .limit(6)
            .toList();

        if (!recurring.isEmpty()) {
            BigDecimal totalMonthly = recurring.stream()
                .map(t -> t.getAmount().abs())
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);

            String merchants = recurring.stream()
                .map(t -> "%s €%.0f".formatted(t.getMerchant(), t.getAmount().abs()))
                .collect(Collectors.joining(" · "));

            return List.of(PaymentAlert.builder()
                .type(PaymentAlert.Type.RECURRING)
                .icon("🔄")
                .title("Recurring payments")
                .description(merchants)
                .amount("≈€%.0f/mo total".formatted(totalMonthly))
                .build());
        }
        return List.of();
    }
}
