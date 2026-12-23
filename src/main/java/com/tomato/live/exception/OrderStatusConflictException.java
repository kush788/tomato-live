package com.tomato.live.exception;

public class OrderStatusConflictException extends RuntimeException {

    public OrderStatusConflictException(String message) {
        super(message);
    }
}