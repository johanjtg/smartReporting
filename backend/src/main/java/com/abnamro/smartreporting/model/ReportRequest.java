package com.abnamro.smartreporting.model;

import lombok.Data;
import java.util.List;

@Data
public class ReportRequest {

    private List<ConversationItem> questions;

    @Data
    public static class ConversationItem {
        private String q;
        private String a;
    }
}
