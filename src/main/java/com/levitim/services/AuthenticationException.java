package com.levitim.services;

/**
 * Thrown when authentication or password reset validation fails.
 */
public class AuthenticationException extends RuntimeException {

    public AuthenticationException(String message) {
        super(message);
    }
}
