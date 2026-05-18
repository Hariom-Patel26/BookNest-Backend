package com.booknest.wishlist.service;

import com.booknest.wishlist.dto.request.AddBookRequest;
import com.booknest.wishlist.entity.Wishlist;
import com.booknest.wishlist.entity.WishlistItem;
import com.booknest.wishlist.exception.WishlistException;
import com.booknest.wishlist.repository.WishlistRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class WishlistServiceImpl implements WishlistService {

    private final WishlistRepository wishlistRepository;

    @Override
    public Wishlist getWishlistByUser(int userId) {
        return wishlistRepository.findByUserId(userId)
            .orElseGet(() -> {
                Wishlist newList = Wishlist.builder()
                    .userId(userId).createdAt(LocalDate.now()).books(new ArrayList<>()).build();
                return wishlistRepository.save(newList);
            });
    }

    @Override
    @Transactional
    public Wishlist addBook(int userId, AddBookRequest request) {
        Wishlist wishlist = getWishlistByUser(userId);

        boolean alreadyAdded = wishlist.getBooks().stream()
            .anyMatch(item -> item.getBookId() == request.getBookId());
        if (alreadyAdded) {
            throw new WishlistException.BookAlreadyInWishlistException(
                "Book already in wishlist: bookId=" + request.getBookId());
        }

        WishlistItem item = WishlistItem.builder()
            .bookId(request.getBookId())
            .bookTitle(request.getBookTitle())
            .bookPrice(request.getBookPrice() != null ? request.getBookPrice() : 0.0)
            .wishlist(wishlist)
            .build();

        wishlist.getBooks().add(item);
        Wishlist saved = wishlistRepository.save(wishlist);
        log.info("Book {} added to wishlist for userId={}", request.getBookId(), userId);
        return saved;
    }

    @Override
    @Transactional
    public Wishlist removeBook(int userId, int bookId) {
        Wishlist wishlist = getWishlistByUser(userId);

        WishlistItem toRemove = wishlist.getBooks().stream()
            .filter(item -> item.getBookId() == bookId)
            .findFirst()
            .orElseThrow(() -> new WishlistException.ItemNotFoundException(
                "Book not in wishlist: bookId=" + bookId));

        wishlist.getBooks().remove(toRemove);
        Wishlist saved = wishlistRepository.save(wishlist);
        log.info("Book {} removed from wishlist for userId={}", bookId, userId);
        return saved;
    }

    @Override
    @Transactional
    public void clearWishlist(int userId) {
        Wishlist wishlist = getWishlistByUser(userId);
        wishlist.getBooks().clear();
        wishlistRepository.save(wishlist);
        log.info("Wishlist cleared for userId={}", userId);
    }

    @Override
    @Transactional
    public void moveToCart(int userId, int bookId) {
        // Removes from wishlist; the caller (web layer / frontend) calls cart-service to add
        
        Wishlist wishlist = getWishlistByUser(userId);
        wishlist.getBooks().removeIf(item -> item.getBookId() == bookId);
        wishlistRepository.save(wishlist);
        
        log.info("Book {} moved to cart intent for userId={}", bookId, userId);
    }

    @Override
    public List<Wishlist> getAllWishlists() {
        return wishlistRepository.findAll();
    }
}
