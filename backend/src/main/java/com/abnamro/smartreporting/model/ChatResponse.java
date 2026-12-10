package com.abnamro.smartreporting.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {
    private String answer;
    private String category;        // e.g. "spending", "savings", "goal"
    private List<String> followUps; // AI-generated follow-up questions
}
