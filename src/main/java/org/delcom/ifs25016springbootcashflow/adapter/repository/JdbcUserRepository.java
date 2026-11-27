package org.delcom.ifs25016springbootcashflow.adapter.repository;

import org.delcom.ifs25016springbootcashflow.domain.entity.Role;
import org.delcom.ifs25016springbootcashflow.domain.entity.User;
import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25016springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25016springbootcashflow.domain.repository.IUserRepository;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

public class JdbcUserRepository implements IUserRepository {

    private static final RowMapper<User> MAPPER = (rs, i) -> new User(
            rs.getInt("id"),
            rs.getString("username"),
            rs.getString("password_hash"),
            rs.getString("full_name"),
            Role.valueOf(rs.getString("role")),
            rs.getString("photo_path"));

    private final JdbcTemplate jdbc;

    public JdbcUserRepository(DataSource dataSource) {
        this.jdbc = new JdbcTemplate(dataSource);
    }

    @Override
    public User save(User u) throws DomainException {
        try {
            if (u.id() == null) {
                KeyHolder keys = new GeneratedKeyHolder();
                jdbc.update(con -> {
                    var ps = con.prepareStatement(
                            "INSERT INTO users (username, password_hash, full_name, role, photo_path) "
                                    + "VALUES (?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS);
                    ps.setString(1, u.username());
                    ps.setString(2, u.passwordHash());
                    ps.setString(3, u.fullName());
                    ps.setString(4, u.role().name());
                    ps.setString(5, u.photoPath());
                    return ps;
                }, keys);
                Number id = (Number) keys.getKeys().get("id");
                return u.withId(id.intValue());
            }
            int rows = jdbc.update(
                    "UPDATE users SET password_hash=?, full_name=?, role=?, photo_path=? WHERE id=?",
                    u.passwordHash(), u.fullName(), u.role().name(), u.photoPath(), u.id());
            if (rows == 0) {
                throw new EntityNotFoundException("Pengguna", u.id());
            }
            return u;
        } catch (DataAccessException e) {
            throw new DomainException("Gagal menyimpan pengguna", e);
        }
    }

    @Override
    public User findById(Integer id) throws DomainException {
        try {
            List<User> rows = jdbc.query("SELECT * FROM users WHERE id = ?", MAPPER, id);
            if (rows.isEmpty()) {
                throw new EntityNotFoundException("Pengguna", id);
            }
            return rows.get(0);
        } catch (DataAccessException e) {
            throw new DomainException("Gagal membaca pengguna", e);
        }
    }

    @Override
    public Optional<User> findByUsername(String username) throws DomainException {
        try {
            return jdbc.query("SELECT * FROM users WHERE username = ?", MAPPER, username)
                    .stream().findFirst();
        } catch (DataAccessException e) {
            throw new DomainException("Gagal membaca pengguna", e);
        }
    }

    @Override
    public List<User> findAll() throws DomainException {
        try {
            return jdbc.query("SELECT * FROM users ORDER BY id", MAPPER);
        } catch (DataAccessException e) {
            throw new DomainException("Gagal membaca pengguna", e);
        }
    }

    @Override
    public void deleteById(Integer id) throws DomainException {
        try {
            if (jdbc.update("DELETE FROM users WHERE id = ?", id) == 0) {
                throw new EntityNotFoundException("Pengguna", id);
            }
        } catch (DataAccessException e) {
            throw new DomainException("Gagal menghapus pengguna", e);
        }
    }
}
