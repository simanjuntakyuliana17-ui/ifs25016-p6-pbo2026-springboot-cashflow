package org.delcom.ifs25016springbootcashflow.adapter.repository;

import org.delcom.ifs25016springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25016springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25016springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25016springbootcashflow.domain.repository.ITransactionRepository;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

public class JdbcTransactionRepository implements ITransactionRepository {

    private static final RowMapper<Transaction> MAPPER = (rs, i) -> new Transaction(
            rs.getInt("id"),
            rs.getInt("user_id"),
            rs.getString("description"),
            rs.getLong("amount"),
            TransactionType.valueOf(rs.getString("type")),
            rs.getString("proof_path"),
            rs.getTimestamp("created_at").toLocalDateTime());

    private final JdbcTemplate jdbc;

    public JdbcTransactionRepository(DataSource dataSource) {
        this.jdbc = new JdbcTemplate(dataSource);
    }

    @Override
    public Transaction save(Transaction t) throws DomainException {
        try {
            if (t.id() == null) {
                KeyHolder keys = new GeneratedKeyHolder();
                jdbc.update(con -> {
                    var ps = con.prepareStatement(
                            "INSERT INTO transactions (user_id, description, amount, type, proof_path, created_at) "
                                    + "VALUES (?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS);
                    ps.setInt(1, t.userId());
                    ps.setString(2, t.description());
                    ps.setLong(3, t.amount());
                    ps.setString(4, t.type().name());
                    ps.setString(5, t.proofPath());
                    ps.setTimestamp(6, Timestamp.valueOf(t.createdAt()));
                    return ps;
                }, keys);
                Number id = (Number) keys.getKeys().get("id");
                return t.withId(id.intValue());
            }
            int rows = jdbc.update(
                    "UPDATE transactions SET description=?, amount=?, type=?, proof_path=? WHERE id=?",
                    t.description(), t.amount(), t.type().name(), t.proofPath(), t.id());
            if (rows == 0) {
                throw new EntityNotFoundException("Transaksi", t.id());
            }
            return t;
        } catch (DataAccessException e) {
            throw new DomainException("Gagal menyimpan transaksi", e);
        }
    }

    @Override
    public Transaction findById(Integer id) throws DomainException {
        try {
            List<Transaction> rows = jdbc.query("SELECT * FROM transactions WHERE id = ?", MAPPER, id);
            if (rows.isEmpty()) {
                throw new EntityNotFoundException("Transaksi", id);
            }
            return rows.get(0);
        } catch (DataAccessException e) {
            throw new DomainException("Gagal membaca transaksi", e);
        }
    }

    @Override
    public List<Transaction> findAll() throws DomainException {
        try {
            return jdbc.query("SELECT * FROM transactions ORDER BY created_at DESC, id DESC", MAPPER);
        } catch (DataAccessException e) {
            throw new DomainException("Gagal membaca transaksi", e);
        }
    }

    @Override
    public List<Transaction> findByUserId(int userId) throws DomainException {
        try {
            return jdbc.query(
                    "SELECT * FROM transactions WHERE user_id = ? ORDER BY created_at DESC, id DESC",
                    MAPPER, userId);
        } catch (DataAccessException e) {
            throw new DomainException("Gagal membaca transaksi", e);
        }
    }

    @Override
    public void deleteById(Integer id) throws DomainException {
        try {
            if (jdbc.update("DELETE FROM transactions WHERE id = ?", id) == 0) {
                throw new EntityNotFoundException("Transaksi", id);
            }
        } catch (DataAccessException e) {
            throw new DomainException("Gagal menghapus transaksi", e);
        }
    }
}
