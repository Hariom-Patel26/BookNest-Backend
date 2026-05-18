package com.booknest.cart.service;

import com.booknest.cart.dto.request.AddItemRequestDTO;
import com.booknest.cart.entity.Cart;

import java.util.List;

public interface CartService {
    Cart getCartByUser(int userId);
    Cart addItem(int userId, AddItemRequestDTO request);
    Cart removeItem(int userId, int itemId);
    Cart updateQuantity(int userId, int itemId, int quantity);
    void clearCart(int userId);
    double cartTotal(int userId);
    List<Cart> getAllCarts();
    Cart addMysteryBox(Integer userId, String genre);
}
