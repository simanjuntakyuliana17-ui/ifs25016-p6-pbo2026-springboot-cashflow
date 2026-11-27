package org.delcom.ifs25016springbootcashflow.adapter.presenter;

import org.delcom.ifs25016springbootcashflow.domain.entity.Balance;
import org.delcom.ifs25016springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25016springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25016springbootcashflow.domain.entity.TransactionTypeFilter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Format tampilan (uang, tipe, tanggal, pesan). Bukan tanggung jawab entity. */
public class FinancePresenter {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.forLanguageTag("id-ID"));

    /** 1000000 -> "Rp 1,000,000.00" */
    public String formatMoney(long amount) {
        return String.format(Locale.US, "Rp %,.2f", (double) amount);
    }

    public String typeLabel(TransactionType type) {
        return type == TransactionType.INCOME ? "Pemasukan" : "Pengeluaran";
    }

    public String filterLabel(TransactionTypeFilter filter) {
        return switch (filter) {
            case ALL -> "Semua tipe";
            case INCOME -> "Pemasukan";
            case EXPENSE -> "Pengeluaran";
        };
    }

    public String formatDate(LocalDateTime time) {
        return time == null ? "-" : DATE.format(time);
    }

    /** "[<id>] <keterangan> | Rp 1,000,000.00 | [Pemasukan]" */
    public String formatTransaction(Transaction t) {
        return "[" + t.id() + "] " + t.description() + " | " + formatMoney(t.amount())
                + " | [" + typeLabel(t.type()) + "]";
    }

    public String formatBalance(Balance balance) {
        return "Saldo: " + formatMoney(balance.balance());
    }

    public String messageAdded(Transaction t) {
        return "Transaksi ditambahkan: " + formatTransaction(t);
    }

    public String messageDeleted(int id) {
        return "Transaksi [" + id + "] dihapus";
    }

    public String messageAiSaved(int count) {
        return count + " transaksi dari AI berhasil disimpan";
    }
}
