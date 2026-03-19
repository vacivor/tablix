package io.vacivor.tablix.spring;

import com.alicloud.openservices.tablestore.model.BatchGetRowRequest;
import com.alicloud.openservices.tablestore.model.BatchWriteRowResponse;
import com.alicloud.openservices.tablestore.model.Condition;
import com.alicloud.openservices.tablestore.model.GetRangeRequest;
import com.alicloud.openservices.tablestore.model.GetRowRequest;
import com.alicloud.openservices.tablestore.model.search.SearchRequest;
import com.alicloud.openservices.tablestore.model.search.SearchResponse;
import com.alicloud.openservices.tablestore.model.sql.SQLQueryRequest;
import com.alicloud.openservices.tablestore.model.sql.SQLQueryResponse;
import com.alicloud.openservices.tablestore.model.sql.SQLRow;
import io.vacivor.tablix.core.BatchGetResult;
import io.vacivor.tablix.core.BatchWriteResult;
import io.vacivor.tablix.core.RangeQueryResult;
import com.alicloud.openservices.tablestore.model.PutRowResponse;
import com.alicloud.openservices.tablestore.model.UpdateRowResponse;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

public interface TablixRepository<T, K> {
    PutRowResponse save(T entity);

    PutRowResponse save(T entity, Condition condition);

    UpdateRowResponse update(T entity);

    UpdateRowResponse update(T entity, Condition condition);

    T find(K key);

    T find(GetRowRequest request);

    List<T> findAll(Collection<K> keys);

    List<T> findAll(BatchGetRowRequest request);

    BatchGetResult<T> findAllResult(Collection<K> keys);

    BatchGetResult<T> findAllResult(BatchGetRowRequest request);

    RangeQueryResult<T> findRange(GetRangeRequest request);

    SearchResponse search(SearchRequest request);

    List<T> searchRows(SearchRequest request);

    SQLQueryResponse sqlQuery(SQLQueryRequest request);

    <R> List<R> sqlQuery(SQLQueryRequest request, Function<SQLRow, R> rowMapper);

    void delete(K key);

    void delete(K key, Condition condition);

    BatchWriteRowResponse saveAll(Collection<T> entities);

    BatchWriteRowResponse saveAll(Collection<T> entities, Condition condition, boolean atomic);

    BatchWriteResult saveAllResult(Collection<T> entities, Condition condition, boolean atomic);

    BatchWriteRowResponse updateAll(Collection<T> entities);

    BatchWriteRowResponse updateAll(Collection<T> entities, Condition condition, boolean atomic);

    BatchWriteResult updateAllResult(Collection<T> entities, Condition condition, boolean atomic);

    BatchWriteRowResponse deleteAll(Collection<K> keys);

    BatchWriteRowResponse deleteAll(Collection<K> keys, Condition condition, boolean atomic);

    BatchWriteResult deleteAllResult(Collection<K> keys, Condition condition, boolean atomic);
}
