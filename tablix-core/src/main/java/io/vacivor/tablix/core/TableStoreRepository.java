package io.vacivor.tablix.core;

import com.alicloud.openservices.tablestore.SyncClientInterface;
import com.alicloud.openservices.tablestore.model.BatchGetRowRequest;
import com.alicloud.openservices.tablestore.model.BatchGetRowResponse;
import com.alicloud.openservices.tablestore.model.BatchWriteRowResponse;
import com.alicloud.openservices.tablestore.model.Condition;
import com.alicloud.openservices.tablestore.model.GetRangeRequest;
import com.alicloud.openservices.tablestore.model.GetRangeResponse;
import com.alicloud.openservices.tablestore.model.GetRowRequest;
import com.alicloud.openservices.tablestore.model.PutRowResponse;
import com.alicloud.openservices.tablestore.model.UpdateRowResponse;
import com.alicloud.openservices.tablestore.model.search.SearchRequest;
import com.alicloud.openservices.tablestore.model.search.SearchResponse;
import com.alicloud.openservices.tablestore.model.sql.SQLQueryRequest;
import com.alicloud.openservices.tablestore.model.sql.SQLQueryResponse;
import com.alicloud.openservices.tablestore.model.sql.SQLRow;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

public class TableStoreRepository<T, K> {
    private final Class<T> entityType;
    private final SyncClientInterface client;
    private final TableStoreMapper mapper;

    public TableStoreRepository(Class<T> entityType, SyncClientInterface client) {
        this(entityType, client, new TableStoreMapper());
    }

    public TableStoreRepository(Class<T> entityType, SyncClientInterface client, TableStoreMapper mapper) {
        this.entityType = entityType;
        this.client = client;
        this.mapper = mapper;
    }

    public PutRowResponse save(T entity) {
        return client.putRow(mapper.toPutRowRequest(entity));
    }

    public PutRowResponse save(T entity, Condition condition) {
        return client.putRow(mapper.toPutRowRequest(entity, condition));
    }

    public UpdateRowResponse update(T entity) {
        return client.updateRow(mapper.toUpdateRowRequest(entity));
    }

    public UpdateRowResponse update(T entity, Condition condition) {
        return client.updateRow(mapper.toUpdateRowRequest(entity, condition));
    }

    public T find(K key) {
        return mapper.fromGetRowResponse(client.getRow(mapper.toGetRowRequest(entityType, key)), entityType);
    }

    public T find(GetRowRequest request) {
        return mapper.fromGetRowResponse(client.getRow(request), entityType);
    }

    public List<T> findAll(Collection<K> keys) {
        BatchGetRowResponse response = client.batchGetRow(mapper.toBatchGetRowRequest(entityType, keys));
        return mapper.fromBatchGetRowResponse(response, entityType);
    }

    public List<T> findAll(BatchGetRowRequest request) {
        return mapper.fromBatchGetRowResponse(client.batchGetRow(request), entityType);
    }

    public BatchGetResult<T> findAllResult(Collection<K> keys) {
        BatchGetRowResponse response = client.batchGetRow(mapper.toBatchGetRowRequest(entityType, keys));
        return mapper.toBatchGetResult(response, entityType);
    }

    public BatchGetResult<T> findAllResult(BatchGetRowRequest request) {
        return mapper.toBatchGetResult(client.batchGetRow(request), entityType);
    }

    public RangeQueryResult<T> findRange(GetRangeRequest request) {
        GetRangeResponse response = client.getRange(request);
        return mapper.toRangeQueryResult(response, entityType);
    }

    public SearchResponse search(SearchRequest request) {
        return client.search(request);
    }

    public List<T> searchRows(SearchRequest request) {
        return mapper.fromSearchResponse(client.search(request), entityType);
    }

    public SQLQueryResponse sqlQuery(SQLQueryRequest request) {
        return client.sqlQuery(request);
    }

    public <R> List<R> sqlQuery(SQLQueryRequest request, Function<SQLRow, R> rowMapper) {
        return mapper.fromSqlQueryResponse(client.sqlQuery(request), rowMapper);
    }

    public void delete(K key) {
        client.deleteRow(mapper.toDeleteRowRequest(entityType, key));
    }

    public void delete(K key, Condition condition) {
        client.deleteRow(mapper.toDeleteRowRequest(entityType, key, condition));
    }

    public BatchWriteRowResponse saveAll(Collection<T> entities) {
        return saveAll(entities, null, false);
    }

    public BatchWriteRowResponse saveAll(Collection<T> entities, Condition condition, boolean atomic) {
        return client.batchWriteRow(mapper.toBatchPutRowRequest(entities, condition, atomic));
    }

    public BatchWriteResult saveAllResult(Collection<T> entities, Condition condition, boolean atomic) {
        return mapper.toBatchWriteResult(saveAll(entities, condition, atomic));
    }

    public BatchWriteRowResponse updateAll(Collection<T> entities) {
        return updateAll(entities, null, false);
    }

    public BatchWriteRowResponse updateAll(Collection<T> entities, Condition condition, boolean atomic) {
        return client.batchWriteRow(mapper.toBatchUpdateRowRequest(entities, condition, atomic));
    }

    public BatchWriteResult updateAllResult(Collection<T> entities, Condition condition, boolean atomic) {
        return mapper.toBatchWriteResult(updateAll(entities, condition, atomic));
    }

    public BatchWriteRowResponse deleteAll(Collection<K> keys) {
        return deleteAll(keys, null, false);
    }

    public BatchWriteRowResponse deleteAll(Collection<K> keys, Condition condition, boolean atomic) {
        return client.batchWriteRow(mapper.toBatchDeleteRowRequest(entityType, keys, condition, atomic));
    }

    public BatchWriteResult deleteAllResult(Collection<K> keys, Condition condition, boolean atomic) {
        return mapper.toBatchWriteResult(deleteAll(keys, condition, atomic));
    }

    public Class<T> getEntityType() {
        return entityType;
    }

    public TableStoreMapper getMapper() {
        return mapper;
    }
}
