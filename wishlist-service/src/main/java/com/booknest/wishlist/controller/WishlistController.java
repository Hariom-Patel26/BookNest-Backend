package com.booknest.wishlist.controller;

import com.booknest.wishlist.dto.request.AddBookRequest;
import com.booknest.wishlist.dto.response.WishlistResponse;
import com.booknest.wishlist.service.WishlistService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlistService;

    @GetMapping("/{userId}")
    public ResponseEntity<WishlistResponse> getWishlist(@PathVariable int userId) {
        return ResponseEntity.ok(
            WishlistResponse.from(wishlistService.getWishlistByUser(userId)));
    }

    @PostMapping("/{userId}/add")
    public ResponseEntity<WishlistResponse> addBook(
            @PathVariable int userId,
            @Valid @RequestBody AddBookRequest request) {
        return ResponseEntity.ok(
            WishlistResponse.from(wishlistService.addBook(userId, request)));
    }

    @DeleteMapping("/{userId}/remove/{bookId}")
    public ResponseEntity<WishlistResponse> removeBook(
            @PathVariable int userId, @PathVariable int bookId) {
        return ResponseEntity.ok(
            WishlistResponse.from(wishlistService.removeBook(userId, bookId)));
    }

    @DeleteMapping("/{userId}/clear")
    public ResponseEntity<Map<String,String>> clearWishlist(@PathVariable int userId) {
        wishlistService.clearWishlist(userId);
        return ResponseEntity.ok(Map.of("message", "Wishlist cleared"));
    }

    @PostMapping("/{userId}/move-to-cart/{bookId}")
    public ResponseEntity<Map<String,String>> moveToCart(
            @PathVariable int userId, @PathVariable int bookId) {
        wishlistService.moveToCart(userId, bookId);
        return ResponseEntity.ok(Map.of("message", "Book removed from wishlist — add to cart via cart-service"));
    }

    @GetMapping
    public ResponseEntity<List<WishlistResponse>> getAll() {
        return ResponseEntity.ok(wishlistService.getAllWishlists().stream()
            .map(WishlistResponse::from).toList());
    }
}
