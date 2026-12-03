package com.rms.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public class OrderRequests {
    public record Create(
            @NotNull Long tableId,
            @NotEmpty @Valid List<Item> items
    ) {
    }

    public record Item(
            @NotNull Long menuItemId,
            @NotNull @Min(1) Integer quantity
    ) {
    }
}
