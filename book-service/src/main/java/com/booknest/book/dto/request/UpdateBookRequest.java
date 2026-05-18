package com.booknest.book.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateBookRequest {
    private String title;
    private String author;
    private String genre;
    private String publisher;
    private Double price;
    private String description;
    private String coverImageUrl;
    private LocalDate publishedDate;
    private String isbn;
    private Integer stock;
    private Boolean featured;
    private Boolean active;
    private Integer numberOfPages;
    private String bindingType;
    private Boolean codAvailable;
}
