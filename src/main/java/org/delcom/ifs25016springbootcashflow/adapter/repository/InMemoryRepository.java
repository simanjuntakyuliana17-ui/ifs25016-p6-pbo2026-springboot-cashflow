package org.delcom.ifs25016springbootcashflow.adapter.repository;

import org.delcom.ifs25016springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25016springbootcashflow.domain.repository.IRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Implementasi generik in-memory (untuk unit test). Subclass menentukan cara baca/tulis id. */
public abstract class InMemoryRepository<T> implements IRepository<T, Integer> {

    private final Map<Integer, T> store = new TreeMap<>();
    private final AtomicInteger sequence = new AtomicInteger();
    private final String entityName;

    protected InMemoryRepository(String entityName) {
        this.entityName = entityName;
    }

    protected abstract Integer idOf(T entity);

    protected abstract T withId(T entity, int id);

    @Override
    public T save(T entity) {
        Integer id = idOf(entity);
        T toStore = id == null ? withId(entity, sequence.incrementAndGet()) : entity;
        store.put(idOf(toStore), toStore);
        return toStore;
    }

    @Override
    public T findById(Integer id) throws EntityNotFoundException {
        T entity = store.get(id);
        if (entity == null) {
            throw new EntityNotFoundException(entityName, id);
        }
        return entity;
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public void deleteById(Integer id) throws EntityNotFoundException {
        if (store.remove(id) == null) {
            throw new EntityNotFoundException(entityName, id);
        }
    }
}
