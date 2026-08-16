package com.firstclub.membership.validator;

import com.firstclub.membership.exception.ValidationException;

@FunctionalInterface
public interface Validator<T> {

    void validate(T input) throws ValidationException;
}
