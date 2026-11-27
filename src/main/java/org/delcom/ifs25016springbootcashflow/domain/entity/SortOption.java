package org.delcom.ifs25016springbootcashflow.domain.entity;

import java.util.Comparator;

public enum SortOption {
    NEWEST_FIRST("Terbaru",
            Comparator.comparing(Transaction::createdAt).thenComparingInt(Transaction::sortId).reversed()),
    OLDEST_FIRST("Terlama",
            Comparator.comparing(Transaction::createdAt).thenComparingInt(Transaction::sortId)),
    AMOUNT_HIGHEST("Jumlah terbesar",
            Comparator.comparingLong(Transaction::amount).reversed()),
    AMOUNT_LOWEST("Jumlah terkecil",
            Comparator.comparingLong(Transaction::amount)),
    DESCRIPTION_AZ("Keterangan A-Z",
            Comparator.comparing((Transaction t) -> t.description().toLowerCase()));

    private final String label;
    private final Comparator<Transaction> comparator;

    SortOption(String label, Comparator<Transaction> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    public String label() {
        return label;
    }

    public Comparator<Transaction> comparator() {
        return comparator;
    }
}
