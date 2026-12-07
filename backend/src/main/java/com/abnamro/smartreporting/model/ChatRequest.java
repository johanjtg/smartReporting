package com.abnamro.smartreporting.model;

import lombok.Data;

@Data
public class ChatRequest {
    private String question;
    private String customerId; // optional — identifies which mock profile to use
}
