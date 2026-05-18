package com.booknest.wishlist.dto.response;

import com.booknest.wishlist.entity.Wishlist;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WishlistResponse {
    private int wishlistId;
    private int userId;
    private LocalDate createdAt;
    private List<WishlistItemResponse> books;
    private int totalItems;

    public static WishlistResponse from(Wishlist w) {
        List<WishlistItemResponse> books = w.getBooks().stream()
            .map(WishlistItemResponse::from).toList();
        return WishlistResponse.builder()
            .wishlistId(w.getWishlistId())
            .userId(w.getUserId())
            .createdAt(w.getCreatedAt())
            .books(books)
            .totalItems(books.size())
            .build();
    }
}
