package org.delcom.ifs25016springbootcashflow.domain.entity;

public enum TransactionTypeFilter {
    ALL, INCOME, EXPENSE;

    public boolean matches(Transaction transaction) {
        return switch (this) {
            case ALL -> true;
            case INCOME -> transaction.type() == TransactionType.INCOME;
            case EXPENSE -> transaction.type() == TransactionType.EXPENSE;
        };
    }
}
