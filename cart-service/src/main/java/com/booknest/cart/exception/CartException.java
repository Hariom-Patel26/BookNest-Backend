package com.booknest.cart.exception;

public class CartException extends RuntimeException {

    private CartException() {}

    public static class CartNotFoundException extends RuntimeException {
        public CartNotFoundException(String msg) { super(msg); }
    }

    public static class ItemNotFoundException extends RuntimeException {
        public ItemNotFoundException(String msg) { super(msg); }
    }

    public static class InvalidQuantityException extends RuntimeException {
        public InvalidQuantityException(String msg) { super(msg); }
    }
}
