package org.delcom.ifs25016springbootcashflow.adapter.repository;

import org.delcom.ifs25016springbootcashflow.domain.entity.User;
import org.delcom.ifs25016springbootcashflow.domain.repository.IUserRepository;
import java.util.Optional;

public class UserRepository extends InMemoryRepository<User> implements IUserRepository {

    public UserRepository() {
        super("Pengguna");
    }

    @Override
    protected Integer idOf(User entity) {
        return entity.id();
    }

    @Override
    protected User withId(User entity, int id) {
        return entity.withId(id);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return findAll().stream().filter(u -> u.username().equals(username)).findFirst();
    }
}
