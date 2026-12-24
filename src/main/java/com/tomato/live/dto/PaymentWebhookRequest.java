
package com.tomato.live.dto;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public class PaymentWebhookRequest {

    @NotBlank
    private String id;

    @NotBlank
    private String type;

    @NotNull
    @Valid
    private Data data;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Data getData() {
        return data;
    }

    public void setData(Data data) {
        this.data = data;
    }

    public static class Data {

        @NotNull
        private UUID order_id;

        @NotNull
        @PositiveOrZero
        private BigDecimal amount;

        public UUID getOrder_id() {
            return order_id;
        }

        public void setOrder_id(UUID order_id) {
            this.order_id = order_id;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }
    }
}
