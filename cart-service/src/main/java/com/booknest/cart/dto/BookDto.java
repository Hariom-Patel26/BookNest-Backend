package com.booknest.cart.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * Minimal projection of a Book — just what cart-service needs to assemble
 * a mystery box. Extra fields from book-service are ignored.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class BookDto {
    private Integer bookId;
    private String  title;
    private String  author;
    private String  genre;
    private Double  price;
    private Integer stock;
    private String  coverImageUrl;
}
