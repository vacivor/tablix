package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;
import io.vacivor.tablix.exception.TableStoreMappingException;

public final class UnknownTypeHandler implements TypeHandler<Object> {
    @Override
    public ColumnValue toColumnValue(Object value) {
        throw unsupported();
    }

    @Override
    public Object fromColumnValue(ColumnValue value) {
        throw unsupported();
    }

    @Override
    public PrimaryKeyValue toPrimaryKeyValue(Object value) {
        throw unsupported();
    }

    @Override
    public Object fromPrimaryKeyValue(PrimaryKeyValue value) {
        throw unsupported();
    }

    private TableStoreMappingException unsupported() {
        return new TableStoreMappingException("UnknownTypeHandler is only a placeholder and cannot be used directly.");
    }
}
