package com.booknest.review.controller;

import com.booknest.review.dto.request.CreateReviewRequest;
import com.booknest.review.entity.Review;
import com.booknest.review.service.ReviewService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ReviewController.class)
class ReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ReviewService reviewService;

    @Autowired
    private ObjectMapper objectMapper;

    private Review mockReview;

    @BeforeEach
    void setUp() {
        mockReview = Review.builder()
                .reviewId(1).bookId(10).userId(5)
                .rating(4).comment("Good").reviewDate(LocalDate.now()).build();
    }

    @Test
    void addReview_success() throws Exception {
        CreateReviewRequest req = CreateReviewRequest.builder()
                .bookId(10).userId(5).rating(4).comment("Good").build();
        when(reviewService.addReview(any())).thenReturn(mockReview);

        mockMvc.perform(post("/api/v1/reviews")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(4));
    }

    @Test
    void getByBook_success() throws Exception {
        when(reviewService.getByBook(10)).thenReturn(List.of(mockReview));
        mockMvc.perform(get("/api/v1/reviews/book/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bookId").value(10));
    }

    @Test
    void getById_success() throws Exception {
        when(reviewService.getReviewById(1)).thenReturn(Optional.of(mockReview));
        mockMvc.perform(get("/api/v1/reviews/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewId").value(1));
    }

    @Test
    void deleteReview_success() throws Exception {
        mockMvc.perform(delete("/api/v1/reviews/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Review deleted"));
    }

    @Test
    void getAvgRating_success() throws Exception {
        when(reviewService.getAvgRating(10)).thenReturn(4.5);
        mockMvc.perform(get("/api/v1/reviews/book/10/avg-rating"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avgRating").value(4.5));
    }

    @Test
    void getById_notFound_returns404() throws Exception {
        when(reviewService.getReviewById(99)).thenReturn(Optional.empty());
        mockMvc.perform(get("/api/v1/reviews/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getByUser_success() throws Exception {
        when(reviewService.getByUser(5)).thenReturn(List.of(mockReview));
        mockMvc.perform(get("/api/v1/reviews/user/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(5));
    }

    @Test
    void getByUser_emptyList() throws Exception {
        when(reviewService.getByUser(99)).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/reviews/user/99"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void getAllReviews_success() throws Exception {
        when(reviewService.getAllReviews()).thenReturn(List.of(mockReview));
        mockMvc.perform(get("/api/v1/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reviewId").value(1));
    }

    @Test
    void syncRatings_success() throws Exception {
        mockMvc.perform(post("/api/v1/reviews/sync-ratings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("All ratings synced successfully"));
    }
}

