package io.vacivor.tablix.core;

import com.alicloud.openservices.tablestore.SyncClientInterface;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class TableStoreRepositoryFactory {
    private final SyncClientInterface client;
    private final TableStoreMapper mapper;
    private final Map<Class<?>, TableStoreRepository<?, ?>> repositories = new ConcurrentHashMap<>();

    public TableStoreRepositoryFactory(SyncClientInterface client, TableStoreMapper mapper) {
        this.client = client;
        this.mapper = mapper;
    }

    @SuppressWarnings("unchecked")
    public <T, K> TableStoreRepository<T, K> getRepository(Class<T> entityType) {
        return (TableStoreRepository<T, K>) repositories.computeIfAbsent(
                entityType,
                type -> new TableStoreRepository<>(entityType, client, mapper)
        );
    }

    public TableStoreMapper getMapper() {
        return mapper;
    }

    public SyncClientInterface getClient() {
        return client;
    }
}
