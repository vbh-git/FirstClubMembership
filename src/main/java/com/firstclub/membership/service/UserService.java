package com.firstclub.membership.service;

import com.firstclub.membership.dto.CreateUserRequest;
import com.firstclub.membership.dto.UserDto;
import com.firstclub.membership.entity.User;
import com.firstclub.membership.exception.ConflictException;
import com.firstclub.membership.exception.NotFoundException;
import com.firstclub.membership.infra.DataAccessException;
import com.firstclub.membership.infra.TransactionTemplate;
import com.firstclub.membership.repository.UserRepository;
import com.firstclub.membership.validator.CreateUserValidator;

public final class UserService {

    private final UserRepository users;
    private final CreateUserValidator validator;
    private final TransactionTemplate tx;

    public UserService(UserRepository users, CreateUserValidator validator, TransactionTemplate tx) {
        this.users = users;
        this.validator = validator;
        this.tx = tx;
    }

    public UserDto create(CreateUserRequest request) {
        validator.validate(request);
        try {
            return tx.execute(() -> {
                Long id = users.insert(request.name().trim(), request.email().trim(), request.cohort())
                        .orElseThrow(() -> new IllegalStateException("Failed to create user"));
                return toDto(users.findById(id).orElseThrow());
            });
        } catch (DataAccessException e) {
            if (e.isDuplicateKey()) {
                throw new ConflictException("Email already registered: " + request.email());
            }
            throw e;
        }
    }

    public UserDto get(long userId) {
        return tx.execute(() -> toDto(users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found: " + userId))));
    }

    public User requireUser(long userId) {
        return tx.execute(() -> users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found: " + userId)));
    }

    private UserDto toDto(User user) {
        return new UserDto(user.id(), user.name(), user.email(), user.cohort(), user.createdAt());
    }
}
