package org.delcom.ifs25016springbootcashflow.usecase;

import org.delcom.ifs25016springbootcashflow.domain.entity.Balance;
import org.delcom.ifs25016springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25016springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25016springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25016springbootcashflow.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25016springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25016springbootcashflow.domain.repository.ITransactionRepository;
import java.time.LocalDateTime;
import java.util.List;

public class FinanceUseCase {

    private final ITransactionRepository repository;

    public FinanceUseCase(ITransactionRepository repository) {
        this.repository = repository;
    }

    /** Overload untuk input form (teks): jumlah non-numerik ditolak. */
    public Transaction addTransaction(int userId, String description, String amountText,
                                      TransactionType type, String proofPath) throws DomainException {
        return addTransaction(userId, description, parseAmount(amountText), type, proofPath);
    }

    public Transaction addTransaction(int userId, String description, long amount,
                                      TransactionType type, String proofPath) throws DomainException {
        if (userId <= 0) {
            throw new ValidationException("ID pengguna tidak valid");
        }
        validate(description, amount, type);
        String proof = (proofPath == null || proofPath.isBlank()) ? null : proofPath;
        return repository.save(new Transaction(null, userId, description.trim(), amount, type,
                proof, LocalDateTime.now()));
    }

    public static void validate(String description, long amount, TransactionType type)
            throws ValidationException {
        if (description == null || description.isBlank()) {
            throw new ValidationException("Keterangan wajib diisi");
        }
        if (amount <= 0) {
            throw new ValidationException("Jumlah harus lebih dari 0");
        }
        if (type == null) {
            throw new ValidationException("Tipe transaksi wajib dipilih");
        }
    }

    public static long parseAmount(String text) throws ValidationException {
        if (text == null || text.isBlank()) {
            throw new ValidationException("Jumlah wajib diisi");
        }
        try {
            return Long.parseLong(text.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Jumlah harus berupa angka bulat");
        }
    }

    public Transaction getTransaction(Integer id) throws DomainException {
        if (id == null || id <= 0) {
            throw new ValidationException("ID transaksi tidak valid");
        }
        return repository.findById(id);
    }

    /** keyword/typeFilter/sortOption boleh null (default: semua, terbaru di atas). */
    public List<Transaction> listTransactions(int userId, String keyword,
                                              TransactionTypeFilter typeFilter,
                                              SortOption sortOption) throws DomainException {
        TransactionTypeFilter filter = typeFilter == null ? TransactionTypeFilter.ALL : typeFilter;
        SortOption sort = sortOption == null ? SortOption.NEWEST_FIRST : sortOption;
        String key = keyword == null ? "" : keyword.trim().toLowerCase();
        return repository.findByUserId(userId).stream()
                .filter(filter::matches)
                .filter(t -> key.isEmpty() || t.description().toLowerCase().contains(key))
                .sorted(sort.comparator())
                .toList();
    }

    public Balance getBalance(int userId) throws DomainException {
        List<Transaction> all = repository.findByUserId(userId);
        long income = all.stream().filter(t -> t.type() == TransactionType.INCOME)
                .mapToLong(Transaction::amount).sum();
        long expense = all.stream().filter(t -> t.type() == TransactionType.EXPENSE)
                .mapToLong(Transaction::amount).sum();
        return new Balance(all.size(), income, expense);
    }

    /** Hanya pemilik yang boleh menghapus. */
    public void deleteTransaction(int requesterId, Integer transactionId) throws DomainException {
        Transaction transaction = getTransaction(transactionId);
        if (transaction.userId() != requesterId) {
            throw new ValidationException("Transaksi ini bukan milik Anda");
        }
        repository.deleteById(transactionId);
    }
}
