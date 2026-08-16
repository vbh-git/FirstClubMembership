package com.firstclub.membership.validator;

import com.firstclub.membership.dto.CreateOrderRequest;
import com.firstclub.membership.exception.NotFoundException;
import com.firstclub.membership.exception.ValidationException;
import com.firstclub.membership.repository.UserRepository;

import java.math.BigDecimal;

public final class CreateOrderValidator implements Validator<CreateOrderRequest> {

    private static final BigDecimal MAX_AMOUNT = new BigDecimal("100000000");

    private final UserRepository users;

    public CreateOrderValidator(UserRepository users) {
        this.users = users;
    }

    @Override
    public void validate(CreateOrderRequest request) {
        if (request.userId() == null) {
            throw new ValidationException("userId is required");
        }
        users.findById(request.userId())
                .orElseThrow(() -> new NotFoundException("User not found: " + request.userId()));
        if (request.totalAmount() == null) {
            throw new ValidationException("totalAmount is required");
        }
        if (request.totalAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("totalAmount must be greater than zero");
        }
        if (request.totalAmount().compareTo(MAX_AMOUNT) > 0) {
            throw new ValidationException("totalAmount exceeds maximum allowed");
        }
    }
}
