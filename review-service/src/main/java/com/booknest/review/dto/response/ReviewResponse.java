package com.booknest.review.dto.response;

import com.booknest.review.entity.Review;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewResponse {
    private int reviewId;
    private int bookId;
    private int userId;
    private int rating;
    private String comment;
    private LocalDate reviewDate;
    private boolean verified;

    public static ReviewResponse from(Review r) {
        return ReviewResponse.builder()
            .reviewId(r.getReviewId())
            .bookId(r.getBookId())
            .userId(r.getUserId())
            .rating(r.getRating())
            .comment(r.getComment())
            .reviewDate(r.getReviewDate())
            .verified(r.isVerified())
            .build();
    }
}
