package com.booknest.notification.exception;

public class NotificationException extends RuntimeException {

    private NotificationException() {}

    public static class NotificationNotFoundException extends RuntimeException {
        public NotificationNotFoundException(String msg) { super(msg); }
    }
}
