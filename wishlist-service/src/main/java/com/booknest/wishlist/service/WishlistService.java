package com.booknest.wishlist.service;

import com.booknest.wishlist.dto.request.AddBookRequest;
import com.booknest.wishlist.entity.Wishlist;

import java.util.List;

public interface WishlistService {
    Wishlist getWishlistByUser(int userId);
    Wishlist addBook(int userId, AddBookRequest request);
    Wishlist removeBook(int userId, int bookId);
    void clearWishlist(int userId);
    void moveToCart(int userId, int bookId);
    List<Wishlist> getAllWishlists();
}
