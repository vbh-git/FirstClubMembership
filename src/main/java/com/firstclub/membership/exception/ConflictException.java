package com.firstclub.membership.exception;

public final class ConflictException extends ApiException {

    public ConflictException(String message) {
        super(409, message);
    }
}
