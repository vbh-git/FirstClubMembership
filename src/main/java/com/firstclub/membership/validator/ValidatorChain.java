package com.firstclub.membership.validator;

import java.util.List;

public final class ValidatorChain<T> implements Validator<T> {

    private final List<Validator<T>> validators;

    public ValidatorChain(List<Validator<T>> validators) {
        this.validators = List.copyOf(validators);
    }

    @SafeVarargs
    public static <T> ValidatorChain<T> of(Validator<T>... validators) {
        return new ValidatorChain<>(List.of(validators));
    }

    @Override
    public void validate(T input) {
        for (Validator<T> validator : validators) {
            validator.validate(input);
        }
    }
}
