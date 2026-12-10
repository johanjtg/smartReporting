package com.abnamro.smartreporting.model;

import lombok.Data;

@Data
public class ChatRequest {
    private String question;
    private String goal;       // optional — e.g. "buy a house", "emergency fund"
    private String customerId; // optional — identifies which mock profile to use
}
