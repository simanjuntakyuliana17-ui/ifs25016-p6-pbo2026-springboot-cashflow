package org.delcom.ifs25016springbootcashflow.domain.entity;

import java.time.LocalDateTime;

public record Transaction(Integer id, int userId, String description, long amount,
                          TransactionType type, String proofPath, LocalDateTime createdAt) {

    public Transaction withId(int newId) {
        return new Transaction(newId, userId, description, amount, type, proofPath, createdAt);
    }

    /** Pemasukan bernilai positif, pengeluaran bernilai negatif. */
    public long signedAmount() {
        return type == TransactionType.INCOME ? amount : -amount;
    }

    /** Dipakai comparator agar urutan stabil untuk transaksi dengan waktu yang sama. */
    public int sortId() {
        return id == null ? 0 : id;
    }
}
