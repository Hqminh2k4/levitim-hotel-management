package com.levitim.dto.stats;

import java.util.LinkedHashSet;
import java.util.Set;

public record AssociationTransaction(String transactionId, Set<String> items) {

    public AssociationTransaction {
        items = items == null ? new LinkedHashSet<>() : new LinkedHashSet<>(items);
    }
}
