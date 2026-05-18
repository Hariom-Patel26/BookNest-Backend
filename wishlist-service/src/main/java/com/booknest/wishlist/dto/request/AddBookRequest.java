package com.booknest.wishlist.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AddBookRequest {
    @NotNull private Integer bookId;
    private String bookTitle;
    private Double bookPrice;
}
