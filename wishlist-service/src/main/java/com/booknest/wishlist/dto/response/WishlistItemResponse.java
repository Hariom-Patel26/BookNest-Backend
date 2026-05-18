package com.booknest.wishlist.dto.response;

import com.booknest.wishlist.entity.WishlistItem;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WishlistItemResponse {
    private int itemId;
    private int bookId;
    private String bookTitle;
    private double bookPrice;

    public static WishlistItemResponse from(WishlistItem item) {
        return WishlistItemResponse.builder()
            .itemId(item.getItemId())
            .bookId(item.getBookId())
            .bookTitle(item.getBookTitle())
            .bookPrice(item.getBookPrice())
            .build();
    }
}
