package com.foliopro.api.auth;

/** The signed-in person asked for someone else's data. Answered with 403. */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
