package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;

public final class LongTypeHandler implements TypeHandler<Long> {
    @Override
    public ColumnValue toColumnValue(Long value) {
        return ColumnValue.fromLong(value);
    }

    @Override
    public Long fromColumnValue(ColumnValue value) {
        return value.asLong();
    }

    @Override
    public PrimaryKeyValue toPrimaryKeyValue(Long value) {
        return PrimaryKeyValue.fromLong(value);
    }

    @Override
    public Long fromPrimaryKeyValue(PrimaryKeyValue value) {
        return value.asLong();
    }
}
