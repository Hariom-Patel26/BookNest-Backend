package com.booknest.cart.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AddItemRequestDTO {
    @NotNull
    private Integer bookId;

    @NotNull
    private String bookTitle;

    @NotNull
    private Double price;

    @Min(1)
    private int quantity;
}
