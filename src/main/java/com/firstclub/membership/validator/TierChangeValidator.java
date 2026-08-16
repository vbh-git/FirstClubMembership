package com.firstclub.membership.validator;

import com.firstclub.membership.dto.TierChangeRequest;
import com.firstclub.membership.exception.NotFoundException;
import com.firstclub.membership.exception.ValidationException;
import com.firstclub.membership.repository.TierRepository;

public final class TierChangeValidator implements Validator<TierChangeRequest> {

    private final TierRepository tiers;

    public TierChangeValidator(TierRepository tiers) {
        this.tiers = tiers;
    }

    @Override
    public void validate(TierChangeRequest request) {
        if (request.tierId() == null) {
            throw new ValidationException("tierId is required");
        }
        tiers.findById(request.tierId())
                .orElseThrow(() -> new NotFoundException("Tier not found: " + request.tierId()));
    }
}
