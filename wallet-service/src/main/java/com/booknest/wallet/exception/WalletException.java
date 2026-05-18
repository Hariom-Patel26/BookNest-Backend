package com.booknest.wallet.exception;

public class WalletException extends RuntimeException {

    private WalletException() {}

    public static class WalletNotFoundException extends RuntimeException {
        public WalletNotFoundException(String msg) { super(msg); }
    }

    public static class InsufficientBalanceException extends RuntimeException {
        public InsufficientBalanceException(String msg) { super(msg); }
    }

    public static class WalletAlreadyExistsException extends RuntimeException {
        public WalletAlreadyExistsException(String msg) { super(msg); }
    }

    public static class InvalidAmountException extends RuntimeException {
        public InvalidAmountException(String msg) { super(msg); }
    }
}
