package com.booknest.book.search;

import com.booknest.book.entity.Book;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.*;

import java.time.LocalDate;

/**
 * Elasticsearch document that mirrors the Book JPA entity.
 * Stored in the "books" index with a custom field mapping
 * that enables full-text search across title, author, genre,
 * publisher, ISBN and description simultaneously.
 */
@Document(indexName = "books", createIndex = false)
@Setting(settingPath = "elasticsearch/book-settings.json")
@Mapping(mappingPath = "elasticsearch/book-mappings.json")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookDocument {

    @Id
    private String id;          // String version of bookId

    @Field(type = FieldType.Text, analyzer = "english")
    private String title;

    @Field(type = FieldType.Text, analyzer = "english")
    private String author;

    @Field(type = FieldType.Keyword)
    private String isbn;

    @Field(type = FieldType.Keyword)
    private String genre;

    @Field(type = FieldType.Keyword)
    private String publisher;

    @Field(type = FieldType.Double)
    private double price;

    @Field(type = FieldType.Integer)
    private int stock;

    @Field(type = FieldType.Double)
    private double rating;

    @Field(type = FieldType.Text, analyzer = "english")
    private String description;

    @Field(type = FieldType.Keyword, index = false)
    private String coverImageUrl;

    @Field(type = FieldType.Date, format = DateFormat.date)
    private LocalDate publishedDate;

    @Field(type = FieldType.Boolean)
    private boolean featured;

    @Field(type = FieldType.Boolean)
    private boolean active;

    // ─── Factory method ──────────────────────────────────────────────────────

    public static BookDocument from(Book book) {
        return BookDocument.builder()
            .id(String.valueOf(book.getBookId()))
            .title(book.getTitle())
            .author(book.getAuthor())
            .isbn(book.getIsbn())
            .genre(book.getGenre())
            .publisher(book.getPublisher())
            .price(book.getPrice())
            .stock(book.getStock())
            .rating(book.getRating())
            .description(book.getDescription())
            .coverImageUrl(book.getCoverImageUrl())
            .publishedDate(book.getPublishedDate())
            .featured(book.isFeatured())
            .active(book.isActive())
            .build();
    }
}
