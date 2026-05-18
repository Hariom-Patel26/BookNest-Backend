package com.booknest.cart.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class MysteryBoxRequest {
    @NotBlank(message = "genre is required")
    private String genre;        // "Educational" | "Romantic" | "Fiction"
}
