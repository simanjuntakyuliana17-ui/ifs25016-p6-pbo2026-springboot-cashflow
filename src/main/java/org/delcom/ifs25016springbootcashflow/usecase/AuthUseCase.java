package org.delcom.ifs25016springbootcashflow.usecase;

import org.delcom.ifs25016springbootcashflow.domain.PasswordHasher;
import org.delcom.ifs25016springbootcashflow.domain.entity.Role;
import org.delcom.ifs25016springbootcashflow.domain.entity.User;
import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25016springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25016springbootcashflow.domain.repository.IUserRepository;

public class AuthUseCase {

    public static final int MIN_PASSWORD_LENGTH = 6;

    private final IUserRepository users;

    public AuthUseCase(IUserRepository users) {
        this.users = users;
    }

    public User register(String username, String password, String fullName) throws DomainException {
        if (isBlank(username)) {
            throw new ValidationException("Username wajib diisi");
        }
        if (isBlank(fullName)) {
            throw new ValidationException("Nama lengkap wajib diisi");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("Password minimal " + MIN_PASSWORD_LENGTH + " karakter");
        }
        if (users.findByUsername(username.trim()).isPresent()) {
            throw new ValidationException("Username sudah dipakai");
        }
        return users.save(new User(null, username.trim(), PasswordHasher.hash(password),
                fullName.trim(), Role.USER, null));
    }

    public User login(String username, String password) throws DomainException {
        if (isBlank(username) || isBlank(password)) {
            throw new ValidationException("Username dan password wajib diisi");
        }
        User user = users.findByUsername(username.trim()).orElse(null);
        if (user == null || !PasswordHasher.matches(password, user.passwordHash())) {
            throw new ValidationException("Username atau password salah");
        }
        return user;
    }

    /** Membuat admin dari ROOT_USERNAME / ROOT_PASSWORD bila belum ada. */
    public User ensureRootAdmin(String username, String password) throws DomainException {
        if (isBlank(username) || isBlank(password)) {
            throw new ValidationException("ROOT_USERNAME dan ROOT_PASSWORD wajib diisi");
        }
        User existing = users.findByUsername(username.trim()).orElse(null);
        if (existing != null) {
            return existing;
        }
        return users.save(new User(null, username.trim(), PasswordHasher.hash(password),
                "Administrator", Role.ADMIN, null));
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
