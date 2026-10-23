package com.cjlu.campusdesk.persistence;

import java.util.List;

/**
 * Generic Data-Access Object contract (DAO design pattern).
 *
 * @param <T> the domain entity type
 * @param <K> the primary-key type
 */
public interface Dao<T, K> {
    void save(T entity);
    T findById(K id);
    List<T> findAll();
    boolean delete(K id);
    boolean isEmpty();
}
