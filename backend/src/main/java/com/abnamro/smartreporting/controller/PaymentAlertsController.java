package com.abnamro.smartreporting.controller;

import com.abnamro.smartreporting.model.PaymentAlert;
import com.abnamro.smartreporting.service.PaymentAlertsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentAlertsController {

    private final PaymentAlertsService paymentAlertsService;

    @GetMapping("/alerts")
    public ResponseEntity<List<PaymentAlert>> alerts() {
        return ResponseEntity.ok(paymentAlertsService.getAlerts());
    }
}
