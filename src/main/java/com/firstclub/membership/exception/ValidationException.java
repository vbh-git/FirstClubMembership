package com.firstclub.membership.exception;

public final class ValidationException extends ApiException {

    public ValidationException(String message) {
        super(400, message);
    }
}
