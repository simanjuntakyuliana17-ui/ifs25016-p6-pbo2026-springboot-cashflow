package org.delcom.ifs25016springbootcashflow.usecase;

import static org.junit.jupiter.api.Assertions.*;

import org.delcom.ifs25016springbootcashflow.adapter.ai.InMemoryFinanceAiService;
import org.delcom.ifs25016springbootcashflow.adapter.repository.TransactionRepository;
import org.delcom.ifs25016springbootcashflow.adapter.repository.UserRepository;
import org.delcom.ifs25016springbootcashflow.domain.entity.*;
import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25016springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25016springbootcashflow.domain.exception.ValidationException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UseCaseTest {

    UserRepository userRepo;
    TransactionRepository txRepo;
    AuthUseCase auth;
    UserUseCase userUseCase;
    FinanceUseCase finance;
    InMemoryFinanceAiService aiStub;
    FinanceAiUseCase aiUseCase;

    @BeforeEach
    void setUp() {
        userRepo = new UserRepository();
        txRepo = new TransactionRepository();
        auth = new AuthUseCase(userRepo);
        userUseCase = new UserUseCase(userRepo);
        finance = new FinanceUseCase(txRepo);
        aiStub = new InMemoryFinanceAiService();
        aiUseCase = new FinanceAiUseCase(aiStub, finance);
    }

    // ---- auth
    @Test
    void registerAndLogin() throws Exception {
        User u = auth.register(" budi ", "secret1", " Budi ");
        assertEquals("budi", u.username());
        assertEquals(Role.USER, u.role());
        assertEquals(u.id(), auth.login("budi", "secret1").id());
    }

    @Test
    void registerValidation() throws Exception {
        assertThrows(ValidationException.class, () -> auth.register("", "secret1", "B"));
        assertThrows(ValidationException.class, () -> auth.register(null, "secret1", "B"));
        assertThrows(ValidationException.class, () -> auth.register("b", "secret1", " "));
        assertThrows(ValidationException.class, () -> auth.register("b", "123", "B"));
        assertThrows(ValidationException.class, () -> auth.register("b", null, "B"));
        auth.register("b", "secret1", "B");
        assertThrows(ValidationException.class, () -> auth.register("b", "secret1", "B"));
    }

    @Test
    void loginValidation() throws Exception {
        auth.register("b", "secret1", "B");
        assertThrows(ValidationException.class, () -> auth.login("", "x"));
        assertThrows(ValidationException.class, () -> auth.login("b", ""));
        assertThrows(ValidationException.class, () -> auth.login("zzz", "secret1"));
        assertThrows(ValidationException.class, () -> auth.login("b", "salah"));
    }

    @Test
    void rootAdminSeededOnce() throws Exception {
        User first = auth.ensureRootAdmin("admin", "admin");
        assertEquals(Role.ADMIN, first.role());
        assertEquals(first.id(), auth.ensureRootAdmin("admin", "admin").id());
        assertEquals(1, userUseCase.listUsers().size());
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin("", "x"));
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin("a", null));
    }

    // ---- user
    @Test
    void userUseCase() throws Exception {
        User u = auth.register("b", "secret1", "B");
        assertEquals("B", userUseCase.getUser(u.id()).fullName());
        assertThrows(ValidationException.class, () -> userUseCase.getUser(null));
        assertThrows(ValidationException.class, () -> userUseCase.getUser(0));
        assertThrows(EntityNotFoundException.class, () -> userUseCase.getUser(99));

        String oldHash = u.passwordHash();
        assertEquals("Baru", userUseCase.updateProfile(u.id(), " Baru ", null).fullName());
        assertEquals(oldHash, userUseCase.getUser(u.id()).passwordHash());
        assertEquals(oldHash, userUseCase.updateProfile(u.id(), "Baru", "").passwordHash());
        assertNotEquals(oldHash, userUseCase.updateProfile(u.id(), "Baru", "password2").passwordHash());
        assertThrows(ValidationException.class, () -> userUseCase.updateProfile(u.id(), "Baru", "123"));
        assertThrows(ValidationException.class, () -> userUseCase.updateProfile(u.id(), " ", null));
        assertThrows(ValidationException.class, () -> userUseCase.updateProfile(u.id(), null, null));

        assertEquals("p.png", userUseCase.updatePhoto(u.id(), "p.png").photoPath());
    }

    // ---- finance
    @Test
    void addAndListWithBalance() throws Exception {
        finance.addTransaction(1, "Gaji", "5000000", TransactionType.INCOME, "");
        finance.addTransaction(1, " Makan siang ", 25_000, TransactionType.EXPENSE, "bukti.png");
        finance.addTransaction(2, "Milik lain", 1, TransactionType.EXPENSE, null);

        List<Transaction> list = finance.listTransactions(1, null, null, null);
        assertEquals(2, list.size());
        assertEquals("Makan siang", list.get(0).description()); // terbaru di atas
        assertNull(list.get(1).proofPath());
        assertEquals("bukti.png", list.get(0).proofPath());

        assertEquals(1, finance.listTransactions(1, "GAJI", TransactionTypeFilter.ALL, SortOption.OLDEST_FIRST).size());
        assertEquals(1, finance.listTransactions(1, "  ", TransactionTypeFilter.EXPENSE, null).size());
        assertEquals(0, finance.listTransactions(1, "gaji", TransactionTypeFilter.EXPENSE, null).size());

        Balance b = finance.getBalance(1);
        assertEquals(2, b.count());
        assertEquals(4_975_000, b.balance());
        assertEquals(0, finance.getBalance(99).balance());
    }

    @Test
    void addValidation() {
        assertThrows(ValidationException.class, () -> finance.addTransaction(0, "x", 1, TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(1, "", 1, TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(1, null, 1, TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(1, "x", 0, TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(1, "x", -5, TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(1, "x", 5, null, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(1, "x", "abc", TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(1, "x", "", TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(1, "x", (String) null, TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(1, "x", "-3", TransactionType.INCOME, null));
    }

    @Test
    void getAndDeleteWithOwnership() throws Exception {
        Transaction t = finance.addTransaction(1, "Gaji", 100, TransactionType.INCOME, null);
        assertEquals("Gaji", finance.getTransaction(t.id()).description());
        assertThrows(ValidationException.class, () -> finance.getTransaction(null));
        assertThrows(ValidationException.class, () -> finance.getTransaction(0));
        assertThrows(EntityNotFoundException.class, () -> finance.getTransaction(99));

        assertThrows(ValidationException.class, () -> finance.deleteTransaction(2, t.id()));
        finance.deleteTransaction(1, t.id());
        assertEquals(0, finance.getBalance(1).count());
        assertThrows(EntityNotFoundException.class, () -> finance.deleteTransaction(1, t.id()));
    }

    // ---- AI
    @Test
    void aiGenerateAndSave() throws Exception {
        List<AiGeneratedTransaction> items = aiUseCase.generateTransactions("  gajian  ");
        assertEquals("gajian", aiStub.lastPrompt());
        assertEquals(2, aiUseCase.saveGeneratedTransactions(1, items));
        assertEquals(2, finance.getBalance(1).count());
    }

    @Test
    void aiValidation() throws Exception {
        assertThrows(ValidationException.class, () -> aiUseCase.generateTransactions(" "));
        assertThrows(ValidationException.class, () -> aiUseCase.generateTransactions(null));
        assertThrows(ValidationException.class, () -> aiUseCase.saveGeneratedTransactions(1, List.of()));
        assertThrows(ValidationException.class, () -> aiUseCase.saveGeneratedTransactions(1, null));

        var bad = List.of(new AiGeneratedTransaction("ok", 10, TransactionType.INCOME),
                new AiGeneratedTransaction("", 10, TransactionType.INCOME));
        assertThrows(ValidationException.class, () -> aiUseCase.saveGeneratedTransactions(1, bad));
        assertEquals(0, finance.getBalance(1).count(), "tidak boleh tersimpan sebagian");

        var emptyAi = new FinanceAiUseCase(p -> List.of(), finance);
        assertThrows(ValidationException.class, () -> emptyAi.generateTransactions("x"));
        var nullAi = new FinanceAiUseCase(p -> null, finance);
        assertThrows(ValidationException.class, () -> nullAi.generateTransactions("x"));
    }

    @Test
    void domainExceptionIsBaseType() {
        assertThrows(DomainException.class, () -> finance.getTransaction(null));
    }
}
