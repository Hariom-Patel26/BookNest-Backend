package com.booknest.cart.controller;

import com.booknest.cart.dto.request.AddItemRequestDTO;
import com.booknest.cart.dto.request.UpdateQuantityRequestDTO;
import com.booknest.cart.entity.Cart;
import com.booknest.cart.service.CartService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CartController.class)
class CartControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CartService cartService;

    @Autowired
    private ObjectMapper objectMapper;

    private Cart mockCart;

    @BeforeEach
    void setUp() {
        mockCart = Cart.builder().cartId(1).userId(10).items(new ArrayList<>()).build();
    }

    @Test
    void getCart_success() throws Exception {
        when(cartService.getCartByUser(10)).thenReturn(mockCart);
        mockMvc.perform(get("/api/v1/cart/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(10));
    }

    @Test
    void addItem_success() throws Exception {
        AddItemRequestDTO req = AddItemRequestDTO.builder()
                .bookId(1).bookTitle("Title").price(10.0).quantity(1).build();
        when(cartService.addItem(anyInt(), any())).thenReturn(mockCart);

        mockMvc.perform(post("/api/v1/cart/10/add")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
    }

    @Test
    void removeItem_success() throws Exception {
        when(cartService.removeItem(10, 1)).thenReturn(mockCart);
        mockMvc.perform(delete("/api/v1/cart/10/remove/1"))
                .andExpect(status().isOk());
    }

    @Test
    void updateQuantity_success() throws Exception {
        UpdateQuantityRequestDTO req = new UpdateQuantityRequestDTO(5);
        when(cartService.updateQuantity(anyInt(), anyInt(), anyInt())).thenReturn(mockCart);

        mockMvc.perform(put("/api/v1/cart/10/update/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
    }

    @Test
    void clearCart_success() throws Exception {
        mockMvc.perform(delete("/api/v1/cart/10/clear"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Cart cleared"));
    }

    @Test
    void getTotal_success() throws Exception {
        when(cartService.cartTotal(10)).thenReturn(150.0);
        mockMvc.perform(get("/api/v1/cart/10/total"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(150.0));
    }

    @Test
    void getAllCarts_success() throws Exception {
        when(cartService.getAllCarts()).thenReturn(List.of(mockCart));
        mockMvc.perform(get("/api/v1/cart"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(10));
    }
}
