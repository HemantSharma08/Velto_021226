package com.solecraft.exception;

public class EmailAlreadyExistsException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public EmailAlreadyExistsException() {
        super("An account with this email already exists. Please use a different email or log in.");
    }

    public EmailAlreadyExistsException(String message) {
        super(message);
    }
}