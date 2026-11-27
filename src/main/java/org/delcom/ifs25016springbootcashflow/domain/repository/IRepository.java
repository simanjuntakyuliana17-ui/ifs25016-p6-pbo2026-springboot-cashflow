package org.delcom.ifs25016springbootcashflow.domain.repository;

import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import java.util.List;

/** Port CRUD generik. save() = insert bila id null, selain itu update. */
public interface IRepository<T, ID> {
    T save(T entity) throws DomainException;

    T findById(ID id) throws DomainException;

    List<T> findAll() throws DomainException;

    void deleteById(ID id) throws DomainException;
}
