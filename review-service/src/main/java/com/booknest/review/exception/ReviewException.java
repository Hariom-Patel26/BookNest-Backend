package com.booknest.review.exception;

public class ReviewException extends RuntimeException {

    private ReviewException() {}

    public static class ReviewNotFoundException extends RuntimeException {
        public ReviewNotFoundException(String msg) { super(msg); }
    }

    public static class DuplicateReviewException extends RuntimeException {
        public DuplicateReviewException(String msg) { super(msg); }
    }

    public static class UnauthorizedReviewException extends RuntimeException {
        public UnauthorizedReviewException(String msg) { super(msg); }
    }

    public static class DependencyServiceException extends RuntimeException {
        public DependencyServiceException(String msg) { super(msg); }
    }
}
