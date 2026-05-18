package com.booknest.cart.dto.response;

import com.booknest.cart.entity.Cart;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CartResponseDTO {
    private int cartId;
    private int userId;
    private List<CartItemResponseDTO> items;
    private double totalPrice;
    private int itemCount;

    public static CartResponseDTO from(Cart cart) {
        List<CartItemResponseDTO> items = cart.getItems().stream()
            .map(CartItemResponseDTO::from).toList();
        return CartResponseDTO.builder()
            .cartId(cart.getCartId())
            .userId(cart.getUserId())
            .items(items)
            .totalPrice(cart.getTotalPrice())
            .itemCount(items.size())
            .build();
    }
}
