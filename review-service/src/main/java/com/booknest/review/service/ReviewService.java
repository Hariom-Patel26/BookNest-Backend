package com.booknest.review.service;

import com.booknest.review.dto.request.CreateReviewRequest;
import com.booknest.review.dto.request.UpdateReviewRequest;
import com.booknest.review.entity.Review;

import java.util.List;
import java.util.Optional;

public interface ReviewService {
    Review addReview(CreateReviewRequest request);
    List<Review> getByBook(int bookId);
    List<Review> getByUser(int userId);
    Review updateReview(int reviewId, UpdateReviewRequest request);
    void deleteReview(int reviewId);
    Double getAvgRating(int bookId);
    List<Review> getAllReviews();
    Optional<Review> getReviewById(int reviewId);
    void syncAllRatings();
}
