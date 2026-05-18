package com.booknest.wishlist.controller;

import com.booknest.wishlist.dto.request.AddBookRequest;
import com.booknest.wishlist.entity.Wishlist;
import com.booknest.wishlist.service.WishlistService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(WishlistController.class)
class WishlistControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WishlistService wishlistService;

    @Autowired
    private ObjectMapper objectMapper;

    private Wishlist mockWishlist;

    @BeforeEach
    void setUp() {
        mockWishlist = Wishlist.builder().wishlistId(1).userId(10).books(new ArrayList<>()).build();
    }

    @Test
    void getWishlist_success() throws Exception {
        when(wishlistService.getWishlistByUser(10)).thenReturn(mockWishlist);
        mockMvc.perform(get("/api/v1/wishlist/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(10));
    }

    @Test
    void addBook_success() throws Exception {
        AddBookRequest req = AddBookRequest.builder().bookId(1).bookTitle("Title").build();
        when(wishlistService.addBook(anyInt(), any())).thenReturn(mockWishlist);

        mockMvc.perform(post("/api/v1/wishlist/10/add")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
    }

    @Test
    void removeBook_success() throws Exception {
        when(wishlistService.removeBook(10, 1)).thenReturn(mockWishlist);
        mockMvc.perform(delete("/api/v1/wishlist/10/remove/1"))
                .andExpect(status().isOk());
    }

    @Test
    void clearWishlist_success() throws Exception {
        mockMvc.perform(delete("/api/v1/wishlist/10/clear"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Wishlist cleared"));
    }
}
