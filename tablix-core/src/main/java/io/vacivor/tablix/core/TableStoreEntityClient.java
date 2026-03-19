package io.vacivor.tablix.core;

import com.alicloud.openservices.tablestore.SyncClientInterface;
import com.alicloud.openservices.tablestore.model.DeleteRowRequest;
import com.alicloud.openservices.tablestore.model.GetRowResponse;
import com.alicloud.openservices.tablestore.model.PutRowResponse;
import com.alicloud.openservices.tablestore.model.UpdateRowResponse;

public class TableStoreEntityClient {
    private final SyncClientInterface client;
    private final TableStoreMapper mapper;

    public TableStoreEntityClient(SyncClientInterface client) {
        this(client, new TableStoreMapper());
    }

    public TableStoreEntityClient(SyncClientInterface client, TableStoreMapper mapper) {
        this.client = client;
        this.mapper = mapper;
    }

    public <T> PutRowResponse put(T entity) {
        return client.putRow(mapper.toPutRowRequest(entity));
    }

    public <T> UpdateRowResponse update(T entity) {
        return client.updateRow(mapper.toUpdateRowRequest(entity));
    }

    public <T> T get(Class<T> entityType, Object keyObject) {
        GetRowResponse response = client.getRow(mapper.toGetRowRequest(entityType, keyObject));
        return mapper.fromGetRowResponse(response, entityType);
    }

    public <T> void delete(Class<T> entityType, Object keyObject) {
        client.deleteRow(new DeleteRowRequest(mapper.toRowDeleteChange(entityType, keyObject)));
    }

    public TableStoreMapper getMapper() {
        return mapper;
    }

    public SyncClientInterface getClient() {
        return client;
    }
}
