package org.delcom.ifs25016springbootcashflow.adapter.repository;

import org.delcom.ifs25016springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25016springbootcashflow.domain.repository.ITransactionRepository;
import java.util.List;

public class TransactionRepository extends InMemoryRepository<Transaction> implements ITransactionRepository {

    public TransactionRepository() {
        super("Transaksi");
    }

    @Override
    protected Integer idOf(Transaction entity) {
        return entity.id();
    }

    @Override
    protected Transaction withId(Transaction entity, int id) {
        return entity.withId(id);
    }

    @Override
    public List<Transaction> findByUserId(int userId) {
        return findAll().stream().filter(t -> t.userId() == userId).toList();
    }
}
