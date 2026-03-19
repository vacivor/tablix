package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;
import io.vacivor.tablix.exception.TableStoreMappingException;

public abstract class AbstractTypeHandler<T> implements TypeHandler<T> {
    @Override
    public PrimaryKeyValue toPrimaryKeyValue(T value) {
        return PrimaryKeyValue.fromColumn(this.toColumnValue(value));
    }

    @Override
    public T fromPrimaryKeyValue(PrimaryKeyValue value) {
        try {
            return this.fromColumnValue(value.toColumnValue());
        } catch (java.io.IOException ex) {
            throw new TableStoreMappingException("Failed to convert primary key to column value.", ex);
        }
    }
}
