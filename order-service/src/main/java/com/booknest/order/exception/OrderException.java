package com.booknest.order.exception;

public class OrderException extends RuntimeException {

    public OrderException(String msg) {
        super(msg);
    }

    public static class OrderNotFoundException extends OrderException {
        public OrderNotFoundException(String msg) { super(msg); }
    }

    public static class InvalidStatusException extends OrderException {
        public InvalidStatusException(String msg) { super(msg); }
    }

    public static class PaymentFailedException extends OrderException {
        public PaymentFailedException(String msg) { super(msg); }
    }

    public static class OrderCancellationException extends OrderException {
        public OrderCancellationException(String msg) { super(msg); }
    }

    public static class PaymentVerificationException extends OrderException {
        public PaymentVerificationException(String msg) { super(msg); }
    }
}
