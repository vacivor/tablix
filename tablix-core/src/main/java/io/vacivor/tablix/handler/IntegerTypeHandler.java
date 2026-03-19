package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;

public final class IntegerTypeHandler implements TypeHandler<Integer> {
    @Override
    public ColumnValue toColumnValue(Integer value) {
        return ColumnValue.fromLong(value.longValue());
    }

    @Override
    public Integer fromColumnValue(ColumnValue value) {
        return Math.toIntExact(value.asLong());
    }

    @Override
    public PrimaryKeyValue toPrimaryKeyValue(Integer value) {
        return PrimaryKeyValue.fromLong(value.longValue());
    }

    @Override
    public Integer fromPrimaryKeyValue(PrimaryKeyValue value) {
        return Math.toIntExact(value.asLong());
    }
}
