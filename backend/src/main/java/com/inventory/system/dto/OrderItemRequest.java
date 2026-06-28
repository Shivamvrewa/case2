package com.inventory.system.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class OrderItemRequest {

    @NotNull(message = "Finished Good ID is mandatory")
    private Long finishedGoodId;

    @NotNull(message = "Quantity is mandatory")
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity;

    public OrderItemRequest() {
    }

    public OrderItemRequest(Long finishedGoodId, Integer quantity) {
        this.finishedGoodId = finishedGoodId;
        this.quantity = quantity;
    }

    public Long getFinishedGoodId() {
        return finishedGoodId;
    }

    public void setFinishedGoodId(Long finishedGoodId) {
        this.finishedGoodId = finishedGoodId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
