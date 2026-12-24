package dao;

import java.util.*;

public interface GenericDAO<T, ID> {
    void save(ID id, T objet);

    Optional<T> findById(ID id);

    List<T> findAll();
}
