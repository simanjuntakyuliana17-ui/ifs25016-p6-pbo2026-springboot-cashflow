package org.delcom.ifs25016springbootcashflow.domain.entity;

public record Balance(int count, long income, long expense) {

    public long balance() {
        return income - expense;
    }
}
