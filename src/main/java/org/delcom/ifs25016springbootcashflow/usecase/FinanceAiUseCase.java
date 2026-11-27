package org.delcom.ifs25016springbootcashflow.usecase;

import org.delcom.ifs25016springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25016springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25016springbootcashflow.domain.repository.IFinanceAiService;
import java.util.List;

public class FinanceAiUseCase {

    private final IFinanceAiService aiService;
    private final FinanceUseCase financeUseCase;

    public FinanceAiUseCase(IFinanceAiService aiService, FinanceUseCase financeUseCase) {
        this.aiService = aiService;
        this.financeUseCase = financeUseCase;
    }

    public List<AiGeneratedTransaction> generateTransactions(String prompt) throws DomainException {
        if (prompt == null || prompt.isBlank()) {
            throw new ValidationException("Prompt wajib diisi");
        }
        List<AiGeneratedTransaction> items = aiService.generateTransactions(prompt.trim());
        if (items == null || items.isEmpty()) {
            throw new ValidationException("AI tidak menghasilkan transaksi");
        }
        return items;
    }

    /** Validasi semua item dulu supaya tidak tersimpan sebagian. */
    public int saveGeneratedTransactions(int userId, List<AiGeneratedTransaction> items)
            throws DomainException {
        if (items == null || items.isEmpty()) {
            throw new ValidationException("Tidak ada transaksi untuk disimpan");
        }
        for (AiGeneratedTransaction item : items) {
            FinanceUseCase.validate(item.description(), item.amount(), item.type());
        }
        for (AiGeneratedTransaction item : items) {
            financeUseCase.addTransaction(userId, item.description(), item.amount(), item.type(), null);
        }
        return items.size();
    }
}
