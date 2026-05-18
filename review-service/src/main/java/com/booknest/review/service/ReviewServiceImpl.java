package com.booknest.review.service;

import com.booknest.review.dto.request.CreateReviewRequest;
import com.booknest.review.dto.request.UpdateReviewRequest;
import com.booknest.review.entity.Review;
import com.booknest.review.exception.ReviewException;
import com.booknest.review.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.booknest.review.client.OrderClient;
import com.booknest.review.client.BookClient;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import java.util.Map;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderClient orderClient;
    private final BookClient bookClient;

    @Override
    @Transactional
    public Review addReview(CreateReviewRequest request) {
        reviewRepository.findByBookIdAndUserId(request.getBookId(), request.getUserId())
            .ifPresent(r -> { throw new ReviewException.DuplicateReviewException(
                "You have already reviewed this book"); });

        boolean hasBought = verifyPurchase(request.getUserId(), request.getBookId());
        if (!hasBought) {
            throw new ReviewException.UnauthorizedReviewException("You can only review books you have purchased");
        }

        Review review = Review.builder()
            .bookId(request.getBookId())
            .userId(request.getUserId())
            .rating(request.getRating())
            .comment(request.getComment())
            .reviewDate(LocalDate.now())
            .verified(false)
            .build();

        Review saved = reviewRepository.save(review);
        log.info("Review added: bookId={}, userId={}", saved.getBookId(), saved.getUserId());
        updateBookRating(saved.getBookId());
        return saved;
    }

    @Override
    public List<Review> getByBook(int bookId) {
        return reviewRepository.findByBookId(bookId);
    }

    @Override
    public List<Review> getByUser(int userId) {
        return reviewRepository.findByUserId(userId);
    }

    @Override
    @Transactional
    public Review updateReview(int reviewId, UpdateReviewRequest request) {
        Review review = reviewRepository.findById(reviewId)
            .orElseThrow(() -> new ReviewException.ReviewNotFoundException(
                "Review not found: " + reviewId));
        if (request.getRating() != null) review.setRating(request.getRating());
        if (request.getComment() != null) review.setComment(request.getComment());
        review.setReviewDate(LocalDate.now());
        Review updated = reviewRepository.save(review);
        updateBookRating(updated.getBookId());
        return updated;
    }

    @Override
    @Transactional
    public void deleteReview(int reviewId) {
        if (!reviewRepository.existsById(reviewId)) {
            throw new ReviewException.ReviewNotFoundException("Review not found: " + reviewId);
        }
        Review review = reviewRepository.findById(reviewId).get();
        reviewRepository.deleteById(reviewId);
        log.info("Review deleted: {}", reviewId);
        updateBookRating(review.getBookId());
    }

    @Override
    public Double getAvgRating(int bookId) {
        Double avg = reviewRepository.avgRatingByBookId(bookId);
        return avg != null ? Math.round(avg * 10.0) / 10.0 : 0.0;
    }

    private void updateBookRating(int bookId) {
        try {
            double avg = getAvgRating(bookId);
            bookClient.updateRating(bookId, avg);
        } catch (Exception e) {
            log.error("Failed to update rating for bookId {}: {}", bookId, e.getMessage());
        }
    }

    private boolean verifyPurchase(int userId, int bookId) {
        try {
            List<Map<String, Object>> orders = orderClient.getOrdersByUser(userId);
            if (orders == null) return false;

            return orders.stream()
                .filter(order -> !"CANCELLED".equalsIgnoreCase((String) order.get("orderStatus")))
                .map(order -> (List<Map<String, Object>>) order.get("items"))
                .filter(java.util.Objects::nonNull)
                .flatMap(java.util.List::stream)
                .anyMatch(item -> {
                    Number bId = (Number) item.get("bookId");
                    return bId != null && bId.intValue() == bookId;
                });
        } catch (Exception e) {
            log.error("Failed to verify purchase with Order Service: {}", e.getMessage());
            throw new ReviewException.DependencyServiceException(
                "Unable to verify purchase history at this time. Please try again later.");
        }
    }

    @Override
    public List<Review> getAllReviews() {
        return reviewRepository.findAll();
    }

    @Override
    public Optional<Review> getReviewById(int reviewId) {
        return reviewRepository.findById(reviewId);
    }



    @Override
    @EventListener(ApplicationReadyEvent.class)
    public void syncAllRatings() {
        log.info("Syncing all book ratings...");
        reviewRepository.findAll().stream()
            .map(Review::getBookId)
            .distinct()
            .forEach(this::updateBookRating);
        log.info("All book ratings synced.");
    }
}
