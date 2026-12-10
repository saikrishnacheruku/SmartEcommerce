package com.saikrishna.smartshop.order.web;

import org.springframework.http.HttpStatus;

/** Business errors with the HTTP status to return. */
public class OrderException extends RuntimeException {

    private final HttpStatus status;

    public OrderException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
