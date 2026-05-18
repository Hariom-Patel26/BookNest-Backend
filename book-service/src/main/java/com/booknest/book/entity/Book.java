package com.booknest.book.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "books")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int bookId;

    @NotBlank(message = "Title is required")
    @Column(nullable = false)
    private String title;

    @NotBlank(message = "Author is required")
    private String author;

    @Column(unique = true)
    private String isbn;

    private String genre;

    private String publisher;

    @DecimalMin(value = "0.0", inclusive = false, message = "Price must be positive")
    private double price;

    @Min(value = 0, message = "Stock cannot be negative")
    private int stock;

    @DecimalMin("0.0") @DecimalMax("5.0")
    @Builder.Default
    private double rating = 0.0;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String coverImageUrl;

    private LocalDate publishedDate;

    @Builder.Default
    private boolean featured = false;

    @Builder.Default
    private boolean active = true;

    private Integer numberOfPages;

    private String bindingType; // e.g., Hardcover, Paperback

    private String expectedDeliveryTime; // e.g., 2-3 Days

    @Builder.Default
    private boolean codAvailable = true;

    // ─── Helpers ────────────────────────────────────────────────────────────

    public boolean isInStock() {
        return this.stock > 0;
    }
}
