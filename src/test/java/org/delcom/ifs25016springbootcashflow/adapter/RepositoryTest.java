package org.delcom.ifs25016springbootcashflow.adapter;

import static org.junit.jupiter.api.Assertions.*;

import org.delcom.ifs25016springbootcashflow.adapter.repository.*;
import org.delcom.ifs25016springbootcashflow.domain.entity.*;
import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25016springbootcashflow.domain.exception.EntityNotFoundException;
import java.time.LocalDateTime;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class RepositoryTest {

    DataSource ds;
    JdbcUserRepository users;
    JdbcTransactionRepository txs;

    @BeforeEach
    void setUp() {
        ds = new DriverManagerDataSource("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        SchemaInitializer.initialize(ds);
        users = new JdbcUserRepository(ds);
        txs = new JdbcTransactionRepository(ds);
    }

    private User newUser(String name) throws DomainException {
        return users.save(new User(null, name, "hash", "Nama " + name, Role.USER, null));
    }

    private Transaction tx(int userId, String desc, long amount, TransactionType type, int minute) {
        return new Transaction(null, userId, desc, amount, type, null, LocalDateTime.of(2026, 1, 1, 10, minute));
    }

    // ---------------- JDBC users
    @Test
    void jdbcUserCrud() throws Exception {
        User saved = newUser("bob");
        assertNotNull(saved.id());
        assertEquals("bob", users.findById(saved.id()).username());
        assertEquals(saved.id(), users.findByUsername("bob").orElseThrow().id());
        assertTrue(users.findByUsername("none").isEmpty());

        users.save(saved.withProfile("Baru", "h2").withPhoto("p.png"));
        User updated = users.findById(saved.id());
        assertEquals("Baru", updated.fullName());
        assertEquals("p.png", updated.photoPath());
        assertEquals(1, users.findAll().size());

        assertThrows(EntityNotFoundException.class, () -> users.findById(999));
        assertThrows(EntityNotFoundException.class, () -> users.save(saved.withId(999)));
        assertThrows(DomainException.class, () -> newUser("bob")); // username UNIQUE
        users.deleteById(saved.id());
        assertThrows(EntityNotFoundException.class, () -> users.deleteById(saved.id()));
    }

    // ---------------- JDBC transactions
    @Test
    void jdbcTransactionCrudAndOrder() throws Exception {
        User u = newUser("a");
        User other = newUser("b");
        Transaction first = txs.save(tx(u.id(), "pertama", 100, TransactionType.INCOME, 0));
        Transaction second = txs.save(tx(u.id(), "kedua", 50, TransactionType.EXPENSE, 5));
        txs.save(tx(other.id(), "lain", 1, TransactionType.EXPENSE, 9));

        assertEquals(second.id(), txs.findByUserId(u.id()).get(0).id()); // created_at DESC
        assertEquals(2, txs.findByUserId(u.id()).size());
        assertEquals(3, txs.findAll().size());
        assertEquals("pertama", txs.findById(first.id()).description());
        assertNull(txs.findById(first.id()).proofPath());

        txs.save(new Transaction(first.id(), u.id(), "diubah", 200, TransactionType.EXPENSE, "b.png", first.createdAt()));
        Transaction changed = txs.findById(first.id());
        assertEquals("diubah", changed.description());
        assertEquals(200, changed.amount());
        assertEquals("b.png", changed.proofPath());

        assertThrows(EntityNotFoundException.class, () -> txs.findById(999));
        assertThrows(EntityNotFoundException.class, () -> txs.save(first.withId(999)));
        txs.deleteById(first.id());
        assertThrows(EntityNotFoundException.class, () -> txs.deleteById(first.id()));
    }

    @Test
    void jdbcWrapsDataAccessErrors() {
        assertThrows(DomainException.class, () -> txs.save(tx(12345, "fk gagal", 1, TransactionType.INCOME, 0)));

        DataSource broken = new DriverManagerDataSource("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
        JdbcTransactionRepository brokenTx = new JdbcTransactionRepository(broken);
        JdbcUserRepository brokenUsers = new JdbcUserRepository(broken);
        assertThrows(DomainException.class, brokenTx::findAll);
        assertThrows(DomainException.class, () -> brokenTx.findByUserId(1));
        assertThrows(DomainException.class, () -> brokenTx.findById(1));
        assertThrows(DomainException.class, () -> brokenTx.deleteById(1));
        assertThrows(DomainException.class, () -> brokenUsers.findAll());
        assertThrows(DomainException.class, () -> brokenUsers.findById(1));
        assertThrows(DomainException.class, () -> brokenUsers.findByUsername("x"));
        assertThrows(DomainException.class, () -> brokenUsers.deleteById(1));
        assertThrows(DomainException.class, () -> brokenUsers.save(new User(null, "x", "h", "X", Role.USER, null)));
        assertThrows(DomainException.class, () -> brokenUsers.save(new User(1, "x", "h", "X", Role.USER, null)));
        assertThrows(DomainException.class, () -> brokenTx.save(tx(1, "x", 1, TransactionType.INCOME, 0)));
        assertThrows(DomainException.class, () -> brokenTx.save(new Transaction(1, 1, "x", 1, TransactionType.INCOME, null, LocalDateTime.now())));
    }

    // ---------------- in-memory
    @Test
    void inMemoryRepositories() throws Exception {
        UserRepository ur = new UserRepository();
        User u = ur.save(new User(null, "a", "h", "A", Role.USER, null));
        assertEquals(1, u.id());
        ur.save(u.withProfile("A2", "h")); // id sudah ada -> update
        assertEquals("A2", ur.findById(1).fullName());
        assertTrue(ur.findByUsername("a").isPresent());
        assertTrue(ur.findByUsername("zz").isEmpty());
        assertThrows(EntityNotFoundException.class, () -> ur.findById(9));
        ur.deleteById(1);
        assertThrows(EntityNotFoundException.class, () -> ur.deleteById(1));

        TransactionRepository tr = new TransactionRepository();
        tr.save(tx(1, "x", 1, TransactionType.INCOME, 0));
        tr.save(tx(2, "y", 1, TransactionType.INCOME, 0));
        assertEquals(1, tr.findByUserId(1).size());
        assertEquals(2, tr.findAll().size());
    }
}
