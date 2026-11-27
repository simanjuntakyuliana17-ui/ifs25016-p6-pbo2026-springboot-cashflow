package org.delcom.ifs25016springbootcashflow.usecase;

import org.delcom.ifs25016springbootcashflow.domain.PasswordHasher;
import org.delcom.ifs25016springbootcashflow.domain.entity.User;
import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25016springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25016springbootcashflow.domain.repository.IUserRepository;
import java.util.List;

public class UserUseCase {

    private final IUserRepository users;

    public UserUseCase(IUserRepository users) {
        this.users = users;
    }

    public List<User> listUsers() throws DomainException {
        return users.findAll();
    }

    public User getUser(Integer id) throws DomainException {
        if (id == null || id <= 0) {
            throw new ValidationException("ID pengguna tidak valid");
        }
        return users.findById(id);
    }

    /** newPassword boleh kosong = password tidak diubah. */
    public User updateProfile(Integer id, String fullName, String newPassword) throws DomainException {
        User user = getUser(id);
        if (fullName == null || fullName.isBlank()) {
            throw new ValidationException("Nama lengkap wajib diisi");
        }
        String hash = user.passwordHash();
        if (newPassword != null && !newPassword.isEmpty()) {
            if (newPassword.length() < AuthUseCase.MIN_PASSWORD_LENGTH) {
                throw new ValidationException(
                        "Password minimal " + AuthUseCase.MIN_PASSWORD_LENGTH + " karakter");
            }
            hash = PasswordHasher.hash(newPassword);
        }
        return users.save(user.withProfile(fullName.trim(), hash));
    }

    public User updatePhoto(Integer id, String photoPath) throws DomainException {
        User user = getUser(id);
        return users.save(user.withPhoto(photoPath));
    }
}
