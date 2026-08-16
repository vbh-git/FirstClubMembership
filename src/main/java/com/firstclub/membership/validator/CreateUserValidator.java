package com.firstclub.membership.validator;

import com.firstclub.membership.dto.CreateUserRequest;
import com.firstclub.membership.exception.ValidationException;

import java.util.regex.Pattern;

public final class CreateUserValidator implements Validator<CreateUserRequest> {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    @Override
    public void validate(CreateUserRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new ValidationException("name is required");
        }
        if (request.name().length() > 100) {
            throw new ValidationException("name must be at most 100 characters");
        }
        if (request.email() == null || request.email().isBlank()) {
            throw new ValidationException("email is required");
        }
        if (!EMAIL.matcher(request.email()).matches()) {
            throw new ValidationException("email is invalid");
        }
        if (request.email().length() > 255) {
            throw new ValidationException("email must be at most 255 characters");
        }
        if (request.cohort() != null && request.cohort().length() > 50) {
            throw new ValidationException("cohort must be at most 50 characters");
        }
    }
}
