package com.abnamro.smartreporting.controller;

import com.abnamro.smartreporting.model.ChatRequest;
import com.abnamro.smartreporting.model.ChatResponse;
import com.abnamro.smartreporting.service.AiService;
import com.abnamro.smartreporting.service.MockDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final AiService aiService;
    private final MockDataService mockDataService;

    @PostMapping
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        String answer = aiService.chat(request.getQuestion(), mockDataService.getTransactions());
        return ResponseEntity.ok(ChatResponse.builder()
            .answer(answer)
            .build());
    }
}
