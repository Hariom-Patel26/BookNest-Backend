package com.booknest.book.dto.response;

import com.booknest.book.entity.Book;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookResponse {
    private int bookId;
    private String title;
    private String author;
    private String isbn;
    private String genre;
    private String publisher;
    private double price;
    private int stock;
    private double rating;
    private String description;
    private String coverImageUrl;
    private LocalDate publishedDate;
    private boolean featured;
    private boolean active;
    private boolean inStock;
    private Integer numberOfPages;
    private String bindingType;
    private String expectedDeliveryTime;
    private boolean codAvailable;

    public static BookResponse from(Book b) {
        return BookResponse.builder()
            .bookId(b.getBookId())
            .title(b.getTitle())
            .author(b.getAuthor())
            .isbn(b.getIsbn())
            .genre(b.getGenre())
            .publisher(b.getPublisher())
            .price(b.getPrice())
            .stock(b.getStock())
            .rating(b.getRating())
            .description(b.getDescription())
            .coverImageUrl(b.getCoverImageUrl())
            .publishedDate(b.getPublishedDate())
            .featured(b.isFeatured())
            .active(b.isActive())
            .inStock(b.isInStock())
            .numberOfPages(b.getNumberOfPages())
            .bindingType(b.getBindingType())
            .expectedDeliveryTime(b.getExpectedDeliveryTime())
            .codAvailable(b.isCodAvailable())
            .build();
    }
}
