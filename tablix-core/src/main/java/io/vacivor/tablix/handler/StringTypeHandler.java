package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;

public final class StringTypeHandler implements TypeHandler<String> {
    @Override
    public ColumnValue toColumnValue(String value) {
        return ColumnValue.fromString(value);
    }

    @Override
    public String fromColumnValue(ColumnValue value) {
        return value.asString();
    }

    @Override
    public PrimaryKeyValue toPrimaryKeyValue(String value) {
        return PrimaryKeyValue.fromString(value);
    }

    @Override
    public String fromPrimaryKeyValue(PrimaryKeyValue value) {
        return value.asString();
    }
}
