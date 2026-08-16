package com.firstclub.membership.exception;

public final class ForbiddenException extends ApiException {

    public ForbiddenException(String message) {
        super(403, message);
    }
}
