package com.booknest.review.repository;

import com.booknest.review.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Integer> {

    List<Review> findByBookId(int bookId);

    List<Review> findByUserId(int userId);

    Optional<Review> findByBookIdAndUserId(int bookId, int userId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.bookId = :bookId")
    Double avgRatingByBookId(@Param("bookId") int bookId);

    @Query("SELECT COUNT(r) FROM Review r WHERE r.bookId = :bookId")
    int countByBookId(@Param("bookId") int bookId);

    List<Review> findByRating(int rating);

    void deleteByReviewId(int reviewId);
}
