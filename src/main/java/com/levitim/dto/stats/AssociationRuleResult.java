package com.levitim.dto.stats;

public record AssociationRuleResult(
        String premise,
        String consequence,
        double support,
        double confidence,
        double lift,
        int supportCount,
        int transactionCount,
        String explanation,
        String suggestion
) {
}
