package com.firstclub.membership.dto;

import java.util.List;

public record TierDto(long id, String code, String description, int level,
                      List<TierCriteriaDto> criteria, List<BenefitDto> benefits) {
}
