package dao;

import java.util.*;

public class MemoryDAO<T, ID> implements GenericDAO<T, ID> {
    private final Map<ID, T> data = new LinkedHashMap<>();

    public void save(ID id, T objet) {
        data.put(id, objet);
    }

    public Optional<T> findById(ID id) {
        return Optional.ofNullable(data.get(id));
    }

    public List<T> findAll() {
        return List.copyOf(data.values());
    }
}
