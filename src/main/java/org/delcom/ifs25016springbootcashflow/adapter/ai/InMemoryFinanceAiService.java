package org.delcom.ifs25016springbootcashflow.adapter.ai;

import org.delcom.ifs25016springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25016springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25016springbootcashflow.domain.repository.IFinanceAiService;
import java.util.List;

/** Stub deterministik untuk unit test: tanpa jaringan. */
public class InMemoryFinanceAiService implements IFinanceAiService {

    private String lastPrompt;

    @Override
    public List<AiGeneratedTransaction> generateTransactions(String prompt) {
        this.lastPrompt = prompt;
        return List.of(
                new AiGeneratedTransaction("Gaji bulanan", 5_000_000L, TransactionType.INCOME),
                new AiGeneratedTransaction("Makan siang", 25_000L, TransactionType.EXPENSE));
    }

    public String lastPrompt() {
        return lastPrompt;
    }
}
