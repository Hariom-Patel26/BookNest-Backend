package com.booknest.review.controller;

import com.booknest.review.dto.request.CreateReviewRequest;
import com.booknest.review.dto.request.UpdateReviewRequest;
import com.booknest.review.dto.response.ReviewResponse;
import com.booknest.review.exception.ReviewException;
import com.booknest.review.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping
    public ResponseEntity<ReviewResponse> addReview(
            @Valid @RequestBody CreateReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ReviewResponse.from(reviewService.addReview(request)));
    }

    @GetMapping("/book/{bookId}")
    public ResponseEntity<List<ReviewResponse>> getByBook(@PathVariable int bookId) {
        return ResponseEntity.ok(reviewService.getByBook(bookId)
            .stream().map(ReviewResponse::from).toList());
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<ReviewResponse>> getByUser(@PathVariable int userId) {
        return ResponseEntity.ok(reviewService.getByUser(userId)
            .stream().map(ReviewResponse::from).toList());
    }

    @GetMapping("/{reviewId}")
    public ResponseEntity<ReviewResponse> getById(@PathVariable int reviewId) {
        return reviewService.getReviewById(reviewId)
            .map(r -> ResponseEntity.ok(ReviewResponse.from(r)))
            .orElseThrow(() -> new ReviewException.ReviewNotFoundException(
                "Review not found: " + reviewId));
    }

    @PutMapping("/{reviewId}")
    public ResponseEntity<ReviewResponse> updateReview(
            @PathVariable int reviewId,
            @RequestBody UpdateReviewRequest request) {
        return ResponseEntity.ok(
            ReviewResponse.from(reviewService.updateReview(reviewId, request)));
    }

    @DeleteMapping("/{reviewId}")
    public ResponseEntity<Map<String,String>> deleteReview(@PathVariable int reviewId) {
        reviewService.deleteReview(reviewId);
        return ResponseEntity.ok(Map.of("message", "Review deleted"));
    }

    @GetMapping("/book/{bookId}/avg-rating")
    public ResponseEntity<Map<String,Double>> getAvgRating(@PathVariable int bookId) {
        return ResponseEntity.ok(Map.of("avgRating", reviewService.getAvgRating(bookId)));
    }

    @GetMapping
    public ResponseEntity<List<ReviewResponse>> getAllReviews() {
        return ResponseEntity.ok(reviewService.getAllReviews()
            .stream().map(ReviewResponse::from).toList());
    }

    @PostMapping("/sync-ratings")
    public ResponseEntity<Map<String,String>> syncRatings() {
        reviewService.syncAllRatings();
        return ResponseEntity.ok(Map.of("message", "All ratings synced successfully"));
    }
}
