package io.vacivor.tablix.core;

import com.alicloud.openservices.tablestore.model.BatchGetRowRequest;
import com.alicloud.openservices.tablestore.model.BatchGetRowResponse;
import com.alicloud.openservices.tablestore.model.BatchWriteRowRequest;
import com.alicloud.openservices.tablestore.model.Column;
import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.Condition;
import com.alicloud.openservices.tablestore.model.DeleteRowRequest;
import com.alicloud.openservices.tablestore.model.GetRangeResponse;
import com.alicloud.openservices.tablestore.model.GetRowRequest;
import com.alicloud.openservices.tablestore.model.GetRowResponse;
import com.alicloud.openservices.tablestore.model.MultiRowQueryCriteria;
import com.alicloud.openservices.tablestore.model.PrimaryKey;
import com.alicloud.openservices.tablestore.model.PrimaryKeyColumn;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;
import com.alicloud.openservices.tablestore.model.PutRowRequest;
import com.alicloud.openservices.tablestore.model.Row;
import com.alicloud.openservices.tablestore.model.RowChange;
import com.alicloud.openservices.tablestore.model.RowDeleteChange;
import com.alicloud.openservices.tablestore.model.RowPutChange;
import com.alicloud.openservices.tablestore.model.RowUpdateChange;
import com.alicloud.openservices.tablestore.model.SingleRowQueryCriteria;
import com.alicloud.openservices.tablestore.model.UpdateRowRequest;
import com.alicloud.openservices.tablestore.model.search.SearchResponse;
import com.alicloud.openservices.tablestore.model.sql.SQLQueryResponse;
import com.alicloud.openservices.tablestore.model.sql.SQLResultSet;
import com.alicloud.openservices.tablestore.model.sql.SQLRow;
import io.vacivor.tablix.exception.TableStoreMappingException;
import io.vacivor.tablix.handler.TimeStrategy;
import io.vacivor.tablix.handler.TypeHandlerRegistry;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public class TableStoreMapper {
    private final TypeHandlerRegistry typeHandlerRegistry;
    private final Map<Class<?>, EntityMetadata<?>> metadataCache = new ConcurrentHashMap<>();

    public TableStoreMapper() {
        this(new TypeHandlerRegistry());
    }

    public TableStoreMapper(TypeHandlerRegistry typeHandlerRegistry) {
        this.typeHandlerRegistry = typeHandlerRegistry;
    }

    public TableStoreMapper(TimeStrategy timeStrategy) {
        this(new TypeHandlerRegistry(timeStrategy));
    }

    public TypeHandlerRegistry getTypeHandlerRegistry() {
        return typeHandlerRegistry;
    }

    public <T> RowPutChange toRowPutChange(T entity) {
        EntityMetadata<T> metadata = metadata(entity.getClass());
        RowPutChange change = new RowPutChange(metadata.tableName(), toPrimaryKey(entity));
        for (FieldBinding column : metadata.columns()) {
            Object value = getFieldValue(entity, column.field());
            if (value == null && !column.includeNull()) {
                continue;
            }
            ColumnValue columnValue = value == null ? ColumnValue.INTERNAL_NULL_VALUE : column.typeHandler().toColumnValue(value);
            change.addColumn(column.name(), columnValue);
        }
        return change;
    }

    public <T> PutRowRequest toPutRowRequest(T entity) {
        return new PutRowRequest(toRowPutChange(entity));
    }

    public <T> PutRowRequest toPutRowRequest(T entity, Condition condition) {
        RowPutChange rowPutChange = toRowPutChange(entity);
        rowPutChange.setCondition(condition);
        return new PutRowRequest(rowPutChange);
    }

    public <T> RowUpdateChange toRowUpdateChange(T entity) {
        EntityMetadata<T> metadata = metadata(entity.getClass());
        RowUpdateChange change = new RowUpdateChange(metadata.tableName(), toPrimaryKey(entity));
        for (FieldBinding column : metadata.columns()) {
            Object value = getFieldValue(entity, column.field());
            if (value == null) {
                if (column.includeNull()) {
                    change.deleteColumns(column.name());
                }
                continue;
            }
            change.put(column.name(), column.typeHandler().toColumnValue(value));
        }
        return change;
    }

    public <T> UpdateRowRequest toUpdateRowRequest(T entity) {
        return new UpdateRowRequest(toRowUpdateChange(entity));
    }

    public <T> UpdateRowRequest toUpdateRowRequest(T entity, Condition condition) {
        RowUpdateChange rowUpdateChange = toRowUpdateChange(entity);
        rowUpdateChange.setCondition(condition);
        return new UpdateRowRequest(rowUpdateChange);
    }

    public <T> PrimaryKey toPrimaryKey(T entity) {
        EntityMetadata<T> metadata = metadata(entity.getClass());
        PrimaryKeyColumn[] columns = metadata.primaryKeys().stream()
                .map(binding -> new PrimaryKeyColumn(binding.name(), toPrimaryKeyValue(entity, binding)))
                .toArray(PrimaryKeyColumn[]::new);
        return new PrimaryKey(columns);
    }

    public <T> SingleRowQueryCriteria toSingleRowQueryCriteria(Class<T> entityType, Object keyObject) {
        EntityMetadata<T> metadata = metadata(entityType);
        SingleRowQueryCriteria criteria = new SingleRowQueryCriteria(metadata.tableName());
        criteria.setPrimaryKey(toPrimaryKey(entityType, keyObject));
        return criteria;
    }

    public <T> GetRowRequest toGetRowRequest(Class<T> entityType, Object keyObject) {
        return new GetRowRequest(toSingleRowQueryCriteria(entityType, keyObject));
    }

    public <T> BatchGetRowRequest toBatchGetRowRequest(Class<T> entityType, Collection<?> keyObjects) {
        EntityMetadata<T> metadata = metadata(entityType);
        MultiRowQueryCriteria criteria = new MultiRowQueryCriteria(metadata.tableName());
        for (Object keyObject : keyObjects) {
            criteria.addRow(toPrimaryKey(entityType, keyObject));
        }
        BatchGetRowRequest request = new BatchGetRowRequest();
        request.addMultiRowQueryCriteria(criteria);
        return request;
    }

    public <T> RowDeleteChange toRowDeleteChange(Class<T> entityType, Object keyObject) {
        return new RowDeleteChange(getTableName(entityType), toPrimaryKey(entityType, keyObject));
    }

    public <T> DeleteRowRequest toDeleteRowRequest(Class<T> entityType, Object keyObject) {
        return new DeleteRowRequest(toRowDeleteChange(entityType, keyObject));
    }

    public <T> DeleteRowRequest toDeleteRowRequest(Class<T> entityType, Object keyObject, Condition condition) {
        RowDeleteChange rowDeleteChange = toRowDeleteChange(entityType, keyObject);
        rowDeleteChange.setCondition(condition);
        return new DeleteRowRequest(rowDeleteChange);
    }

    public <T> PrimaryKey toPrimaryKey(Class<T> entityType, Object keyObject) {
        EntityMetadata<T> metadata = metadata(entityType);
        PrimaryKeyColumn[] columns = metadata.primaryKeys().stream()
                .map(binding -> {
                    Object value = getFieldValue(keyObject, binding.field().getName());
                    if (value == null) {
                        throw new TableStoreMappingException("Primary key value is null: " + binding.field());
                    }
                    return new PrimaryKeyColumn(binding.name(), binding.typeHandler().toPrimaryKeyValue(value));
                })
                .toArray(PrimaryKeyColumn[]::new);
        return new PrimaryKey(columns);
    }

    public <T> T fromGetRowResponse(GetRowResponse response, Class<T> entityType) {
        Row row = response == null ? null : response.getRow();
        return row == null ? null : fromRow(row, entityType);
    }

    public <T> List<T> fromRows(Collection<Row> rows, Class<T> entityType) {
        if (rows == null || rows.isEmpty()) {
            return List.of();
        }
        List<T> entities = new ArrayList<>(rows.size());
        for (Row row : rows) {
            entities.add(row == null ? null : fromRow(row, entityType));
        }
        return entities;
    }

    public <T> List<T> fromBatchGetRowResponse(BatchGetRowResponse response, Class<T> entityType) {
        BatchGetResult<T> result = toBatchGetResult(response, entityType);
        if (!result.isAllSucceeded()) {
            throw new TableStoreMappingException("Batch get contains failed rows: " + result.getFailed().size());
        }
        return result.getSucceeded();
    }

    public <T> BatchGetResult<T> toBatchGetResult(BatchGetRowResponse response, Class<T> entityType) {
        if (response == null) {
            return new BatchGetResult<>(List.of(), List.of());
        }

        List<BatchGetRowResponse.RowResult> ordered = new ArrayList<>(response.getSucceedRows());
        ordered.sort(Comparator.comparingInt(BatchGetRowResponse.RowResult::getIndex));

        List<T> entities = new ArrayList<>(ordered.size());
        for (BatchGetRowResponse.RowResult rowResult : ordered) {
            entities.add(rowResult.getRow() == null ? null : fromRow(rowResult.getRow(), entityType));
        }

        List<BatchGetResult.Failure> failures = new ArrayList<>(response.getFailedRows().size());
        for (BatchGetRowResponse.RowResult rowResult : response.getFailedRows()) {
            failures.add(new BatchGetResult.Failure(rowResult.getTableName(), rowResult.getIndex(), rowResult.getError()));
        }
        failures.sort(Comparator.comparingInt(BatchGetResult.Failure::index));

        return new BatchGetResult<>(entities, failures);
    }

    public <T> List<T> fromGetRangeResponse(GetRangeResponse response, Class<T> entityType) {
        return toRangeQueryResult(response, entityType).getRows();
    }

    public <T> RangeQueryResult<T> toRangeQueryResult(GetRangeResponse response, Class<T> entityType) {
        if (response == null || response.getRows() == null) {
            return new RangeQueryResult<>(List.of(), null, null);
        }

        List<T> rows = new ArrayList<>(response.getRows().size());
        for (Row row : response.getRows()) {
            rows.add(fromRow(row, entityType));
        }
        return new RangeQueryResult<>(rows, response.getNextStartPrimaryKey(), response.getNextToken());
    }

    public <T> List<T> fromSearchResponse(SearchResponse response, Class<T> entityType) {
        return response == null ? List.of() : fromRows(response.getRows(), entityType);
    }

    public <R> List<R> fromSqlResultSet(SQLResultSet resultSet, Function<SQLRow, R> rowMapper) {
        if (resultSet == null) {
            return List.of();
        }
        List<R> rows = new ArrayList<>();
        while (resultSet.hasNext()) {
            rows.add(rowMapper.apply(resultSet.next()));
        }
        return rows;
    }

    public <R> List<R> fromSqlQueryResponse(SQLQueryResponse response, Function<SQLRow, R> rowMapper) {
        if (response == null) {
            return List.of();
        }
        return fromSqlResultSet(response.getSQLResultSet(), rowMapper);
    }

    public BatchWriteResult toBatchWriteResult(com.alicloud.openservices.tablestore.model.BatchWriteRowResponse response) {
        if (response == null) {
            return new BatchWriteResult(List.of(), List.of());
        }

        List<BatchWriteResult.Success> succeeded = new ArrayList<>(response.getSucceedRows().size());
        for (com.alicloud.openservices.tablestore.model.BatchWriteRowResponse.RowResult rowResult : response.getSucceedRows()) {
            succeeded.add(new BatchWriteResult.Success(rowResult.getTableName(), rowResult.getIndex(), rowResult.getRow()));
        }
        succeeded.sort(Comparator.comparingInt(BatchWriteResult.Success::index));

        List<BatchWriteResult.Failure> failed = new ArrayList<>(response.getFailedRows().size());
        for (com.alicloud.openservices.tablestore.model.BatchWriteRowResponse.RowResult rowResult : response.getFailedRows()) {
            failed.add(new BatchWriteResult.Failure(rowResult.getTableName(), rowResult.getIndex(), rowResult.getError(), rowResult.getRow()));
        }
        failed.sort(Comparator.comparingInt(BatchWriteResult.Failure::index));

        return new BatchWriteResult(succeeded, failed);
    }

    public BatchWriteRowRequest toBatchWriteRowRequest(Collection<? extends RowChange> rowChanges, boolean atomic) {
        BatchWriteRowRequest request = new BatchWriteRowRequest();
        request.setAtomic(atomic);
        for (RowChange rowChange : rowChanges) {
            request.addRowChange(rowChange);
        }
        return request;
    }

    public <T> BatchWriteRowRequest toBatchPutRowRequest(Collection<T> entities, Condition condition, boolean atomic) {
        List<RowPutChange> changes = new ArrayList<>(entities.size());
        for (T entity : entities) {
            RowPutChange rowPutChange = toRowPutChange(entity);
            if (condition != null) {
                rowPutChange.setCondition(condition);
            }
            changes.add(rowPutChange);
        }
        return toBatchWriteRowRequest(changes, atomic);
    }

    public <T> BatchWriteRowRequest toBatchUpdateRowRequest(Collection<T> entities, Condition condition, boolean atomic) {
        List<RowUpdateChange> changes = new ArrayList<>(entities.size());
        for (T entity : entities) {
            RowUpdateChange rowUpdateChange = toRowUpdateChange(entity);
            if (condition != null) {
                rowUpdateChange.setCondition(condition);
            }
            changes.add(rowUpdateChange);
        }
        return toBatchWriteRowRequest(changes, atomic);
    }

    public <T> BatchWriteRowRequest toBatchDeleteRowRequest(Class<T> entityType, Collection<?> keyObjects, Condition condition, boolean atomic) {
        List<RowDeleteChange> changes = new ArrayList<>(keyObjects.size());
        for (Object keyObject : keyObjects) {
            RowDeleteChange rowDeleteChange = toRowDeleteChange(entityType, keyObject);
            if (condition != null) {
                rowDeleteChange.setCondition(condition);
            }
            changes.add(rowDeleteChange);
        }
        return toBatchWriteRowRequest(changes, atomic);
    }

    public <T> T fromRow(Row row, Class<T> entityType) {
        EntityMetadata<T> metadata = metadata(entityType);
        T entity = metadata.newInstance();

        for (FieldBinding primaryKey : metadata.primaryKeys()) {
            PrimaryKeyColumn column = row.getPrimaryKey().getPrimaryKeyColumn(primaryKey.name());
            if (column != null && !column.getValue().isPlaceHolderForAutoIncr()) {
                setFieldValue(entity, primaryKey.field(), primaryKey.typeHandler().fromPrimaryKeyValue(column.getValue()));
            }
        }

        for (FieldBinding binding : metadata.columns()) {
            Column latestColumn = row.getLatestColumn(binding.name());
            if (latestColumn == null) {
                continue;
            }
            if (latestColumn.getValue() == ColumnValue.INTERNAL_NULL_VALUE) {
                setFieldValue(entity, binding.field(), null);
                continue;
            }
            setFieldValue(entity, binding.field(), binding.typeHandler().fromColumnValue(latestColumn.getValue()));
        }
        return entity;
    }

    public <T> String getTableName(Class<T> entityType) {
        return metadata(entityType).tableName();
    }

    @SuppressWarnings("unchecked")
    private <T> EntityMetadata<T> metadata(Class<?> entityType) {
        return (EntityMetadata<T>) metadataCache.computeIfAbsent(entityType, type -> EntityMetadata.from(type, typeHandlerRegistry));
    }

    private <T> PrimaryKeyValue toPrimaryKeyValue(T entity, FieldBinding binding) {
        Object value = getFieldValue(entity, binding.field());
        if (value == null) {
            if (binding.autoIncrement()) {
                return PrimaryKeyValue.AUTO_INCREMENT;
            }
            throw new TableStoreMappingException("Primary key value is null: " + binding.field());
        }
        return binding.typeHandler().toPrimaryKeyValue(value);
    }

    private Object getFieldValue(Object target, Field field) {
        try {
            return field.get(target);
        } catch (IllegalAccessException ex) {
            throw new TableStoreMappingException("Cannot read field: " + field, ex);
        }
    }

    private Object getFieldValue(Object target, String fieldName) {
        Class<?> type = target.getClass();
        try {
            Field field = type.getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException ex) {
            throw new TableStoreMappingException(
                    "Key object " + type.getName() + " must expose field " + fieldName + ". Available fields: " + Arrays.toString(type.getDeclaredFields()),
                    ex
            );
        }
    }

    private void setFieldValue(Object target, Field field, Object value) {
        try {
            field.set(target, value);
        } catch (IllegalAccessException ex) {
            throw new TableStoreMappingException("Cannot write field: " + field, ex);
        }
    }
}
