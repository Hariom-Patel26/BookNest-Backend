package com.booknest.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.booknest.review.client.BookClient;
import com.booknest.review.client.OrderClient;
import com.booknest.review.dto.request.CreateReviewRequest;
import com.booknest.review.dto.request.UpdateReviewRequest;
import com.booknest.review.entity.Review;
import com.booknest.review.exception.ReviewException;
import com.booknest.review.repository.ReviewRepository;
import com.booknest.review.service.ReviewServiceImpl;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

	@Mock
	ReviewRepository reviewRepository;
	@Mock
	OrderClient orderClient;
	@Mock
	BookClient bookClient;
	@InjectMocks
	ReviewServiceImpl reviewService;

	private Review mockReview;

	@BeforeEach
	void setUp() {
		mockReview = Review.builder().reviewId(1).bookId(10).userId(5).rating(4).comment("Great book!")
				.reviewDate(LocalDate.now()).verified(false).build();
	}

	// ─── Add Review ──────────────────────────────────────────────────
	@Test
	void addReview_success() {
		com.booknest.review.dto.request.CreateReviewRequest req = CreateReviewRequest.builder().bookId(10).userId(5)
				.rating(5).comment("Amazing").build();

		when(reviewRepository.findByBookIdAndUserId(10, 5)).thenReturn(Optional.empty());
		// Mock verifyPurchase (orderClient call)
		when(orderClient.getOrdersByUser(5))
				.thenReturn(List.of(Map.of("orderStatus", "CONFIRMED", "items", List.of(Map.of("bookId", 10)))));
		when(reviewRepository.save(any())).thenReturn(mockReview);
		when(reviewRepository.avgRatingByBookId(10)).thenReturn(5.0);

		Review result = reviewService.addReview(req);
		assertThat(result).isNotNull();
		verify(bookClient).updateRating(10, 5.0);
	}

	@Test
	void addReview_duplicateReview_throws() {
		com.booknest.review.dto.request.CreateReviewRequest req = CreateReviewRequest.builder().bookId(10).userId(5)
				.build();
		when(reviewRepository.findByBookIdAndUserId(10, 5)).thenReturn(Optional.of(mockReview));

		assertThatThrownBy(() -> reviewService.addReview(req))
				.isInstanceOf(ReviewException.DuplicateReviewException.class);
	}

	@Test
	void addReview_notPurchased_throws() {
		com.booknest.review.dto.request.CreateReviewRequest req = CreateReviewRequest.builder().bookId(10).userId(5)
				.build();
		when(reviewRepository.findByBookIdAndUserId(10, 5)).thenReturn(Optional.empty());
		when(orderClient.getOrdersByUser(5))
				.thenReturn(List.of(Map.of("orderStatus", "CONFIRMED", "items", List.of(Map.of("bookId", 99)))));

		assertThatThrownBy(() -> reviewService.addReview(req))
				.isInstanceOf(ReviewException.UnauthorizedReviewException.class);
	}

	@Test
	void addReview_orderServiceError_throws() {
		com.booknest.review.dto.request.CreateReviewRequest req = CreateReviewRequest.builder().bookId(10).userId(5)
				.build();
		when(reviewRepository.findByBookIdAndUserId(10, 5)).thenReturn(Optional.empty());
		when(orderClient.getOrdersByUser(5)).thenThrow(new RuntimeException("Order service down"));

		assertThatThrownBy(() -> reviewService.addReview(req))
				.isInstanceOf(ReviewException.DependencyServiceException.class);
	}

	@Test
	void addReview_nullOrders_throws() {
		com.booknest.review.dto.request.CreateReviewRequest req = CreateReviewRequest.builder().bookId(10).userId(5)
				.build();
		when(reviewRepository.findByBookIdAndUserId(10, 5)).thenReturn(Optional.empty());
		when(orderClient.getOrdersByUser(5)).thenReturn(null);

		assertThatThrownBy(() -> reviewService.addReview(req))
				.isInstanceOf(ReviewException.UnauthorizedReviewException.class);
	}

	// ─── Get Reviews ─────────────────────────────────────────────────

	@Test
	void getByUser_returnsList() {
		when(reviewRepository.findByUserId(5)).thenReturn(List.of(mockReview));
		List<Review> results = reviewService.getByUser(5);
		assertThat(results).hasSize(1);
	}

	@Test
	void getAllReviews_returnsList() {
		when(reviewRepository.findAll()).thenReturn(List.of(mockReview));
		assertThat(reviewService.getAllReviews()).hasSize(1);
	}

	@Test
	void getReviewById_found() {
		when(reviewRepository.findById(1)).thenReturn(Optional.of(mockReview));
		Optional<Review> result = reviewService.getReviewById(1);
		assertThat(result).isPresent();
		assertThat(result.get().getBookId()).isEqualTo(10);
	}

	@Test
	void getReviewById_notFound() {
		when(reviewRepository.findById(99)).thenReturn(Optional.empty());
		assertThat(reviewService.getReviewById(99)).isEmpty();
	}

	// ─── Update Review ───────────────────────────────────────────────

	@Test
	void updateReview_success() {
		UpdateReviewRequest req = UpdateReviewRequest.builder().rating(5).comment("Updated!").build();
		when(reviewRepository.findById(1)).thenReturn(Optional.of(mockReview));
		when(reviewRepository.save(any())).thenReturn(mockReview);
		when(reviewRepository.avgRatingByBookId(10)).thenReturn(5.0);

		reviewService.updateReview(1, req);
		assertThat(mockReview.getRating()).isEqualTo(5);
		assertThat(mockReview.getComment()).isEqualTo("Updated!");
	}

	@Test
	void updateReview_partialUpdate_ratingOnly() {
		UpdateReviewRequest req = UpdateReviewRequest.builder().rating(3).build();
		when(reviewRepository.findById(1)).thenReturn(Optional.of(mockReview));
		when(reviewRepository.save(any())).thenReturn(mockReview);
		when(reviewRepository.avgRatingByBookId(10)).thenReturn(3.0);

		reviewService.updateReview(1, req);
		assertThat(mockReview.getRating()).isEqualTo(3);
		assertThat(mockReview.getComment()).isEqualTo("Great book!"); // unchanged
	}

	@Test
	void updateReview_notFound_throws() {
		when(reviewRepository.findById(99)).thenReturn(Optional.empty());
		assertThatThrownBy(() -> reviewService.updateReview(99, UpdateReviewRequest.builder().rating(3).build()))
				.isInstanceOf(ReviewException.ReviewNotFoundException.class);
	}

	// ─── Delete Review ───────────────────────────────────────────────

	@Test
	void deleteReview_success() {
		when(reviewRepository.existsById(1)).thenReturn(true);
		when(reviewRepository.findById(1)).thenReturn(Optional.of(mockReview));
		when(reviewRepository.avgRatingByBookId(10)).thenReturn(0.0);

		reviewService.deleteReview(1);
		verify(reviewRepository).deleteById(1);
	}

	@Test
	void deleteReview_notFound_throws() {
		when(reviewRepository.existsById(99)).thenReturn(false);
		assertThatThrownBy(() -> reviewService.deleteReview(99))
				.isInstanceOf(ReviewException.ReviewNotFoundException.class);
	}

	// ─── Average Rating ──────────────────────────────────────────────

	@Test
	void getAvgRating_calculated() {
		when(reviewRepository.avgRatingByBookId(10)).thenReturn(4.25);
		Double avg = reviewService.getAvgRating(10);
		assertThat(avg).isEqualTo(4.3);
	}

	@Test
	void getAvgRating_noReviews_returnsZero() {
		when(reviewRepository.avgRatingByBookId(99)).thenReturn(null);
		assertThat(reviewService.getAvgRating(99)).isEqualTo(0.0);
	}

	@Test
	void getAvgRating_exactValue_noRounding() {
		when(reviewRepository.avgRatingByBookId(10)).thenReturn(4.0);
		assertThat(reviewService.getAvgRating(10)).isEqualTo(4.0);
	}

	// ─── Sync Ratings ────────────────────────────────────────────────

	@Test
	void syncAllRatings_syncsAllDistinctBookIds() {
		Review r1 = Review.builder().reviewId(1).bookId(10).build();
		Review r2 = Review.builder().reviewId(2).bookId(20).build();
		Review r3 = Review.builder().reviewId(3).bookId(10).build(); // duplicate bookId

		when(reviewRepository.findAll()).thenReturn(List.of(r1, r2, r3));
		when(reviewRepository.avgRatingByBookId(anyInt())).thenReturn(4.0);

		reviewService.syncAllRatings();

		// Should call updateRating for bookId 10 and 20 (distinct), not 3 times
		verify(bookClient, times(2)).updateRating(anyInt(), anyDouble());
	}

	@Test
	void updateReview_bookClientFailure_logsErrorButSucceeds() {
		UpdateReviewRequest req = UpdateReviewRequest.builder().rating(5).build();
		when(reviewRepository.findById(1)).thenReturn(Optional.of(mockReview));
		when(reviewRepository.save(any())).thenReturn(mockReview);
		when(reviewRepository.avgRatingByBookId(10)).thenReturn(5.0);
		// Simulate book-service being down
		doThrow(new RuntimeException("Connection error")).when(bookClient).updateRating(anyInt(), anyDouble());

		// Should not throw exception
		reviewService.updateReview(1, req);
		verify(bookClient).updateRating(10, 5.0);
	}
}
