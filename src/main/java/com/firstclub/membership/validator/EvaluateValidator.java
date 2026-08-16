package com.firstclub.membership.validator;

import com.firstclub.membership.exception.NotFoundException;
import com.firstclub.membership.repository.UserRepository;

public final class EvaluateValidator implements Validator<Long> {

    private final UserRepository users;

    public EvaluateValidator(UserRepository users) {
        this.users = users;
    }

    @Override
    public void validate(Long userId) {
        if (userId == null) {
            throw new NotFoundException("User not found");
        }
        users.findById(userId).orElseThrow(() -> new NotFoundException("User not found: " + userId));
    }
}
