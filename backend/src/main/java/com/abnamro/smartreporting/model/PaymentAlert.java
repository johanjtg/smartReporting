package com.abnamro.smartreporting.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PaymentAlert {
    public enum Type { DUPLICATE, UNUSED_SUBSCRIPTION, RECURRING }

    private Type type;
    private String title;
    private String description;
    private String amount;
    private String icon;
}
