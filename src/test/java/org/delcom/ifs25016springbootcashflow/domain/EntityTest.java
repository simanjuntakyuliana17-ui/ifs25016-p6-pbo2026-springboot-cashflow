package org.delcom.ifs25016springbootcashflow.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.delcom.ifs25016springbootcashflow.domain.entity.*;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class EntityTest {

    private static Transaction tx(Integer id, String desc, long amount, TransactionType type, int minute) {
        return new Transaction(id, 1, desc, amount, type, null, LocalDateTime.of(2026, 1, 1, 10, minute));
    }

    private final Transaction a = tx(1, "Gaji", 5_000_000, TransactionType.INCOME, 0);
    private final Transaction b = tx(2, "Makan", 25_000, TransactionType.EXPENSE, 5);
    private final Transaction c = tx(null, "Bensin", 100_000, TransactionType.EXPENSE, 5);

    @Test
    void transactionSignedAmountAndIds() {
        assertEquals(5_000_000, a.signedAmount());
        assertEquals(-25_000, b.signedAmount());
        assertEquals(0, c.sortId());
        assertEquals(9, c.withId(9).sortId());
    }

    @Test
    void balance() {
        Balance bal = new Balance(2, 5_000_000, 25_000);
        assertEquals(4_975_000, bal.balance());
    }

    @Test
    void filterMatches() {
        assertTrue(TransactionTypeFilter.ALL.matches(a));
        assertTrue(TransactionTypeFilter.INCOME.matches(a));
        assertFalse(TransactionTypeFilter.INCOME.matches(b));
        assertTrue(TransactionTypeFilter.EXPENSE.matches(b));
        assertFalse(TransactionTypeFilter.EXPENSE.matches(a));
    }

    @Test
    void sortOptions() {
        List<Transaction> all = List.of(a, b, c);
        assertEquals(List.of(b, c, a), all.stream().sorted(SortOption.NEWEST_FIRST.comparator()).toList());
        assertEquals(a, all.stream().sorted(SortOption.OLDEST_FIRST.comparator()).findFirst().orElseThrow());
        assertEquals(b, all.stream().sorted(SortOption.NEWEST_FIRST.comparator()).findFirst().orElseThrow());
        assertEquals(a, all.stream().sorted(SortOption.AMOUNT_HIGHEST.comparator()).findFirst().orElseThrow());
        assertEquals(b, all.stream().sorted(SortOption.AMOUNT_LOWEST.comparator()).findFirst().orElseThrow());
        assertEquals(c, all.stream().sorted(SortOption.DESCRIPTION_AZ.comparator()).findFirst().orElseThrow());
        for (SortOption option : SortOption.values()) {
            assertFalse(option.label().isBlank());
        }
        assertEquals(5, SortOption.values().length);
    }

    @Test
    void userCopies() {
        User u = new User(null, "bob", "h", "Bob", Role.USER, null);
        assertEquals(3, u.withId(3).id());
        assertEquals("Bobby", u.withProfile("Bobby", "h2").fullName());
        assertEquals("x.png", u.withPhoto("x.png").photoPath());
        assertFalse(u.isAdmin());
        assertTrue(new User(1, "a", "h", "A", Role.ADMIN, null).isAdmin());
    }

    @Test
    void passwordHasher() {
        String hash = PasswordHasher.hash("rahasia");
        assertEquals(64, hash.length());
        assertTrue(PasswordHasher.matches("rahasia", hash));
        assertFalse(PasswordHasher.matches("salah", hash));
        assertFalse(PasswordHasher.matches("rahasia", null));
    }

    @Test
    void exceptions() {
        assertEquals("Transaksi dengan ID 7 tidak ditemukan",
                new org.delcom.ifs25016springbootcashflow.domain.exception.EntityNotFoundException("Transaksi", 7).getMessage());
        assertEquals("x", new org.delcom.ifs25016springbootcashflow.domain.exception.ValidationException("x").getMessage());
        var cause = new RuntimeException("c");
        assertSame(cause, new org.delcom.ifs25016springbootcashflow.domain.exception.DomainException("m", cause).getCause());
    }
}
