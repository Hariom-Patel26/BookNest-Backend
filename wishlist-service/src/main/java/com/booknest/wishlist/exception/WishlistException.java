package com.booknest.wishlist.exception;

public class WishlistException extends RuntimeException {

    private WishlistException() {}

    public static class WishlistNotFoundException extends RuntimeException {
        public WishlistNotFoundException(String msg) { super(msg); }
    }

    public static class BookAlreadyInWishlistException extends RuntimeException {
        public BookAlreadyInWishlistException(String msg) { super(msg); }
    }

    public static class ItemNotFoundException extends RuntimeException {
        public ItemNotFoundException(String msg) { super(msg); }
    }
}
