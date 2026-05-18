package com.booknest.wishlist;

import com.booknest.wishlist.dto.request.AddBookRequest;
import com.booknest.wishlist.entity.Wishlist;
import com.booknest.wishlist.entity.WishlistItem;
import com.booknest.wishlist.exception.WishlistException;
import com.booknest.wishlist.repository.WishlistRepository;
import com.booknest.wishlist.service.WishlistServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WishlistServiceTest {

    @Mock WishlistRepository wishlistRepository;
    @InjectMocks WishlistServiceImpl wishlistService;

    private Wishlist mockWishlist;

    @BeforeEach
    void setUp() {
        mockWishlist = Wishlist.builder()
            .wishlistId(1).userId(10).books(new ArrayList<>()).build();
    }

    // ─── Get Wishlist ────────────────────────────────────────────────

    @Test
    void getWishlist_existingUser() {
        when(wishlistRepository.findByUserId(10)).thenReturn(Optional.of(mockWishlist));
        Wishlist result = wishlistService.getWishlistByUser(10);
        assertThat(result.getUserId()).isEqualTo(10);
    }

    @Test
    void getWishlist_newUser_createsWishlist() {
        when(wishlistRepository.findByUserId(99)).thenReturn(Optional.empty());
        when(wishlistRepository.save(any())).thenReturn(
            Wishlist.builder().wishlistId(2).userId(99).books(new ArrayList<>()).build());
        Wishlist result = wishlistService.getWishlistByUser(99);
        assertThat(result.getUserId()).isEqualTo(99);
    }

    // ─── Add Book ────────────────────────────────────────────────────

    @Test
    void addBook_success() {
        AddBookRequest req = AddBookRequest.builder()
            .bookId(5).bookTitle("Clean Code").bookPrice(49.99).build();
        when(wishlistRepository.findByUserId(10)).thenReturn(Optional.of(mockWishlist));
        when(wishlistRepository.save(any())).thenReturn(mockWishlist);
        Wishlist result = wishlistService.addBook(10, req);
        assertThat(result).isNotNull();
        assertThat(mockWishlist.getBooks()).hasSize(1);
    }

    @Test
    void addBook_nullPrice_defaultsToZero() {
        AddBookRequest req = AddBookRequest.builder()
            .bookId(5).bookTitle("Free Book").bookPrice(null).build();
        when(wishlistRepository.findByUserId(10)).thenReturn(Optional.of(mockWishlist));
        when(wishlistRepository.save(any())).thenReturn(mockWishlist);

        wishlistService.addBook(10, req);
        assertThat(mockWishlist.getBooks().get(0).getBookPrice()).isEqualTo(0.0);
    }

    @Test
    void addBook_duplicate_throws() {
        WishlistItem existingItem = WishlistItem.builder()
            .itemId(1).bookId(5).wishlist(mockWishlist).build();
        mockWishlist.getBooks().add(existingItem);
        AddBookRequest req = AddBookRequest.builder()
            .bookId(5).bookTitle("Clean Code").bookPrice(49.99).build();
        when(wishlistRepository.findByUserId(10)).thenReturn(Optional.of(mockWishlist));
        assertThatThrownBy(() -> wishlistService.addBook(10, req))
            .isInstanceOf(WishlistException.BookAlreadyInWishlistException.class);
    }

    // ─── Remove Book ─────────────────────────────────────────────────

    @Test
    void removeBook_success() {
        WishlistItem item = WishlistItem.builder()
            .itemId(1).bookId(5).bookTitle("Clean Code").wishlist(mockWishlist).build();
        mockWishlist.getBooks().add(item);
        when(wishlistRepository.findByUserId(10)).thenReturn(Optional.of(mockWishlist));
        when(wishlistRepository.save(any())).thenReturn(mockWishlist);
        wishlistService.removeBook(10, 5);
        assertThat(mockWishlist.getBooks()).isEmpty();
    }

    @Test
    void removeBook_notInWishlist_throws() {
        when(wishlistRepository.findByUserId(10)).thenReturn(Optional.of(mockWishlist));
        assertThatThrownBy(() -> wishlistService.removeBook(10, 99))
            .isInstanceOf(WishlistException.ItemNotFoundException.class);
    }

    // ─── Clear Wishlist ──────────────────────────────────────────────

    @Test
    void clearWishlist_success() {
        mockWishlist.getBooks().add(WishlistItem.builder().itemId(1).bookId(1).wishlist(mockWishlist).build());
        when(wishlistRepository.findByUserId(10)).thenReturn(Optional.of(mockWishlist));
        when(wishlistRepository.save(any())).thenReturn(mockWishlist);
        wishlistService.clearWishlist(10);
        assertThat(mockWishlist.getBooks()).isEmpty();
    }

    @Test
    void clearWishlist_alreadyEmpty() {
        when(wishlistRepository.findByUserId(10)).thenReturn(Optional.of(mockWishlist));
        when(wishlistRepository.save(any())).thenReturn(mockWishlist);
        wishlistService.clearWishlist(10);
        assertThat(mockWishlist.getBooks()).isEmpty();
    }

    // ─── Move To Cart ────────────────────────────────────────────────

    @Test
    void moveToCart_success() {
        WishlistItem item = WishlistItem.builder()
            .itemId(1).bookId(5).bookTitle("Clean Code").wishlist(mockWishlist).build();
        mockWishlist.getBooks().add(item);
        when(wishlistRepository.findByUserId(10)).thenReturn(Optional.of(mockWishlist));
        when(wishlistRepository.save(any())).thenReturn(mockWishlist);

        wishlistService.moveToCart(10, 5);
        assertThat(mockWishlist.getBooks()).isEmpty();
    }

    // ─── Get All Wishlists ───────────────────────────────────────────

    @Test
    void getAllWishlists_returnsList() {
        when(wishlistRepository.findAll()).thenReturn(List.of(mockWishlist));
        assertThat(wishlistService.getAllWishlists()).hasSize(1);
    }

    @Test
    void getAllWishlists_emptyList() {
        when(wishlistRepository.findAll()).thenReturn(List.of());
        assertThat(wishlistService.getAllWishlists()).isEmpty();
    }
}
