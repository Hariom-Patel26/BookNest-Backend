package com.booknest.book.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateBookRequest {
    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Author is required")
    private String author;

    private String isbn;
    private String genre;
    private String publisher;

    @DecimalMin(value = "0.0", inclusive = false)
    private double price;

    @Min(0)
    private int stock;

    private String description;
    private String coverImageUrl;
    private LocalDate publishedDate;
    private boolean featured;
    private Integer numberOfPages;
    private String bindingType;
    @Builder.Default
    private boolean codAvailable = true;
}
