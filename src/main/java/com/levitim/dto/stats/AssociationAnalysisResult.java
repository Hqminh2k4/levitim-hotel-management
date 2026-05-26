package com.levitim.dto.stats;

import java.util.List;

public record AssociationAnalysisResult(
        String algorithm,
        int transactionCount,
        int itemCount,
        List<AssociationRuleResult> rules
) {
}
