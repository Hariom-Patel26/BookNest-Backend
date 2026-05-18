package com.booknest.cart.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.booknest.cart.dto.request.AddItemRequestDTO;
import com.booknest.cart.dto.request.MysteryBoxRequest;
import com.booknest.cart.dto.request.UpdateQuantityRequestDTO;
import com.booknest.cart.dto.response.CartResponseDTO;
import com.booknest.cart.service.CartService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping("/{userId}")
    public ResponseEntity<CartResponseDTO> getCart(@PathVariable int userId) {
        return ResponseEntity.ok(CartResponseDTO.from(cartService.getCartByUser(userId)));
    }

    @PostMapping("/{userId}/add")
    public ResponseEntity<CartResponseDTO> addItem(
            @PathVariable int userId,
            @Valid @RequestBody AddItemRequestDTO request) {
        return ResponseEntity.ok(CartResponseDTO.from(cartService.addItem(userId, request)));
    }

    @DeleteMapping("/{userId}/remove/{itemId}")
    public ResponseEntity<CartResponseDTO> removeItem(
            @PathVariable int userId,
            @PathVariable int itemId) {
        return ResponseEntity.ok(CartResponseDTO.from(cartService.removeItem(userId, itemId)));
    }

    @PutMapping("/{userId}/update/{itemId}")
    public ResponseEntity<CartResponseDTO> updateQuantity(
            @PathVariable int userId,
            @PathVariable int itemId,
            @Valid @RequestBody UpdateQuantityRequestDTO request) {
        return ResponseEntity.ok(
            CartResponseDTO.from(cartService.updateQuantity(userId, itemId, request.getQuantity())));
    }

    @DeleteMapping("/{userId}/clear")
    public ResponseEntity<Map<String,String>> clearCart(@PathVariable int userId) {
        cartService.clearCart(userId);
        return ResponseEntity.ok(Map.of("message", "Cart cleared"));
    }

    @GetMapping("/{userId}/total")
    public ResponseEntity<Map<String,Double>> getTotal(@PathVariable int userId) {
        return ResponseEntity.ok(Map.of("total", cartService.cartTotal(userId)));
    }

    @GetMapping
    public ResponseEntity<List<CartResponseDTO>> getAllCarts() {
        return ResponseEntity.ok(cartService.getAllCarts().stream()
            .map(CartResponseDTO::from).toList());
    }
    @PostMapping("/{userId}/mystery-box")
    public ResponseEntity<CartResponseDTO> addMysteryBox(
            @PathVariable Integer userId,
            @Valid @RequestBody MysteryBoxRequest req) {
        return ResponseEntity.ok(CartResponseDTO.from(cartService.addMysteryBox(userId, req.getGenre())));
    }
}
