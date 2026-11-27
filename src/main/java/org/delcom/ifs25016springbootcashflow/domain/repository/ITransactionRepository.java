package org.delcom.ifs25016springbootcashflow.domain.repository;

import org.delcom.ifs25016springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import java.util.List;

public interface ITransactionRepository extends IRepository<Transaction, Integer> {
    List<Transaction> findByUserId(int userId) throws DomainException;
}
