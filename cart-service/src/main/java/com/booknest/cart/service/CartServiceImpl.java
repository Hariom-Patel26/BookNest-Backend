package com.booknest.cart.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.booknest.cart.client.BookClient;
import com.booknest.cart.dto.BookDto;
import com.booknest.cart.dto.request.AddItemRequestDTO;
import com.booknest.cart.entity.Cart;
import com.booknest.cart.entity.CartItem;
import com.booknest.cart.entity.ItemType;
import com.booknest.cart.exception.CartException;
import com.booknest.cart.repository.CartItemRepository;
import com.booknest.cart.repository.CartRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final BookClient bookClient;

    @Override
    public Cart getCartByUser(int userId) {
        return cartRepository.findByUserId(userId)
            .orElseGet(() -> {
                Cart newCart = Cart.builder().userId(userId).items(new ArrayList<>()).build();
                return cartRepository.save(newCart);
            });
    }

    @Override
    @Transactional
    public Cart addItem(int userId, AddItemRequestDTO request) {
        Cart cart = getCartByUser(userId);

        Optional<CartItem> existing = cartItemRepository
            .findByCartCartIdAndBookIdAndItemType(cart.getCartId(), request.getBookId(), ItemType.BOOK);

        if (existing.isPresent()) {
            CartItem item = existing.get();
            item.setQuantity(item.getQuantity() + request.getQuantity());
            cartItemRepository.save(item);
        } else {
            CartItem newItem = CartItem.builder()
                .bookId(request.getBookId())
                .bookTitle(request.getBookTitle())
                .price(request.getPrice())
                .quantity(request.getQuantity())
                .cart(cart)
                .build();
            cart.getItems().add(newItem);
        }

        Cart saved = cartRepository.save(cart);
        log.info("Item added to cart for userId={}", userId);
        return saved;
    }

    @Override
    @Transactional
    public Cart removeItem(int userId, int itemId) {
        Cart cart = getCartByUser(userId);
        CartItem item = cartItemRepository.findById(itemId)
            .orElseThrow(() -> new CartException.ItemNotFoundException("Cart item not found: " + itemId));
        cart.getItems().remove(item);
        cartItemRepository.delete(item);
        return cartRepository.save(cart);
    }

    @Override
    @Transactional
    public Cart updateQuantity(int userId, int itemId, int quantity) {
        if (quantity < 1) throw new CartException.InvalidQuantityException("Quantity must be at least 1");
        Cart cart = getCartByUser(userId);
        CartItem item = cartItemRepository.findById(itemId)
            .orElseThrow(() -> new CartException.ItemNotFoundException("Cart item not found: " + itemId));
        item.setQuantity(quantity);
        cartItemRepository.save(item);
        return cartRepository.findById(cart.getCartId()).orElse(cart);
    }

    @Override
    @Transactional
    public void clearCart(int userId) {
        Cart cart = getCartByUser(userId);
        cart.getItems().clear();
        cartRepository.save(cart);
        log.info("Cart cleared for userId={}", userId);
    }

    @Override
    public double cartTotal(int userId) {
        return getCartByUser(userId).getTotalPrice();
    }

    @Override
    public List<Cart> getAllCarts() {
        return cartRepository.findAll();
    }

    private static final double MYSTERY_BOX_PRICE = 899.00;
    private static final int    MYSTERY_BOX_SIZE  = 3;

    @Override
    @Transactional
    public Cart addMysteryBox(Integer userId, String genre) {
        Cart cart = getCartByUser(userId);

        Optional<CartItem> existing = cartItemRepository
            .findByCartCartIdAndBoxGenreAndItemType(cart.getCartId(), genre, ItemType.MYSTERY_BOX);

        if (existing.isPresent()) {
            CartItem item = existing.get();
            item.setQuantity(item.getQuantity() + 1);
            cartItemRepository.save(item);
            log.info("Incremented quantity for {} Mystery Box in cart for userId={}", genre, userId);
        } else {
            List<BookDto> picks = bookClient.getRandomByGenre(genre, MYSTERY_BOX_SIZE);

            if (picks == null || picks.size() < MYSTERY_BOX_SIZE) {
                throw new IllegalStateException(
                    "Could not build a " + genre + " Mystery Box — not enough stock.");
            }

            CartItem box = CartItem.builder()
                .itemType(ItemType.MYSTERY_BOX)
                .boxGenre(genre)
                .bookTitle(capitalize(genre) + " Mystery Box")
                .bookId(picks.get(0).getBookId())
                .price(MYSTERY_BOX_PRICE)
                .quantity(1)
                .boxBookIds(picks.stream()
                                .map(BookDto::getBookId)
                                .toList())
                .cart(cart)
                .build();

            cart.getItems().add(box);
            log.info("Added new {} Mystery Box to cart for userId={}", genre, userId);
        }

        return cartRepository.save(cart);
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase();
    }
}
