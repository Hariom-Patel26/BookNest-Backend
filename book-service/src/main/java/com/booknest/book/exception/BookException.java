package com.booknest.book.exception;

public class BookException extends RuntimeException {

    private BookException() {}

    public static class BookNotFoundException extends RuntimeException {
        public BookNotFoundException(String msg) { super(msg); }
    }

    public static class DuplicateIsbnException extends RuntimeException {
        public DuplicateIsbnException(String msg) { super(msg); }
    }

    public static class InsufficientStockException extends RuntimeException {
        public InsufficientStockException(String msg) { super(msg); }
    }
}
